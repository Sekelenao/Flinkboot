package com.flinkboot.kafka.integration;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.flinkboot.core.api.Flinkboot;
import com.flinkboot.core.api.properties.JobProperties;
import com.flinkboot.kafka.api.properties.sink.KafkaDeliveryGuarantee;
import com.flinkboot.kafka.api.properties.sink.KafkaSinkProperties;
import com.flinkboot.kafka.api.properties.source.KafkaSourceProperties;
import com.flinkboot.kafka.api.sink.KafkaSinkFactory;
import com.flinkboot.kafka.api.source.KafkaSourceFactory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.api.common.serialization.SimpleStringSchema;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
@DisplayName("Kafka Connector Integration")
class KafkaConnectorIT {

    private static final String TOPIC = "flinkboot-it-events";
    private static final String TOPIC_EXACTLY_ONCE = "flinkboot-it-exactly-once-events";

    @Container
    private static final KafkaContainer KAFKA = new KafkaContainer(KafkaTestImages.kafka());

    static final class KafkaJobConfig {

        @Valid
        @NotNull
        private final JobProperties job;

        @Valid
        @NotNull
        private final KafkaSinkProperties sink;

        @Valid
        @NotNull
        private final KafkaSourceProperties source;

        @JsonCreator
        KafkaJobConfig(
            @JsonProperty("job") JobProperties job,
            @JsonProperty("sink") KafkaSinkProperties sink,
            @JsonProperty("source") KafkaSourceProperties source
        ) {
            this.job = job;
            this.sink = sink;
            this.source = source;
        }

        JobProperties job() {
            return job;
        }

        KafkaSinkProperties sink() {
            return sink;
        }

        KafkaSourceProperties source() {
            return source;
        }
    }

    @Test
    @DisplayName("Should produce and consume records end-to-end through Kafka using YAML configuration on MiniCluster")
    void shouldProduceAndConsumeRecordsEndToEnd(@TempDir Path tempDir) throws Exception {
        var bootstrapServers = KAFKA.getBootstrapServers();
        try (var admin = AdminClient.create(Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers))) {
            admin.createTopics(List.of(new NewTopic(TOPIC, 1, (short) 1))).all().get(30, TimeUnit.SECONDS);
        }

        var configFile = tempDir.resolve("kafka-job.yaml");
        var yaml = "job:\n"
            + "  name: \"kafka-connector-it\"\n"
            + "  environment:\n"
            + "    execution:\n"
            + "      parallelism: 1\n"
            + "sink:\n"
            + "  name: \"it-kafka-sink\"\n"
            + "  bootstrap-servers:\n"
            + "    - \"" + bootstrapServers + "\"\n"
            + "  topic: \"" + TOPIC + "\"\n"
            + "  delivery-guarantee: \"AT_LEAST_ONCE\"\n"
            + "  properties:\n"
            + "    acks: \"all\"\n"
            + "source:\n"
            + "  name: \"it-kafka-source\"\n"
            + "  bootstrap-servers:\n"
            + "    - \"" + bootstrapServers + "\"\n"
            + "  group-id: \"flinkboot-it-group\"\n"
            + "  client-id-prefix: \"it-client\"\n"
            + "  topics:\n"
            + "    - \"" + TOPIC + "\"\n"
            + "  starting-offsets:\n"
            + "    strategy: \"EARLIEST\"\n"
            + "  boundedness: \"BOUNDED\"\n"
            + "  stopping-offsets:\n"
            + "    strategy: \"LATEST\"\n"
            + "  properties:\n"
            + "    auto.offset.reset: \"earliest\"\n";
        Files.writeString(configFile, yaml);

        var boot = Flinkboot.initialize("-flinkboot-configurations", "file:" + configFile);
        var config = boot.configuration(KafkaJobConfig.class);

        var producerEnv = boot.executionEnvironment(config.job());
        var kafkaSink = KafkaSinkFactory.supplyFor(config.sink(), new SimpleStringSchema());
        producerEnv.fromData("event-1", "event-2", "event-3")
            .sinkTo(kafkaSink)
            .name(config.sink().name());
        producerEnv.execute("kafka-producer-it");

        var consumerEnv = boot.executionEnvironment(config.job());
        var kafkaSource = KafkaSourceFactory.supplyFor(config.source(), new SimpleStringSchema());
        var consumed = consumerEnv
            .fromSource(kafkaSource, WatermarkStrategy.noWatermarks(), config.source().name())
            .executeAndCollect("kafka-consumer-it", 10);

