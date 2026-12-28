package com.flinkboot.kafka.api.properties.sink;

/**
 * Delivery consistency guarantee semantics for Kafka sink producers.
 */
public enum KafkaDeliveryGuarantee {
    /**
     * Exactly-once semantic guarantee using Kafka transactions.
     */
    EXACTLY_ONCE,
    /**
     * At-least-once semantic guarantee with checkpointed message acknowledgments.
     */
    AT_LEAST_ONCE,
    /**
     * No delivery guarantee (at-most-once / best effort fire-and-forget).
     */
    NONE
}
