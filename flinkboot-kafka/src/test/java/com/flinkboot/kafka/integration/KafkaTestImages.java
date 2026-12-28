package com.flinkboot.kafka.integration;

import org.testcontainers.utility.DockerImageName;

final class KafkaTestImages {

    private static final String DEFAULT_KAFKA_IMAGE = "confluentinc/cp-kafka:7.6.1";
    private static final String KAFKA_IMAGE_PROPERTY = "flinkboot.it.kafka.image";

    private KafkaTestImages() {
        throw new AssertionError("You cannot instantiate this class");
    }

    static DockerImageName kafka() {
        return DockerImageName.parse(System.getProperty(KAFKA_IMAGE_PROPERTY, DEFAULT_KAFKA_IMAGE));
    }
}