        assertAll(
            () -> assertEquals(KafkaDeliveryGuarantee.AT_LEAST_ONCE, config.sink().deliveryGuarantee()),
            () -> assertEquals("flinkboot-it-group", config.source().groupId().orElseThrow()),
            () -> assertEquals(3, consumed.size()),
            () -> assertEquals(Set.of("event-1", "event-2", "event-3"), new HashSet<>(consumed))
        );
    }

    @Test
    @DisplayName("Should produce and consume transactional records end-to-end with EXACTLY_ONCE delivery guarantee")
    void shouldProduceAndConsumeRecordsExactlyOnce(@TempDir Path tempDir) throws Exception {
        var bootstrapServers = KAFKA.getBootstrapServers();
        try (var admin = AdminClient.create(Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers))) {
            admin.createTopics(List.of(new NewTopic(TOPIC_EXACTLY_ONCE, 1, (short) 1))).all().get(30, TimeUnit.SECONDS);
        }

        var configFile = tempDir.resolve("kafka-exactly-once-job.yaml");
        var yaml = "job:\n"
            + "  name: \"kafka-connector-exactly-once-it\"\n"
            + "  environment:\n"
            + "    execution:\n"
            + "      parallelism: 1\n"
            + "    checkpointing:\n"
            + "      enabled: true\n"
            + "      interval: \"PT0.5S\"\n"
            + "      mode: \"EXACTLY_ONCE\"\n"
            + "sink:\n"
            + "  name: \"it-kafka-exactly-once-sink\"\n"
            + "  bootstrap-servers:\n"
            + "    - \"" + bootstrapServers + "\"\n"
            + "  topic: \"" + TOPIC_EXACTLY_ONCE + "\"\n"
            + "  delivery-guarantee: \"EXACTLY_ONCE\"\n"
            + "  transactional-id-prefix: \"flinkboot-it-tx\"\n"
            + "  properties:\n"
            + "    acks: \"all\"\n"
            + "    transaction.timeout.ms: \"60000\"\n"
            + "source:\n"
            + "  name: \"it-kafka-exactly-once-source\"\n"
            + "  bootstrap-servers:\n"
            + "    - \"" + bootstrapServers + "\"\n"
            + "  group-id: \"flinkboot-it-exactly-once-group\"\n"
            + "  client-id-prefix: \"it-eo-client\"\n"
            + "  topics:\n"
            + "    - \"" + TOPIC_EXACTLY_ONCE + "\"\n"
            + "  starting-offsets:\n"
            + "    strategy: \"EARLIEST\"\n"
            + "  boundedness: \"BOUNDED\"\n"
            + "  stopping-offsets:\n"
            + "    strategy: \"LATEST\"\n"
            + "  properties:\n"
            + "    auto.offset.reset: \"earliest\"\n"
            + "    isolation.level: \"read_committed\"\n";
        Files.writeString(configFile, yaml);

        var boot = Flinkboot.initialize("-flinkboot-configurations", "file:" + configFile);
        var config = boot.configuration(KafkaJobConfig.class);

        var producerEnv = boot.executionEnvironment(config.job());
        var kafkaSink = KafkaSinkFactory.supplyFor(config.sink(), new SimpleStringSchema());
        producerEnv.fromData("tx-event-1", "tx-event-2", "tx-event-3")
            .sinkTo(kafkaSink)
            .name(config.sink().name());
        producerEnv.execute("kafka-exactly-once-producer-it");

        var consumerEnv = boot.executionEnvironment(config.job());
        var kafkaSource = KafkaSourceFactory.supplyFor(config.source(), new SimpleStringSchema());
        var consumed = consumerEnv
            .fromSource(kafkaSource, WatermarkStrategy.noWatermarks(), config.source().name())
            .executeAndCollect("kafka-exactly-once-consumer-it", 10);

        assertAll(
            () -> assertEquals(KafkaDeliveryGuarantee.EXACTLY_ONCE, config.sink().deliveryGuarantee()),
            () -> assertEquals("flinkboot-it-tx", config.sink().transactionalIdPrefix().orElseThrow()),
            () -> assertEquals(3, consumed.size()),
            () -> assertEquals(Set.of("tx-event-1", "tx-event-2", "tx-event-3"), new HashSet<>(consumed))
        );
    }
}
