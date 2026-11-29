package com.flinkboot.fluss.integration;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flinkboot.core.api.Flinkboot;
import com.flinkboot.core.api.properties.JobProperties;
import com.flinkboot.fluss.api.properties.sink.FlussSinkProperties;
import com.flinkboot.fluss.api.properties.source.FlussSourceProperties;
import com.flinkboot.fluss.api.properties.source.FlussStartupMode;
import com.flinkboot.fluss.api.sink.FlussSinkFactory;
import com.flinkboot.fluss.api.source.FlussSourceFactory;
import com.github.dockerjava.api.model.ExposedPort;
import com.github.dockerjava.api.model.PortBinding;
import com.github.dockerjava.api.model.Ports;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.fluss.client.ConnectionFactory;
import org.apache.fluss.client.initializer.OffsetsInitializer;
import org.apache.fluss.config.Configuration;
import org.apache.fluss.flink.row.OperationType;
import org.apache.fluss.flink.row.RowWithOp;
import org.apache.fluss.flink.sink.serializer.FlussSerializationSchema;
import org.apache.fluss.flink.source.deserializer.JsonStringDeserializationSchema;
import org.apache.fluss.metadata.DatabaseDescriptor;
import org.apache.fluss.metadata.Schema;
import org.apache.fluss.metadata.TableDescriptor;
import org.apache.fluss.metadata.TablePath;
import org.apache.fluss.row.BinaryString;
import org.apache.fluss.row.GenericRow;
import org.apache.fluss.types.DataTypes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
@DisplayName("Fluss Connector Integration")
class FlussConnectorIT {

    private static final String DATABASE = "flinkboot_it";
    private static final String TABLE = "events";
    private static final int COORDINATOR_HOST_PORT = allocateFreePort();
    private static final int TABLET_HOST_PORT = allocateFreePort();

    private static final Network NETWORK = Network.newNetwork();

    @Container
    private static final GenericContainer<?> ZOOKEEPER = new GenericContainer<>(FlussTestImages.zookeeper())
        .withNetwork(NETWORK)
        .withNetworkAliases("zookeeper")
        .withExposedPorts(2181);

