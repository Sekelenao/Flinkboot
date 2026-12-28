package com.flinkboot.test.api.assertion.type;

import org.apache.flink.api.common.serialization.SerializerConfig;
import org.apache.flink.api.common.typeinfo.TypeHint;
import org.apache.flink.api.common.typeinfo.TypeInformation;
import org.apache.flink.api.common.typeutils.TypeSerializer;
import org.apache.flink.api.java.tuple.Tuple2;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("TypeInformationAssert")
class TypeInformationAssertTest {

    public static class ValidPojo {
        public String name;
        public int count;
    }

    public static class InvalidPojo {
        private String name;
    }

    @Nested
    @DisplayName("Constructor")
    class ConstructorTests {

        @Test
        @DisplayName("Should throw NullPointerException when type information is null")
        void shouldThrowExceptionWhenTypeInformationIsNull() {
            var exception = assertThrows(
                NullPointerException.class, () -> new TypeInformationAssert<>((TypeInformation<?>) null)
            );
            assertEquals("TypeInformation to assert must not be null", exception.getMessage());
        }

        @Test
        @DisplayName("Should throw NullPointerException when type hint is null")
        void shouldThrowExceptionWhenTypeHintIsNull() {
            var exception = assertThrows(
                NullPointerException.class, () -> new TypeInformationAssert<>((TypeHint<?>) null)
            );
            assertEquals("TypeHint to assert must not be null", exception.getMessage());
        }

        @Test
        @DisplayName("Should throw NullPointerException when type hint resolves to null")
        void shouldThrowExceptionWhenTypeHintResolvesToNull() {
            TypeHint<ValidPojo> nullTypeInfoHint = new TypeHint<>() {
                @Override
                public TypeInformation<ValidPojo> getTypeInfo() {
                    return null;
                }
            };
            var exception = assertThrows(
                NullPointerException.class, () -> new TypeInformationAssert<>(nullTypeInfoHint)
            );
            assertEquals("TypeHint must resolve to a non-null TypeInformation", exception.getMessage());
        }
    }

    @Nested
    @DisplayName("isPojo")
    class IsPojoTests {

        @Test
        @DisplayName("Should pass for valid POJO described by type information and return this for chaining")
        void shouldPassForValidPojoTypeInformationAndReturnThis() {
            var typeInfoAssert = new TypeInformationAssert<>(TypeInformation.of(ValidPojo.class));
            var result = typeInfoAssert.isPojo();
            assertSame(typeInfoAssert, result);
        }

        @Test
        @DisplayName("Should fail with AssertionFailedError for invalid POJO described by type information")
        void shouldFailForInvalidPojoTypeInformation() {
            var typeInfoAssert = new TypeInformationAssert<>(TypeInformation.of(InvalidPojo.class));
            var error = assertThrows(AssertionFailedError.class, typeInfoAssert::isPojo);
            var expectedViolation = "Field or type '$' is recognized as GenericTypeInfo (" + InvalidPojo.class.getName() + "), which falls back to Kryo serialization.";
            assertEquals("Found 1 POJO validation violation(s):\n- " + expectedViolation, error.getMessage());
        }

        @Test
        @DisplayName("Should pass for valid POJO described by a type hint")
        void shouldPassForValidPojoTypeHint() {
            var typeInfoAssert = new TypeInformationAssert<>(new TypeHint<ValidPojo>() {});
            assertSame(typeInfoAssert, typeInfoAssert.isPojo());
        }

        @Test
        @DisplayName("Should fail for invalid POJO described by a type hint")
        void shouldFailForInvalidPojoTypeHint() {
            var typeInfoAssert = new TypeInformationAssert<>(new TypeHint<InvalidPojo>() {});
            var error = assertThrows(AssertionFailedError.class, typeInfoAssert::isPojo);
            var expectedViolation = "Field or type '$' is recognized as GenericTypeInfo (" + InvalidPojo.class.getName() + "), which falls back to Kryo serialization.";
            assertEquals("Found 1 POJO validation violation(s):\n- " + expectedViolation, error.getMessage());
        }

        @Test
        @DisplayName("Should keep generic parameters a Class literal would erase")
        void shouldValidateNestedGenericTypeHint() {
            assertDoesNotThrow(
                () -> new TypeInformationAssert<>(new TypeHint<Tuple2<String, ValidPojo>>() {}).isPojo()
            );
            var error = assertThrows(
                AssertionFailedError.class,
                () -> new TypeInformationAssert<>(new TypeHint<Tuple2<String, InvalidPojo>>() {}).isPojo()
            );
            var expectedViolation = "Field or type '$[1]' is recognized as GenericTypeInfo (" + InvalidPojo.class.getName() + "), which falls back to Kryo serialization.";
            assertEquals("Found 1 POJO validation violation(s):\n- " + expectedViolation, error.getMessage());
        }

        @Test
        @DisplayName("Should validate nested generic parameters of custom container TypeInformation")
        void shouldValidateCustomContainerTypeInformation() {
            var validContainer = new CustomContainerTypeInfo(Map.of("value", TypeInformation.of(ValidPojo.class)));
            assertDoesNotThrow(() -> new TypeInformationAssert<>(validContainer).isPojo());

            var invalidContainer = new CustomContainerTypeInfo(Map.of("value", TypeInformation.of(InvalidPojo.class)));
            var error = assertThrows(
                AssertionFailedError.class,
                () -> new TypeInformationAssert<>(invalidContainer).isPojo()
            );
            var expectedViolation = "Field or type '$<value>' is recognized as GenericTypeInfo (" + InvalidPojo.class.getName() + "), which falls back to Kryo serialization.";
            assertEquals("Found 1 POJO validation violation(s):\n- " + expectedViolation, error.getMessage());
        }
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
}
