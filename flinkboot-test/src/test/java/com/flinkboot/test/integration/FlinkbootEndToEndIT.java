package com.flinkboot.test.integration;

import com.flinkboot.core.api.Flinkboot;
import com.flinkboot.core.api.properties.JobProperties;
import com.flinkboot.test.api.assertion.FlinkbootAssertions;
import com.flinkboot.test.api.sink.CollectingSink;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

@DisplayName("Flinkboot End-to-End Integration")
class FlinkbootEndToEndIT {

    private static OrderEvent order(String orderId, Duration latency) {
        var event = new OrderEvent();
        event.orderId = orderId;
        event.latency = latency;
        return event;
    }

    @Test
    @DisplayName("Should validate POJO, boot Flinkboot from YAML, and collect records via CollectingSink on MiniCluster")
    void shouldValidatePojoAndCollectRecordsOnMiniCluster(@TempDir Path tempDir) throws Exception {
        FlinkbootAssertions.assertThat(OrderEvent.class).isPojo();

        var configFile = tempDir.resolve("job-configuration.yaml");
        var yaml = "name: \"e2e-collecting-sink-it\"\n"
            + "environment:\n"
            + "  execution:\n"
            + "    runtime-mode: \"BATCH\"\n"
            + "    parallelism: 2\n"
            + "  state-backend:\n"
            + "    type: \"HASHMAP\"\n";
        Files.writeString(configFile, yaml);

        var boot = Flinkboot.initialize("-flinkboot-configurations", "file:" + configFile);
        var job = boot.configuration(JobProperties.class);
        var env = boot.executionEnvironment(job);

        var first = order("ord-1", Duration.ofMillis(12));
        var second = order("ord-2", Duration.ofMillis(25));

        try (var sink = new CollectingSink<OrderEvent>()) {
            env.fromData(first, second)
                .rebalance()
                .sinkTo(sink);

            env.execute(job.name());

            FlinkbootAssertions.assertThat(sink)
                .hasSize(2)
                .anyMatch(event -> "ord-1".equals(event.orderId) && Duration.ofMillis(12).equals(event.latency))
                .anyMatch(event -> "ord-2".equals(event.orderId) && Duration.ofMillis(25).equals(event.latency));
        }
    }
}
