package com.flinkboot.kafka.internal.validation.properties.source;

import com.flinkboot.core.internal.validation.properties.PropertyViolation;
import com.flinkboot.kafka.api.properties.source.KafkaBoundedness;
import com.flinkboot.kafka.api.properties.source.KafkaOffsetInitializer;
import com.flinkboot.kafka.api.properties.source.KafkaOffsetProperties;
import com.flinkboot.kafka.api.properties.source.KafkaOffsetResetStrategy;
import com.flinkboot.kafka.api.properties.source.KafkaSourceProperties;
import com.flinkboot.kafka.api.properties.source.TopicPartitionOffsetProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("KafkaOffsetPartitionRangeRule")
class KafkaOffsetPartitionRangeRuleTest {

    private final KafkaOffsetPartitionRangeRule rule = new KafkaOffsetPartitionRangeRule();

    private static KafkaSourceProperties sourceWithOffsets(
        KafkaOffsetProperties starting,
        KafkaOffsetProperties stopping
    ) {
        return new KafkaSourceProperties(
            null,
            List.of("localhost:9092"),
            null,
            null,
            List.of("t1"),
            null,
            null,
            starting,
            stopping == null ? null : KafkaBoundedness.BOUNDED,
            stopping,
            null
        );
    }

    private static KafkaOffsetProperties partitionOffsets(TopicPartitionOffsetProperties... partitions) {
        return new KafkaOffsetProperties(
            KafkaOffsetInitializer.OFFSETS,
            null,
            List.of(partitions),
            KafkaOffsetResetStrategy.EARLIEST
        );
    }

    @Test
    @DisplayName("Should throw NullPointerException when properties is null")
    void shouldThrowWhenPropertiesIsNull() {
        var exception = assertThrows(NullPointerException.class, () -> rule.check(null));
        assertEquals("properties must not be null", exception.getMessage());
    }

    @Test
    @DisplayName("Should pass when starting-offsets is null")
    void shouldPassWhenStartingOffsetsIsNull() {
        var stopping = partitionOffsets(new TopicPartitionOffsetProperties("t1", 0, 10L));
        assertTrue(rule.check(sourceWithOffsets(null, stopping)).isEmpty());
    }

    @Test
    @DisplayName("Should pass when stopping-offsets is absent")
    void shouldPassWhenStoppingOffsetsIsAbsent() {
        var starting = partitionOffsets(new TopicPartitionOffsetProperties("t1", 0, 10L));
        assertTrue(rule.check(sourceWithOffsets(starting, null)).isEmpty());
    }

    @Test
    @DisplayName("Should pass when starting-offsets strategy is not OFFSETS")
    void shouldPassWhenStartingStrategyIsNotOffsets() {
        var starting = new KafkaOffsetProperties(KafkaOffsetInitializer.EARLIEST, null, null, null);
        var stopping = partitionOffsets(new TopicPartitionOffsetProperties("t1", 0, 10L));
        assertTrue(rule.check(sourceWithOffsets(starting, stopping)).isEmpty());
    }

    @Test
    @DisplayName("Should pass when stopping-offsets strategy is not OFFSETS")
    void shouldPassWhenStoppingStrategyIsNotOffsets() {
        var starting = partitionOffsets(new TopicPartitionOffsetProperties("t1", 0, 10L));
        var stopping = new KafkaOffsetProperties(KafkaOffsetInitializer.LATEST, null, null, null);
        assertTrue(rule.check(sourceWithOffsets(starting, stopping)).isEmpty());
    }

    @Test
    @DisplayName("Should pass when either partitions list is empty")
    void shouldPassWhenPartitionsAreEmpty() {
        var populated = partitionOffsets(new TopicPartitionOffsetProperties("t1", 0, 10L));
        var empty = new KafkaOffsetProperties(KafkaOffsetInitializer.OFFSETS, null, null, KafkaOffsetResetStrategy.EARLIEST);

        assertTrue(rule.check(sourceWithOffsets(empty, populated)).isEmpty());
        assertTrue(rule.check(sourceWithOffsets(populated, empty)).isEmpty());
    }

