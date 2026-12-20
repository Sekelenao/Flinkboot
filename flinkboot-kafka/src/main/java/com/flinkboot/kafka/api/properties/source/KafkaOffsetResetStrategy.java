package com.flinkboot.kafka.api.properties.source;

/**
 * Reset strategy for partitions without explicit offsets when specific offsets are configured.
 */
public enum KafkaOffsetResetStrategy {

    /**
     * Automatically reset the offset to the earliest offset.
     */
    EARLIEST,

    /**
     * Automatically reset the offset to the latest offset.
     */
    LATEST,

    /**
     * Throw exception to the consumer if no previous offset is found for the consumer's group.
     */
    NONE
}
