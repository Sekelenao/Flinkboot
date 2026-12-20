package com.flinkboot.kafka.internal;

import com.flinkboot.kafka.api.properties.sink.KafkaDeliveryGuarantee;
import org.apache.flink.connector.base.DeliveryGuarantee;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.lang.reflect.InvocationTargetException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("DeliveryGuaranteeMapper")
class DeliveryGuaranteeMapperTest {

    @Test
    @DisplayName("Private constructor should throw AssertionError")
    void testConstructorIsPrivate() throws Exception {
        var constructor = DeliveryGuaranteeMapper.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        var exception = assertThrows(InvocationTargetException.class, constructor::newInstance);
        assertInstanceOf(AssertionError.class, exception.getCause());
    }

    @Test
    @DisplayName("Should throw NullPointerException when guarantee is null")
    void shouldThrowWhenGuaranteeIsNull() {
        var exception = assertThrows(NullPointerException.class, () -> DeliveryGuaranteeMapper.map(null));
        assertEquals("guarantee must not be null", exception.getMessage());
    }

    @ParameterizedTest
    @CsvSource({
        "EXACTLY_ONCE,  EXACTLY_ONCE",
        "AT_LEAST_ONCE, AT_LEAST_ONCE",
        "NONE,          NONE"
    })
    @DisplayName("Should map KafkaDeliveryGuarantee to Flink DeliveryGuarantee")
    void shouldMapDeliveryGuarantee(
        KafkaDeliveryGuarantee flinkbootGuarantee,
        DeliveryGuarantee expectedFlinkGuarantee
    ) {
        assertEquals(expectedFlinkGuarantee, DeliveryGuaranteeMapper.map(flinkbootGuarantee));
    }
}
