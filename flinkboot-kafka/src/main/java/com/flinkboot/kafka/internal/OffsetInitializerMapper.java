package com.flinkboot.kafka.internal;

import com.flinkboot.kafka.api.properties.source.KafkaOffsetProperties;
import com.flinkboot.kafka.api.properties.source.KafkaOffsetResetStrategy;
import com.flinkboot.kafka.api.properties.source.TopicPartitionOffsetProperties;
import org.apache.flink.connector.kafka.source.enumerator.initializer.OffsetsInitializer;
import org.apache.kafka.clients.consumer.OffsetResetStrategy;
import org.apache.kafka.common.TopicPartition;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public final class OffsetInitializerMapper {

    private OffsetInitializerMapper() {
        throw new AssertionError("You cannot instantiate this class");
    }

    public static OffsetsInitializer map(KafkaOffsetProperties properties) {
        Objects.requireNonNull(properties, "properties must not be null");
        var strategy = Objects.requireNonNull(properties.strategy(), "strategy must not be null");
        switch (strategy) {
            case EARLIEST:
                return OffsetsInitializer.earliest();
            case LATEST:
                return OffsetsInitializer.latest();
            case COMMITTED:
                return OffsetsInitializer.committedOffsets();
            case COMMITTED_EARLIEST:
                return OffsetsInitializer.committedOffsets(OffsetResetStrategy.EARLIEST);
            case COMMITTED_LATEST:
                return OffsetsInitializer.committedOffsets(OffsetResetStrategy.LATEST);
            case TIMESTAMP:
                return OffsetsInitializer.timestamp(properties.timestamp().orElseThrow());
            case OFFSETS:
                return offsetsPerPartition(properties.partitions(), properties.resetStrategy().orElseThrow());
        }
        throw new AssertionError("Unsupported offset initializer strategy: " + strategy);
    }

    private static OffsetsInitializer offsetsPerPartition(
        List<TopicPartitionOffsetProperties> partitionOffsets,
        KafkaOffsetResetStrategy resetStrategy
    ) {
        var offsetInitializerConfiguration = partitionOffsets.stream()
            .collect(Collectors.toMap(
                entry -> new TopicPartition(entry.topic(), entry.partition()),
                TopicPartitionOffsetProperties::offset
            ));
        return OffsetsInitializer.offsets(offsetInitializerConfiguration, mapResetStrategy(resetStrategy));
    }

    private static OffsetResetStrategy mapResetStrategy(KafkaOffsetResetStrategy resetStrategy) {
        switch (resetStrategy) {
            case EARLIEST:
                return OffsetResetStrategy.EARLIEST;
            case LATEST:
                return OffsetResetStrategy.LATEST;
            case NONE:
                return OffsetResetStrategy.NONE;
        }
        throw new AssertionError("Unsupported offset reset strategy: " + resetStrategy);
    }
}
