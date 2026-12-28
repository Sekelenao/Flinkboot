package com.flinkboot.kafka.internal.validation.properties.offset;

import com.flinkboot.core.internal.validation.properties.PropertyViolation;
import com.flinkboot.core.internal.validation.properties.ValidationRule;
import com.flinkboot.kafka.api.properties.source.KafkaOffsetProperties;
import com.flinkboot.kafka.api.properties.source.TopicPartitionOffsetProperties;
import org.apache.kafka.common.TopicPartition;

import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;

/**
 * Validates that {@code partitions} in {@link KafkaOffsetProperties} does not contain duplicate
 * {@code (topic, partition)} entries.
 */
public final class KafkaOffsetDuplicatePartitionRule implements ValidationRule<KafkaOffsetProperties> {

    @Override
    public Optional<PropertyViolation> check(KafkaOffsetProperties properties) {
        Objects.requireNonNull(properties, "properties must not be null");
        var partitions = properties.partitions();
        if (partitions.size() < 2) {
            return Optional.empty();
        }
        var seen = new HashSet<TopicPartition>(partitions.size());
        for (var entry : partitions) {
            var topicPartition = toTopicPartition(entry);
            if (topicPartition == null) {
                continue;
            }
            if (!seen.add(topicPartition)) {
                return Optional.of(new PropertyViolation(
                    "partitions",
                    "partitions must not contain duplicate (topic, partition) entry: " + topicPartition
                ));
            }
        }
        return Optional.empty();
    }

    private static TopicPartition toTopicPartition(TopicPartitionOffsetProperties entry) {
        if (entry == null || entry.topic() == null) {
            return null;
        }
        try {
            return new TopicPartition(entry.topic(), entry.partition());
        } catch (NullPointerException ignored) {
            // partition() unboxes @NotNull Integer; incomplete entries are reported by field validation.
            return null;
        }
    }
}
