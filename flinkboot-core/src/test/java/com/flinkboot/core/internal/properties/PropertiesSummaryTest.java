package com.flinkboot.core.internal.properties;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("PropertiesSummary")
class PropertiesSummaryTest {

    @Test
    @DisplayName("Should prevent instantiation via private constructor")
    void shouldPreventInstantiation() throws NoSuchMethodException {
        var constructor = PropertiesSummary.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        var thrown = assertThrows(InvocationTargetException.class, constructor::newInstance);
        assertInstanceOf(AssertionError.class, thrown.getCause());
    }

    @Nested
    @DisplayName("summarize")
    class Summarize {

        @Test
        @DisplayName("Should return \"null\" when properties map is null")
        void shouldReturnNullLiteralWhenMapIsNull() {
            assertEquals("null", PropertiesSummary.summarize(null));
        }

        @Test
        @DisplayName("Should return \"<0 entries>\" when properties map is empty")
        void shouldReturnZeroEntriesWhenMapIsEmpty() {
            assertEquals("<0 entries>", PropertiesSummary.summarize(Collections.emptyMap()));
        }

        @Test
        @DisplayName("Should return entry count without exposing keys or values")
        void shouldReturnEntryCountForNonEmptyMap() {
            var properties = Map.of(
                "sasl.jaas.config", "secret-token",
                "ssl.keystore.password", "super-secret"
            );

            assertEquals("<2 entries>", PropertiesSummary.summarize(properties));
        }
    }
}
