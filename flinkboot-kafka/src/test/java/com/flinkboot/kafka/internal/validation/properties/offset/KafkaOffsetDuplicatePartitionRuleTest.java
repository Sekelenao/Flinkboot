package com.flinkboot.kafka.internal.validation.properties.offset;

import com.flinkboot.core.internal.validation.properties.PropertyViolation;
import com.flinkboot.kafka.api.properties.source.KafkaOffsetInitializer;
import com.flinkboot.kafka.api.properties.source.KafkaOffsetProperties;
import com.flinkboot.kafka.api.properties.source.KafkaOffsetResetStrategy;
import com.flinkboot.kafka.api.properties.source.TopicPartitionOffsetProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("KafkaOffsetDuplicatePartitionRule")
class KafkaOffsetDuplicatePartitionRuleTest {

    private final KafkaOffsetDuplicatePartitionRule rule = new KafkaOffsetDuplicatePartitionRule();

    private static KafkaOffsetProperties offsetsWith(List<TopicPartitionOffsetProperties> partitions) {
        return new KafkaOffsetProperties(
            KafkaOffsetInitializer.OFFSETS,
            null,
            partitions,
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
    @DisplayName("Should pass when partitions is null")
    void shouldPassWhenPartitionsIsNull() {
        assertTrue(rule.check(offsetsWith(null)).isEmpty());
    }

    @Test
    @DisplayName("Should pass when partitions is empty")
    void shouldPassWhenPartitionsIsEmpty() {
        assertTrue(rule.check(offsetsWith(List.of())).isEmpty());
    }

    @Test
    @DisplayName("Should pass when partitions has a single entry")
    void shouldPassWhenSinglePartition() {
        var props = offsetsWith(List.of(new TopicPartitionOffsetProperties("t1", 0, 10L)));
        assertTrue(rule.check(props).isEmpty());
    }

    @Test
    @DisplayName("Should pass when entries share topic with distinct partitions")
    void shouldPassWhenDistinctPartitionsOnSameTopic() {
        var props = offsetsWith(List.of(
            new TopicPartitionOffsetProperties("t1", 0, 10L),
            new TopicPartitionOffsetProperties("t1", 1, 20L)
        ));
        assertTrue(rule.check(props).isEmpty());
    }

    @Test
    @DisplayName("Should pass when entries share partition index across distinct topics")
    void shouldPassWhenSamePartitionIndexOnDifferentTopics() {
        var props = offsetsWith(List.of(
            new TopicPartitionOffsetProperties("t1", 0, 10L),
            new TopicPartitionOffsetProperties("t2", 0, 20L)
        ));
        assertTrue(rule.check(props).isEmpty());
    }

    @Test
    @DisplayName("Should fail when partitions contain duplicate (topic, partition) entries")
    void shouldFailWhenDuplicateTopicPartition() {
        var props = offsetsWith(List.of(
            new TopicPartitionOffsetProperties("t1", 0, 10L),
            new TopicPartitionOffsetProperties("t1", 1, 15L),
            new TopicPartitionOffsetProperties("t1", 0, 20L)
        ));

        assertEquals(
            Optional.of(new PropertyViolation(
                "partitions",
                "partitions must not contain duplicate (topic, partition) entry: t1-0"
            )),
            rule.check(props)
        );
    }

    @Test
    @DisplayName("Should skip incomplete entries without throwing")
    void shouldSkipIncompleteEntries() {
        var props = offsetsWith(Arrays.asList(
            null,
            new TopicPartitionOffsetProperties(null, 0, 10L),
            new TopicPartitionOffsetProperties("t1", null, 10L),
            new TopicPartitionOffsetProperties("t1", 0, 10L)
        ));

        assertTrue(rule.check(props).isEmpty());
    }

    @Test
    @DisplayName("Should continue past incomplete entries and detect subsequent duplicates")
    void shouldDetectDuplicatesAfterIncompleteEntries() {
        var props = offsetsWith(Arrays.asList(
            null,
            new TopicPartitionOffsetProperties(null, 0, 10L),
            new TopicPartitionOffsetProperties("t1", null, 10L),
            new TopicPartitionOffsetProperties("t1", 0, 10L),
            new TopicPartitionOffsetProperties("t1", 0, 20L)
        ));

        var violation = rule.check(props).orElseThrow();
        assertEquals(
            new PropertyViolation("partitions", "partitions must not contain duplicate (topic, partition) entry: t1-0"),
            violation
        );
    }
}
