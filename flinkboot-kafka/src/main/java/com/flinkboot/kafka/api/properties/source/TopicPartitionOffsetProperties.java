package com.flinkboot.kafka.api.properties.source;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.flinkboot.core.internal.annotation.Generated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.io.Serializable;
import java.util.Objects;

/**
 * Configuration properties specifying a starting offset for a specific Kafka topic partition.
 */
public final class TopicPartitionOffsetProperties implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank
    private final String topic;

    @NotNull
    @PositiveOrZero
    private final Integer partition;

    @NotNull
    @PositiveOrZero
    private final Long offset;

    /**
     * Creates a new {@code TopicPartitionOffsetProperties} instance.
     *
     * @param topic     Kafka topic name
     * @param partition partition index (0-indexed)
     * @param offset    starting offset in the partition
     */
    @JsonCreator
    public TopicPartitionOffsetProperties(
        @JsonProperty("topic") String topic,
        @JsonProperty("partition") Integer partition,
        @JsonProperty("offset") Long offset
    ) {
        this.topic = topic;
        this.partition = partition;
        this.offset = offset;
    }

    /**
     * Returns the topic name.
     *
     * @return the topic name
     */
    public String topic() {
        return topic;
    }

    /**
     * Returns the partition index.
     *
     * @return the partition index
     */
    public int partition() {
        return partition;
    }

    /**
     * Returns the partition starting offset.
     *
     * @return the starting offset
     */
    public long offset() {
        return offset;
    }

    /**
     * Returns whether topic, partition, and offset are all non-null.
     *
     * @return {@code true} if all coordinates are present
     */
    public boolean hasCompleteCoordinates() {
        return topic != null && partition != null && offset != null;
    }

    @Override
    @Generated
    public boolean equals(Object other) {
        if (!(other instanceof TopicPartitionOffsetProperties)) {
            return false;
        }
        var o = (TopicPartitionOffsetProperties) other;
        return Objects.equals(topic, o.topic)
            && Objects.equals(partition, o.partition)
            && Objects.equals(offset, o.offset);
    }

    @Override
    @Generated
    public int hashCode() {
        return Objects.hash(topic, partition, offset);
    }

    @Override
    @Generated
    public String toString() {
        return "TopicPartitionOffsetProperties{" +
            "topic='" + topic + '\'' +
            ", partition=" + partition +
            ", offset=" + offset +
            '}';
    }
}
