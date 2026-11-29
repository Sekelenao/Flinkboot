package com.flinkboot.fluss.integration;

import org.testcontainers.utility.DockerImageName;

final class FlussTestImages {

    private static final String DEFAULT_FLUSS_IMAGE = "apache/fluss:1.0.0";
    private static final String DEFAULT_ZOOKEEPER_IMAGE = "zookeeper:3.9.2";
    private static final String FLUSS_IMAGE_PROPERTY = "flinkboot.it.fluss.image";
    private static final String ZOOKEEPER_IMAGE_PROPERTY = "flinkboot.it.zookeeper.image";

    private FlussTestImages() {
        throw new AssertionError("You cannot instantiate this class");
    }

    static DockerImageName fluss() {
        return DockerImageName.parse(System.getProperty(FLUSS_IMAGE_PROPERTY, DEFAULT_FLUSS_IMAGE));
    }

    static DockerImageName zookeeper() {
        return DockerImageName.parse(System.getProperty(ZOOKEEPER_IMAGE_PROPERTY, DEFAULT_ZOOKEEPER_IMAGE));
    }
}
