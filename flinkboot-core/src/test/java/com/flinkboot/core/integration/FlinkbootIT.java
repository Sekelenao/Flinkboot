package com.flinkboot.core.integration;

import com.flinkboot.core.api.Flinkboot;
import com.flinkboot.core.api.properties.JobProperties;
import org.apache.flink.api.common.RuntimeExecutionMode;
import org.apache.flink.configuration.ExecutionOptions;
import org.apache.flink.configuration.RestartStrategyOptions;
import org.apache.flink.configuration.StateBackendOptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Flinkboot MiniCluster Integration")
class FlinkbootIT {

    private static MetricEvent metric(String key, long count, Duration processingTime, List<String> tags) {
        var event = new MetricEvent();
        event.key = key;
        event.count = count;
        event.processingTime = processingTime;
        event.tags = tags;
        return event;
    }

    @Nested
    @DisplayName("YAML bootstrap and MiniCluster execution")
    class BootstrapAndExecution {

        @Test
        @DisplayName("Should boot from YAML with checkpointing, hashmap state backend, and execute keyed aggregation on MiniCluster")
        void shouldBootFromYamlAndExecuteKeyedAggregation(@TempDir Path tempDir) throws Exception {
            var configFile = tempDir.resolve("job-configuration.yaml");
            var yaml = "name: \"core-streaming-it\"\n"
                + "environment:\n"
                + "  execution:\n"
                + "    runtime-mode: \"STREAMING\"\n"
                + "    parallelism: 2\n"
                + "    max-parallelism: 8\n"
                + "  checkpointing:\n"
                + "    enabled: true\n"
                + "    interval: \"PT5S\"\n"
                + "    mode: \"EXACTLY_ONCE\"\n"
                + "    storage: \"JOBMANAGER\"\n"
                + "  state-backend:\n"
                + "    type: \"HASHMAP\"\n"
                + "  restart-strategy:\n"
                + "    type: \"FIXED_DELAY\"\n"
                + "    fixed-delay:\n"
                + "      attempts: 2\n"
                + "      delay: \"PT0.1S\"\n";
            Files.writeString(configFile, yaml);

            var boot = Flinkboot.initialize("-flinkboot-configurations", "file:" + configFile);
            var job = boot.configuration(JobProperties.class);
            var env = boot.executionEnvironment(job);

            var results = env.fromData(
                    metric("clicks", 2L, Duration.ofMillis(10), List.of("web")),
                    metric("clicks", 3L, Duration.ofMillis(20), List.of("mobile")),
                    metric("orders", 5L, Duration.ofMillis(30), List.of("checkout"))
                )
                .keyBy(event -> event.key)
                .reduce((left, right) -> metric(
                    left.key,
                    left.count + right.count,
                    left.processingTime.plus(right.processingTime),
                    left.tags
                ))
                .executeAndCollect(job.name(), 10);

            Map<String, MetricEvent> byKey = results.stream()
                .collect(Collectors.toMap(event -> event.key, event -> event, (first, second) -> second));

            assertAll(
                () -> assertEquals("core-streaming-it", job.name()),
                () -> assertEquals(2, env.getParallelism()),
                () -> assertEquals(8, env.getMaxParallelism()),
                () -> assertTrue(env.getCheckpointConfig().isCheckpointingEnabled()),
                () -> assertEquals(5000L, env.getCheckpointInterval()),
                () -> assertEquals("hashmap", env.getConfiguration().get(StateBackendOptions.STATE_BACKEND)),
                () -> assertEquals("fixed-delay", env.getConfiguration().get(RestartStrategyOptions.RESTART_STRATEGY)),
                () -> assertEquals(2, env.getConfiguration().get(RestartStrategyOptions.RESTART_STRATEGY_FIXED_DELAY_ATTEMPTS)),
                () -> assertEquals(5L, byKey.get("clicks").count),
                () -> assertEquals(Duration.ofMillis(30), byKey.get("clicks").processingTime),
                () -> assertEquals(5L, byKey.get("orders").count),
                () -> assertEquals(List.of("checkout"), byKey.get("orders").tags)
            );
        }

        @Test
        @DisplayName("Should merge multi-file YAML configuration and execute batch pipeline on MiniCluster")
        void shouldMergeYamlConfigurationsAndExecuteBatchPipeline(@TempDir Path tempDir) throws Exception {
            var baseConfig = tempDir.resolve("base.yaml");
            var environmentConfig = tempDir.resolve("environment.yaml");

            Files.writeString(baseConfig, "name: \"batch-merge-it\"\n");
            Files.writeString(environmentConfig, "environment:\n"
                + "  execution:\n"
                + "    runtime-mode: \"BATCH\"\n"
                + "    parallelism: 1\n");

            var locations = "file:" + baseConfig + ",file:" + environmentConfig;
            var boot = Flinkboot.initialize("-flinkboot-configurations", locations);
            var job = boot.configuration(JobProperties.class);
            var env = boot.executionEnvironment(job);

            var results = env.fromData("alpha", "beta", "gamma")
                .map(String::toUpperCase)
                .executeAndCollect(job.name(), 10);

            assertAll(
                () -> assertEquals("batch-merge-it", job.name()),
                () -> assertEquals(RuntimeExecutionMode.BATCH, env.getConfiguration().get(ExecutionOptions.RUNTIME_MODE)),
                () -> assertEquals(1, env.getParallelism()),
                () -> assertEquals(List.of("ALPHA", "BETA", "GAMMA"), results)
            );
        }
    }
}
