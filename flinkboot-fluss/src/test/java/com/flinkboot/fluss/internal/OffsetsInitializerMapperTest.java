package com.flinkboot.fluss.internal;

import com.flinkboot.fluss.api.properties.source.FlussSourceProperties;
import com.flinkboot.fluss.api.properties.source.FlussStartupMode;
import org.apache.fluss.client.initializer.LatestOffsetsInitializer;
import org.apache.fluss.client.initializer.OffsetsInitializer;
import org.apache.fluss.client.initializer.SnapshotOffsetsInitializer;
import org.apache.fluss.client.initializer.TimestampOffsetsInitializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("OffsetsInitializerMapper")
class OffsetsInitializerMapperTest {

    @Test
    @DisplayName("Private constructor should throw AssertionError")
    void testConstructorIsPrivate() throws Exception {
        var constructor = OffsetsInitializerMapper.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        var exception = assertThrows(InvocationTargetException.class, constructor::newInstance);
        assertInstanceOf(AssertionError.class, exception.getCause());
    }

    @Test
    @DisplayName("Should throw NullPointerException when config is null")
    void shouldThrowWhenConfigIsNull() {
        var exception = assertThrows(NullPointerException.class, () -> OffsetsInitializerMapper.map(null));
        assertEquals("config must not be null", exception.getMessage());
    }

    @Test
    @DisplayName("Should throw NullPointerException when startupMode is null")
    void shouldThrowWhenStartupModeIsNull() {
        var config = new FlussSourceProperties(
            "my-source",
            List.of("localhost:9123"),
            "my_db",
            "my_table",
            null,
            null,
            Map.of()
        );
        var exception = assertThrows(NullPointerException.class, () -> OffsetsInitializerMapper.map(config));
        assertEquals("startupMode must not be null", exception.getMessage());
    }

    @Test
    @DisplayName("Should map static startup modes to their corresponding Fluss OffsetsInitializer")
    void shouldMapStaticStartupModes() {
        var earliest = OffsetsInitializerMapper.map(configFor(FlussStartupMode.EARLIEST, null));
        var latest = OffsetsInitializerMapper.map(configFor(FlussStartupMode.LATEST, null));
        var full = OffsetsInitializerMapper.map(configFor(FlussStartupMode.FULL, null));
        var retriever = mock(OffsetsInitializer.BucketOffsetsRetriever.class);
        when(retriever.latestOffsets(null, List.of(0))).thenReturn(Map.of(0, 99L));
        when(retriever.earliestOffsets(null, List.of(0))).thenReturn(Map.of(0, 1L));

        assertAll(
            () -> assertEquals(Map.of(0, -2L), earliest.getBucketOffsets(null, List.of(0), retriever)),
            () -> assertInstanceOf(LatestOffsetsInitializer.class, latest),
            () -> assertEquals(Map.of(0, 99L), latest.getBucketOffsets(null, List.of(0), retriever)),
            () -> assertInstanceOf(SnapshotOffsetsInitializer.class, full),
            () -> assertEquals(Map.of(0, 1L), full.getBucketOffsets(null, List.of(0), retriever))
        );
    }

    @Test
    @DisplayName("Should map TIMESTAMP startup mode when startupTimestamp is present")
    void shouldMapTimestampStartupMode() {
        var config = configFor(FlussStartupMode.TIMESTAMP, 1700000000000L);
        var initializer = assertInstanceOf(TimestampOffsetsInitializer.class, OffsetsInitializerMapper.map(config));
        var retriever = mock(OffsetsInitializer.BucketOffsetsRetriever.class);
        when(retriever.offsetsFromTimestamp(null, List.of(), 1700000000000L)).thenReturn(Map.of(0, 42L));

        assertEquals(Map.of(0, 42L), initializer.getBucketOffsets(null, List.of(), retriever));
        verify(retriever).offsetsFromTimestamp(null, List.of(), 1700000000000L);
    }

    @Test
    @DisplayName("Should throw NoSuchElementException when TIMESTAMP mode has no startupTimestamp")
    void shouldThrowWhenTimestampModeHasNoTimestamp() {
        var config = configFor(FlussStartupMode.TIMESTAMP, null);
        assertThrows(NoSuchElementException.class, () -> OffsetsInitializerMapper.map(config));
    }

    private static FlussSourceProperties configFor(FlussStartupMode mode, Long timestamp) {
        return new FlussSourceProperties(
            "my-source",
            List.of("localhost:9123"),
            "my_db",
            "my_table",
            mode,
            timestamp,
            Map.of()
        );
    }
}