    @Container
    private static final GenericContainer<?> COORDINATOR = new GenericContainer<>(FlussTestImages.fluss())
        .dependsOn(ZOOKEEPER)
        .withNetwork(NETWORK)
        .withNetworkAliases("coordinator-server")
        .withCommand("coordinatorServer")
        .withExposedPorts(9124)
        .withCreateContainerCmdModifier(cmd -> cmd.getHostConfig()
            .withPortBindings(new PortBinding(
                Ports.Binding.bindPort(COORDINATOR_HOST_PORT),
                new ExposedPort(9124)
            )))
        .withEnv("FLUSS_PROPERTIES",
            "zookeeper.address: zookeeper:2181\n"
                + "bind.listeners: INTERNAL://coordinator-server:9123, CLIENT://0.0.0.0:9124\n"
                + "advertised.listeners: CLIENT://localhost:" + COORDINATOR_HOST_PORT + "\n"
                + "internal.listener.name: INTERNAL\n"
                + "remote.data.dir: /tmp/fluss/remote-data\n")
        .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofMinutes(2)));

    @Container
    private static final GenericContainer<?> TABLET_SERVER = new GenericContainer<>(FlussTestImages.fluss())
        .dependsOn(COORDINATOR)
        .withNetwork(NETWORK)
        .withNetworkAliases("tablet-server")
        .withCommand("tabletServer")
        .withExposedPorts(9124)
        .withCreateContainerCmdModifier(cmd -> cmd.getHostConfig()
            .withPortBindings(new PortBinding(
                Ports.Binding.bindPort(TABLET_HOST_PORT),
                new ExposedPort(9124)
            )))
        .withEnv("FLUSS_PROPERTIES",
            "zookeeper.address: zookeeper:2181\n"
                + "tablet-server.id: 0\n"
                + "bind.listeners: INTERNAL://tablet-server:9123, CLIENT://0.0.0.0:9124\n"
                + "advertised.listeners: CLIENT://localhost:" + TABLET_HOST_PORT + "\n"
                + "internal.listener.name: INTERNAL\n"
                + "data.dir: /tmp/fluss/data\n"
                + "remote.data.dir: /tmp/fluss/remote-data\n")
        .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofMinutes(2)));

    static final class FlussJobConfig {

        @Valid
        @NotNull
        private final JobProperties job;

        @Valid
        @NotNull
        private final FlussSinkProperties sink;

        @Valid
        @NotNull
        private final FlussSourceProperties source;

        @JsonCreator
        FlussJobConfig(
            @JsonProperty("job") JobProperties job,
            @JsonProperty("sink") FlussSinkProperties sink,
            @JsonProperty("source") FlussSourceProperties source
        ) {
            this.job = job;
            this.sink = sink;
            this.source = source;
        }

        JobProperties job() {
            return job;
        }

        FlussSinkProperties sink() {
            return sink;
        }

        FlussSourceProperties source() {
            return source;
        }
    }

    static final class EventSerializationSchema implements FlussSerializationSchema<String> {

        private static final long serialVersionUID = 1L;

        @Override
        public void open(InitializationContext context) {
        }

        @Override
        public RowWithOp serialize(String element) {
            var parts = element.split(":", 2);
            var row = new GenericRow(2);
            row.setField(0, Long.parseLong(parts[0]));
            row.setField(1, BinaryString.fromString(parts[1]));
            return new RowWithOp(row, OperationType.APPEND);
        }
    }

    private static int allocateFreePort() {
        try (var socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException exception) {
            throw new UncheckedIOException("Failed to allocate free port for Fluss container", exception);
        }
    }

    @Test
    @DisplayName("Should write and read records end-to-end through Fluss using YAML configuration on MiniCluster")
    void shouldWriteAndReadRecordsEndToEnd(@TempDir Path tempDir) throws Exception {
        var bootstrapServer = "localhost:" + COORDINATOR_HOST_PORT;

        var clientConfig = new Configuration();
        clientConfig.setString("bootstrap.servers", bootstrapServer);
        try (var connection = ConnectionFactory.createConnection(clientConfig);
             var admin = connection.getAdmin()) {
            admin.createDatabase(DATABASE, DatabaseDescriptor.EMPTY, true).get(30, TimeUnit.SECONDS);
            var tableDescriptor = TableDescriptor.builder()
                .schema(Schema.newBuilder()
                    .column("id", DataTypes.BIGINT())
                    .column("payload", DataTypes.STRING())
                    .build())
                .build();
            admin.createTable(TablePath.of(DATABASE, TABLE), tableDescriptor, true).get(30, TimeUnit.SECONDS);
        }

        var configFile = tempDir.resolve("fluss-job.yaml");
        var yaml = "job:\n"
            + "  name: \"fluss-connector-it\"\n"
            + "  environment:\n"
            + "    execution:\n"
            + "      parallelism: 1\n"
            + "sink:\n"
            + "  name: \"it-fluss-sink\"\n"
            + "  bootstrap-servers:\n"
            + "    - \"" + bootstrapServer + "\"\n"
            + "  database: \"" + DATABASE + "\"\n"
            + "  table: \"" + TABLE + "\"\n"
            + "  properties:\n"
            + "    client.writer.acks: \"all\"\n"
            + "source:\n"
            + "  name: \"it-fluss-source\"\n"
            + "  bootstrap-servers:\n"
            + "    - \"" + bootstrapServer + "\"\n"
            + "  database: \"" + DATABASE + "\"\n"
            + "  table: \"" + TABLE + "\"\n"
            + "  startup-mode: \"EARLIEST\"\n"
            + "  properties:\n"
            + "    client.scanner.log.max-poll-records: \"100\"\n";
        Files.writeString(configFile, yaml);

        var boot = Flinkboot.initialize("-flinkboot-configurations", "file:" + configFile);
        var config = boot.configuration(FlussJobConfig.class);

        var writerEnv = boot.executionEnvironment(config.job());
        var flussSink = FlussSinkFactory.supplyFor(config.sink(), new EventSerializationSchema());
        writerEnv.fromData("1:alpha", "2:beta", "3:gamma")
            .sinkTo(flussSink)
            .name(config.sink().name());
        writerEnv.execute("fluss-writer-it");

        var readerEnv = boot.executionEnvironment(config.job());
        var flussSource = FlussSourceFactory
            .supplyBuilderFor(config.source(), new JsonStringDeserializationSchema())
            .setBounded()
            .setStoppingOffsets(OffsetsInitializer.latest())
            .build();
        var consumed = readerEnv
            .fromSource(flussSource, WatermarkStrategy.noWatermarks(), config.source().name())
            .executeAndCollect("fluss-reader-it", 10);

        var mapper = new ObjectMapper();
        var rows = new HashSet<String>();
        for (var json : consumed) {
            var node = mapper.readTree(json);
            assertEquals("APPEND_ONLY", node.get("change_type").asText());
            rows.add(node.get("row").toString());
        }

        assertAll(
            () -> assertEquals(FlussStartupMode.EARLIEST, config.source().startupMode()),
            () -> assertEquals("all", config.sink().properties().get("client.writer.acks")),
            () -> assertEquals("100", config.source().properties().get("client.scanner.log.max-poll-records")),
            () -> assertEquals(3, consumed.size()),
            () -> assertEquals(
                Set.of(
                    "{\"id\":1,\"payload\":\"alpha\"}",
                    "{\"id\":2,\"payload\":\"beta\"}",
                    "{\"id\":3,\"payload\":\"gamma\"}"
                ),
                rows
            )
        );
    }
}
