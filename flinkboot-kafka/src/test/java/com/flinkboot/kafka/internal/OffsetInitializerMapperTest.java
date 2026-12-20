package com.flinkboot.kafka.internal;

import com.flinkboot.kafka.api.properties.source.KafkaOffsetInitializer;
import com.flinkboot.kafka.api.properties.source.KafkaOffsetProperties;
import com.flinkboot.kafka.api.properties.source.KafkaOffsetResetStrategy;
import com.flinkboot.kafka.api.properties.source.TopicPartitionOffsetProperties;
import org.apache.flink.connector.kafka.source.enumerator.initializer.OffsetsInitializer;
import org.apache.flink.connector.kafka.source.split.KafkaPartitionSplit;
import org.apache.kafka.clients.consumer.OffsetAndTimestamp;
import org.apache.kafka.clients.consumer.OffsetResetStrategy;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("OffsetInitializerMapper")
class OffsetInitializerMapperTest {

    private static final TopicPartition TEST_PARTITION = new TopicPartition("test-topic", 0);

    @Test
    @DisplayName("Private constructor should throw AssertionError")
    void testConstructorIsPrivate() throws Exception {
        var constructor = OffsetInitializerMapper.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        var exception = assertThrows(InvocationTargetException.class, constructor::newInstance);
        assertInstanceOf(AssertionError.class, exception.getCause());
    }

    @Test
    @DisplayName("Should throw NullPointerException when properties is null")
    void shouldThrowWhenPropertiesIsNull() {
        var ex = assertThrows(NullPointerException.class, () -> OffsetInitializerMapper.map(null));
        assertEquals("properties must not be null", ex.getMessage());
    }

    @Test
    @DisplayName("Should throw NullPointerException when strategy is null")
    void shouldThrowWhenStrategyIsNull() {
        var props = new KafkaOffsetProperties(null, null, null, null);
        var ex = assertThrows(NullPointerException.class, () -> OffsetInitializerMapper.map(props));
        assertEquals("strategy must not be null", ex.getMessage());
    }

    @Test
    @DisplayName("Should map EARLIEST and COMMITTED strategies to exact starting offsets and reset strategies")
    void shouldMapReaderHandledStrategies() {
        var earliest = OffsetInitializerMapper.map(new KafkaOffsetProperties(KafkaOffsetInitializer.EARLIEST, null, null, null));
        var committed = OffsetInitializerMapper.map(new KafkaOffsetProperties(KafkaOffsetInitializer.COMMITTED, null, null, null));
        var committedEarliest = OffsetInitializerMapper.map(new KafkaOffsetProperties(KafkaOffsetInitializer.COMMITTED_EARLIEST, null, null, null));
        var committedLatest = OffsetInitializerMapper.map(new KafkaOffsetProperties(KafkaOffsetInitializer.COMMITTED_LATEST, null, null, null));

        assertAll(
            () -> assertEquals(Map.of(TEST_PARTITION, KafkaPartitionSplit.EARLIEST_OFFSET),
                earliest.getPartitionOffsets(List.of(TEST_PARTITION), null)),
            () -> assertEquals(OffsetResetStrategy.EARLIEST, earliest.getAutoOffsetResetStrategy()),
            () -> assertEquals(Map.of(TEST_PARTITION, KafkaPartitionSplit.COMMITTED_OFFSET),
                committed.getPartitionOffsets(List.of(TEST_PARTITION), null)),
            () -> assertEquals(OffsetResetStrategy.NONE, committed.getAutoOffsetResetStrategy()),
            () -> assertEquals(Map.of(TEST_PARTITION, KafkaPartitionSplit.COMMITTED_OFFSET),
                committedEarliest.getPartitionOffsets(List.of(TEST_PARTITION), null)),
            () -> assertEquals(OffsetResetStrategy.EARLIEST, committedEarliest.getAutoOffsetResetStrategy()),
            () -> assertEquals(Map.of(TEST_PARTITION, KafkaPartitionSplit.COMMITTED_OFFSET),
                committedLatest.getPartitionOffsets(List.of(TEST_PARTITION), null)),
            () -> assertEquals(OffsetResetStrategy.LATEST, committedLatest.getAutoOffsetResetStrategy())
        );
    }

    @Test
    @DisplayName("Should map LATEST strategy using end offsets retriever")
    void shouldMapLatestStrategy() {
        var latest = OffsetInitializerMapper.map(new KafkaOffsetProperties(KafkaOffsetInitializer.LATEST, null, null, null));
        var retriever = mock(OffsetsInitializer.PartitionOffsetsRetriever.class);
        when(retriever.endOffsets(List.of(TEST_PARTITION))).thenReturn(Map.of(TEST_PARTITION, 99L));

        assertAll(
            () -> assertEquals(OffsetResetStrategy.LATEST, latest.getAutoOffsetResetStrategy()),
            () -> assertEquals(Map.of(TEST_PARTITION, 99L), latest.getPartitionOffsets(List.of(TEST_PARTITION), retriever))
        );
        verify(retriever).endOffsets(List.of(TEST_PARTITION));
    }

    @Test
    @DisplayName("Should map TIMESTAMP strategy with configured timestamp")
    void shouldMapTimestampStrategy() {
        var timestamp = 1689717600000L;
        var initializer = OffsetInitializerMapper.map(
            new KafkaOffsetProperties(KafkaOffsetInitializer.TIMESTAMP, timestamp, null, null)
        );
        var retriever = mock(OffsetsInitializer.PartitionOffsetsRetriever.class);
        when(retriever.offsetsForTimes(Map.of(TEST_PARTITION, timestamp)))
            .thenReturn(Map.of(TEST_PARTITION, new OffsetAndTimestamp(42L, timestamp)));

        assertEquals(Map.of(TEST_PARTITION, 42L), initializer.getPartitionOffsets(List.of(TEST_PARTITION), retriever));
        verify(retriever).offsetsForTimes(Map.of(TEST_PARTITION, timestamp));
    }

    @ParameterizedTest
    @CsvSource({
        "EARLIEST, EARLIEST",
        "LATEST,   LATEST",
        "NONE,     NONE"
    })
    @DisplayName("Should map configured reset strategy and partition offsets for OFFSETS strategy")
    void shouldMapConfiguredResetStrategyForOffsets(
        KafkaOffsetResetStrategy flinkbootStrategy,
        OffsetResetStrategy expectedKafkaStrategy
    ) {
        var partition = new TopicPartitionOffsetProperties("test-topic", 0, 100L);
        var props = new KafkaOffsetProperties(
            KafkaOffsetInitializer.OFFSETS, null, List.of(partition), flinkbootStrategy
        );

        var initializer = OffsetInitializerMapper.map(props);
        var partitionOffsets = initializer.getPartitionOffsets(List.of(TEST_PARTITION), null);

        assertAll(
            () -> assertEquals(expectedKafkaStrategy, initializer.getAutoOffsetResetStrategy()),
            () -> assertEquals(Map.of(TEST_PARTITION, 100L), partitionOffsets)
        );
    }
}
