package com.flinkboot.fluss.api.properties.source;

/**
 * Startup modes for Apache Fluss sources in Apache Flink pipelines.
 */
public enum FlussStartupMode {

    /**
     * Start reading from the earliest available offset or log.
     */
    EARLIEST,

    /**
     * Start reading from the latest available offset.
     */
    LATEST,

    /**
     * Perform a full snapshot scan followed by continuous log reading (for Primary Key tables).
     */
    FULL,

    /**
     * Start reading from a specific timestamp in milliseconds.
     */
    TIMESTAMP
}