    @Test
    @DisplayName("Should pass when starting-offsets and stopping-offsets specify disjoint topic partitions")
    void shouldPassWhenPartitionsAreDisjoint() {
        var starting = partitionOffsets(
            new TopicPartitionOffsetProperties("t1", 0, 100L),
            new TopicPartitionOffsetProperties("t2", 0, 200L)
        );
        var stopping = partitionOffsets(
            new TopicPartitionOffsetProperties("t1", 1, 50L),
            new TopicPartitionOffsetProperties("t3", 0, 50L)
        );

        assertTrue(rule.check(sourceWithOffsets(starting, stopping)).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
        "-1, 10",
        "10, -1"
    })
    @DisplayName("Should pass when either offset is negative (delegated to field validation)")
    void shouldPassWhenEitherOffsetIsNegative(long start, long stop) {
        var starting = partitionOffsets(new TopicPartitionOffsetProperties("t1", 0, start));
        var stopping = partitionOffsets(new TopicPartitionOffsetProperties("t1", 0, stop));

        assertTrue(rule.check(sourceWithOffsets(starting, stopping)).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
        "0, 0",
        "10, 10",
        "10, 20"
    })
    @DisplayName("Should pass when starting offset is less than or equal to stopping offset for shared partition")
    void shouldPassWhenStartingOffsetIsLessThanOrEqualToStoppingOffset(long start, long stop) {
        var starting = partitionOffsets(new TopicPartitionOffsetProperties("t1", 0, start));
        var stopping = partitionOffsets(new TopicPartitionOffsetProperties("t1", 0, stop));

        assertTrue(rule.check(sourceWithOffsets(starting, stopping)).isEmpty());
    }

    @Test
    @DisplayName("Should fail when starting offset is greater than stopping offset for shared partition")
    void shouldFailWhenStartingOffsetIsGreaterThanStoppingOffset() {
        var starting = partitionOffsets(new TopicPartitionOffsetProperties("t1", 0, 20L));
        var stopping = partitionOffsets(new TopicPartitionOffsetProperties("t1", 0, 10L));

        assertEquals(
            Optional.of(new PropertyViolation(
                "stopping-offsets",
                "stopping-offsets.partitions offset must be greater than or equal to starting-offsets.partitions offset for topic 't1' partition 0"
            )),
            rule.check(sourceWithOffsets(starting, stopping))
        );
    }

    @Test
    @DisplayName("Should fail on the offending partition when multiple partitions are configured")
    void shouldFailOnOffendingPartitionAmongMultiple() {
        var starting = partitionOffsets(
            new TopicPartitionOffsetProperties("t1", 0, 10L),
            new TopicPartitionOffsetProperties("t1", 1, 50L)
        );
        var stopping = partitionOffsets(
            new TopicPartitionOffsetProperties("t1", 0, 20L),
            new TopicPartitionOffsetProperties("t1", 1, 40L)
        );

        assertEquals(
            Optional.of(new PropertyViolation(
                "stopping-offsets",
                "stopping-offsets.partitions offset must be greater than or equal to starting-offsets.partitions offset for topic 't1' partition 1"
            )),
            rule.check(sourceWithOffsets(starting, stopping))
        );
    }

    @Test
    @DisplayName("Should skip null entries and incomplete partition coordinates without throwing")
    void shouldSkipNullAndIncompleteEntries() {
        var starting = new KafkaOffsetProperties(
            KafkaOffsetInitializer.OFFSETS,
            null,
            Arrays.asList(
                null,
                new TopicPartitionOffsetProperties(null, 0, 100L),
                new TopicPartitionOffsetProperties("t1", null, 100L),
                new TopicPartitionOffsetProperties("t1", 0, null),
                new TopicPartitionOffsetProperties("t1", 1, 10L)
            ),
            KafkaOffsetResetStrategy.EARLIEST
        );
        var stopping = new KafkaOffsetProperties(
            KafkaOffsetInitializer.OFFSETS,
            null,
            Arrays.asList(
                null,
                new TopicPartitionOffsetProperties(null, 0, 10L),
                new TopicPartitionOffsetProperties("t1", null, 10L),
                new TopicPartitionOffsetProperties("t1", 0, null),
                new TopicPartitionOffsetProperties("t1", 1, 20L)
            ),
            KafkaOffsetResetStrategy.LATEST
        );

        assertTrue(rule.check(sourceWithOffsets(starting, stopping)).isEmpty());
    }

    @Test
    @DisplayName("Should keep first entry when starting-offsets contains duplicate topic-partition")
    void shouldKeepFirstEntryOnDuplicateStartingPartition() {
        var starting = partitionOffsets(
            new TopicPartitionOffsetProperties("t1", 0, 50L),
            new TopicPartitionOffsetProperties("t1", 0, 10L)
        );
        var stopping = partitionOffsets(
            new TopicPartitionOffsetProperties("t1", 0, 30L)
        );

        assertEquals(
            Optional.of(new PropertyViolation(
                "stopping-offsets",
                "stopping-offsets.partitions offset must be greater than or equal to starting-offsets.partitions offset for topic 't1' partition 0"
            )),
            rule.check(sourceWithOffsets(starting, stopping))
        );
    }
}
