package com.flinkboot.test.internal.pojo.handler;

import com.flinkboot.test.internal.pojo.PojoValidationTask;
import org.apache.flink.api.common.serialization.SerializerConfig;
import org.apache.flink.api.common.typeinfo.BasicTypeInfo;
import org.apache.flink.api.common.typeinfo.TypeInformation;
import org.apache.flink.api.common.typeutils.TypeSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("GenericParametersTypeHandler")
class GenericParametersTypeHandlerTest {

    private GenericParametersTypeHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GenericParametersTypeHandler();
    }

    private static final class CustomContainerTypeInfo extends TypeInformation<Object> {

        private final Map<String, TypeInformation<?>> genericParameters;

        private CustomContainerTypeInfo(Map<String, TypeInformation<?>> genericParameters) {
            this.genericParameters = genericParameters;
        }

        @Override
        public boolean isBasicType() {
            return false;
        }

        @Override
        public boolean isTupleType() {
            return false;
        }

        @Override
        public int getArity() {
            return 1;
        }

        @Override
        public int getTotalFields() {
            return 1;
        }

        @Override
        public Class<Object> getTypeClass() {
            return Object.class;
        }

        @Override
        public Map<String, TypeInformation<?>> getGenericParameters() {
            return genericParameters;
        }

        @Override
        public boolean isKeyType() {
            return false;
        }

        @Override
        public TypeSerializer<Object> createSerializer(SerializerConfig config) {
            throw new UnsupportedOperationException("Not needed for test");
        }

        @Override
        public String toString() {
            return "CustomContainerTypeInfo";
        }

        @Override
        public boolean equals(Object obj) {
            return this == obj;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(this);
        }

        @Override
        public boolean canEqual(Object obj) {
            return obj instanceof CustomContainerTypeInfo;
        }

    }

    @Nested
    @DisplayName("supports")
    class Supports {

        @Test
        @DisplayName("Should return true when type info has non-empty generic parameters")
        void shouldReturnTrueWhenGenericParametersPresent() {
            var typeInfo = new CustomContainerTypeInfo(Map.of("value", BasicTypeInfo.STRING_TYPE_INFO));
            assertTrue(handler.supports(typeInfo));
        }

        @Test
        @DisplayName("Should return false when generic parameters map is empty")
        void shouldReturnFalseWhenGenericParametersEmpty() {
            var typeInfo = new CustomContainerTypeInfo(Map.of());
            assertFalse(handler.supports(typeInfo));
        }

        @Test
        @DisplayName("Should return false when generic parameters map is null")
        void shouldReturnFalseWhenGenericParametersNull() {
            var typeInfo = new CustomContainerTypeInfo(null);
            assertFalse(handler.supports(typeInfo));
        }

        @Test
        @DisplayName("Should throw NullPointerException when type info is null")
        void shouldThrowWhenTypeInfoIsNull() {
            var ex = assertThrows(NullPointerException.class, () -> handler.supports(null));
            assertEquals("typeInfo must not be null", ex.getMessage());
        }

    }

    @Nested
    @DisplayName("isStructural")
    class IsStructural {

        @Test
        @DisplayName("Should return true for structural type handler")
        void shouldReturnTrue() {
            assertTrue(handler.isStructural());
        }

    }

    @Nested
    @DisplayName("handle")
    class Handle {

        @Test
        @DisplayName("Should enqueue each generic parameter with angle-bracketed key suffix")
        void shouldEnqueueGenericParameterTasks() {
            var params = new LinkedHashMap<String, TypeInformation<?>>();
            params.put("first", BasicTypeInfo.STRING_TYPE_INFO);
            params.put("second", BasicTypeInfo.INT_TYPE_INFO);
            var typeInfo = new CustomContainerTypeInfo(params);
            var task = new PojoValidationTask<>("$.container", typeInfo);
            var enqueued = new ArrayList<PojoValidationTask<?>>();
            var errors = new ArrayList<String>();

            handler.handle(task, enqueued::add, errors::add);

            assertAll(
                () -> assertTrue(errors.isEmpty()),
                () -> assertEquals(2, enqueued.size()),
                () -> assertEquals("$.container<first>", enqueued.get(0).path()),
                () -> assertEquals(BasicTypeInfo.STRING_TYPE_INFO, enqueued.get(0).typeInfo()),
                () -> assertEquals("$.container<second>", enqueued.get(1).path()),
                () -> assertEquals(BasicTypeInfo.INT_TYPE_INFO, enqueued.get(1).typeInfo())
            );
        }

        @Test
        @DisplayName("Should do nothing when generic parameters map is null")
        void shouldDoNothingWhenGenericParametersNull() {
            var task = new PojoValidationTask<>("$.container", new CustomContainerTypeInfo(null));
            var enqueued = new ArrayList<PojoValidationTask<?>>();
            var errors = new ArrayList<String>();

            handler.handle(task, enqueued::add, errors::add);

            assertAll(
                () -> assertTrue(errors.isEmpty()),
                () -> assertTrue(enqueued.isEmpty())
            );
        }

        @Test
        @DisplayName("Should throw NullPointerException when task is null")
        void shouldThrowWhenTaskIsNull() {
            var ex = assertThrows(NullPointerException.class, () -> handler.handle(null, ignored -> {}, ignored -> {}));
            assertEquals("task must not be null", ex.getMessage());
        }

        @Test
        @DisplayName("Should throw NullPointerException when enqueuer is null")
        void shouldThrowWhenEnqueuerIsNull() {
            var task = new PojoValidationTask<>("$.container", new CustomContainerTypeInfo(Map.of()));
            var ex = assertThrows(NullPointerException.class, () -> handler.handle(task, null, ignored -> {}));
            assertEquals("enqueuer must not be null", ex.getMessage());
        }

        @Test
        @DisplayName("Should throw NullPointerException when errors is null")
        void shouldThrowWhenErrorsIsNull() {
            var task = new PojoValidationTask<>("$.container", new CustomContainerTypeInfo(Map.of()));
            var ex = assertThrows(NullPointerException.class, () -> handler.handle(task, ignored -> {}, null));
            assertEquals("errors must not be null", ex.getMessage());
        }

    }

}
