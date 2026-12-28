package com.flinkboot.kafka.api.properties.source;

/**
 * Offset initialization strategies for Kafka sources.
 */
public enum KafkaOffsetInitializer {
    /**
     * Use the earliest available offset in each partition.
     */
    EARLIEST(false),
    /**
     * Use the latest available offset (end) in each partition.
     */
    LATEST(false),
    /**
     * Use committed consumer group offsets.
     */
    COMMITTED(true),
    /**
     * Use committed consumer group offsets, falling back to earliest if none are committed.
     */
    COMMITTED_EARLIEST(true),
    /**
     * Use committed consumer group offsets, falling back to latest if none are committed.
     */
    COMMITTED_LATEST(true),
    /**
     * Use offsets corresponding to a specific timestamp (requires {@code timestamp}).
     */
    TIMESTAMP(false),
    /**
     * Use explicit partition offsets (requires {@code partitions}).
     */
    OFFSETS(false);

    private final boolean requiresGroupId;

    KafkaOffsetInitializer(boolean requiresGroupId) {
        this.requiresGroupId = requiresGroupId;
    }

    /**
     * Returns whether this strategy requires a Kafka consumer group ID.
     *
     * @return {@code true} if this strategy reads committed offsets from a consumer group
     */
    public boolean requiresGroupId() {
        return requiresGroupId;
    }
}
