package com.flinkboot.kafka.api.properties.source;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("KafkaOffsetInitializer")
class KafkaOffsetInitializerTest {

    @Nested
    @DisplayName("Group ID Requirement")
    class GroupIdRequirement {

        @ParameterizedTest
        @EnumSource(value = KafkaOffsetInitializer.class, names = {"COMMITTED", "COMMITTED_EARLIEST", "COMMITTED_LATEST"})
        @DisplayName("Should require group-id for committed offset strategies")
        void shouldRequireGroupIdForCommittedStrategies(KafkaOffsetInitializer initializer) {
            assertTrue(initializer.requiresGroupId());
        }

        @ParameterizedTest
        @EnumSource(value = KafkaOffsetInitializer.class, names = {"EARLIEST", "LATEST", "TIMESTAMP", "OFFSETS"})
        @DisplayName("Should not require group-id for non-committed offset strategies")
        void shouldNotRequireGroupIdForNonCommittedStrategies(KafkaOffsetInitializer initializer) {
            assertFalse(initializer.requiresGroupId());
        }
    }
}
