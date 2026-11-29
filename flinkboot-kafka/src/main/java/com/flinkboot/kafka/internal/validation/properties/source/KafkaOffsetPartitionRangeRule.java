package com.flinkboot.kafka.internal.validation.properties.source;

import com.flinkboot.core.internal.validation.properties.PropertyViolation;
import com.flinkboot.core.internal.validation.properties.ValidationRule;
import com.flinkboot.kafka.api.properties.source.KafkaOffsetInitializer;
import com.flinkboot.kafka.api.properties.source.KafkaSourceProperties;
import com.flinkboot.kafka.api.properties.source.TopicPartitionOffsetProperties;
import org.apache.kafka.common.TopicPartition;

import java.util.HashMap;
import java.util.Objects;
import java.util.Optional;

/**
 * Validates that {@code starting-offsets.partitions} offsets are less than or equal to
 * {@code stopping-offsets.partitions} offsets for every shared {@code (topic, partition)}
 * when both offset configurations use {@link KafkaOffsetInitializer#OFFSETS}.
 */
public final class KafkaOffsetPartitionRangeRule implements ValidationRule<KafkaSourceProperties> {

    @Override
    public Optional<PropertyViolation> check(KafkaSourceProperties properties) {
        Objects.requireNonNull(properties, "properties must not be null");
        var starting = properties.startingOffsets();
        var stopping = properties.stoppingOffsets().orElse(null);
        if (starting == null || stopping == null) {
            return Optional.empty();
        }
        if (starting.strategy() != KafkaOffsetInitializer.OFFSETS || stopping.strategy() != KafkaOffsetInitializer.OFFSETS) {
            return Optional.empty();
        }
        var startingPartitions = starting.partitions();
        var stoppingPartitions = stopping.partitions();
        if (startingPartitions.isEmpty() || stoppingPartitions.isEmpty()) {
            return Optional.empty();
        }

        var startingOffsetsByPartition = new HashMap<TopicPartition, Long>(startingPartitions.size());
        for (var entry : startingPartitions) {
            if (!hasCompleteCoordinates(entry)) {
                continue;
            }
            startingOffsetsByPartition.putIfAbsent(
                new TopicPartition(entry.topic(), entry.partition()),
                entry.offset()
            );
        }

        for (var entry : stoppingPartitions) {
            if (!hasCompleteCoordinates(entry)) {
                continue;
            }
            var startOffset = startingOffsetsByPartition.get(new TopicPartition(entry.topic(), entry.partition()));
            if (startOffset == null) {
                continue;
            }
            var stopOffset = entry.offset();
            if (startOffset < 0 || stopOffset < 0) {
                continue;
            }
            if (startOffset > stopOffset) {
                return Optional.of(new PropertyViolation(
                    "stopping-offsets",
                    "stopping-offsets.partitions offset must be greater than or equal to starting-offsets.partitions offset for topic '"
                        + entry.topic() + "' partition " + entry.partition()
                ));
            }
        }
        return Optional.empty();
    }

    private static boolean hasCompleteCoordinates(TopicPartitionOffsetProperties entry) {
        if (entry == null || entry.topic() == null) {
            return false;
        }
        try {
            entry.partition();
            entry.offset();
            return true;
        } catch (NullPointerException ignored) {
            // partition() and offset() unbox @NotNull fields; incomplete entries are reported by field validation.
            return false;
        }
    }
}
