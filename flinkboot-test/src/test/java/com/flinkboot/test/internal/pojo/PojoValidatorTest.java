package com.flinkboot.test.internal.pojo;

import com.flinkboot.core.api.typing.collection.ListTypeInfoFactory;
import com.flinkboot.core.api.typing.collection.MapTypeInfoFactory;
import com.flinkboot.core.api.typing.time.DurationTypeInfoFactory;
import com.flinkboot.core.api.typing.time.LocalDateTimeTypeInfoFactory;
import com.flinkboot.core.api.typing.time.LocalDateTypeInfoFactory;
import com.flinkboot.core.api.typing.time.LocalTimeTypeInfoFactory;
import org.apache.flink.api.common.ExecutionConfig;
import org.apache.flink.api.common.functions.InvalidTypesException;
import org.apache.flink.api.common.serialization.SerializerConfigImpl;
import org.apache.flink.api.common.typeinfo.BasicTypeInfo;
import org.apache.flink.api.common.typeinfo.TypeHint;
import org.apache.flink.api.common.typeinfo.TypeInfo;
import org.apache.flink.api.common.typeinfo.TypeInfoFactory;
import org.apache.flink.api.common.typeinfo.TypeInformation;
import org.apache.flink.api.common.typeutils.TypeSerializer;
import org.apache.flink.api.java.tuple.Tuple3;
import org.apache.flink.api.java.typeutils.EitherTypeInfo;
import org.apache.flink.api.java.typeutils.GenericTypeInfo;
import org.apache.flink.api.java.typeutils.ListTypeInfo;
import org.apache.flink.api.java.typeutils.MapTypeInfo;
import org.apache.flink.api.java.typeutils.MissingTypeInfo;
import org.apache.flink.api.java.typeutils.PojoTypeInfo;
import org.apache.flink.api.java.typeutils.TypeExtractor;
import org.apache.flink.core.memory.DataInputDeserializer;
import org.apache.flink.core.memory.DataOutputSerializer;
import org.apache.flink.types.Either;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.opentest4j.AssertionFailedError;

import java.io.IOException;
import java.lang.reflect.Type;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("PojoValidator")
class PojoValidatorTest {

    private PojoValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PojoValidator();
    }

    // ==========================================
    // 1. Valid POJO Variants
    // ==========================================

    public static class ValidAnnotatedPojo {
        public String name;
        public int value;

        @TypeInfo(LocalDateTimeTypeInfoFactory.class)
        public LocalDateTime localDateTime;

        @TypeInfo(LocalDateTypeInfoFactory.class)
        public LocalDate localDate;

        @TypeInfo(LocalTimeTypeInfoFactory.class)
        public LocalTime localTime;

        @TypeInfo(DurationTypeInfoFactory.class)
        public Duration duration;

        @TypeInfo(ListTypeInfoFactory.class)
        public List<String> list;

        @TypeInfo(MapTypeInfoFactory.class)
        public Map<String, Integer> map;
    }

    public static class ValidPojoWithGettersSetters {
        private String name;
        private int value;

        public String name() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int value() {
            return value;
        }

        public void setValue(int value) {
            this.value = value;
        }
    }

    public static class NestedItemPojo {
        public String itemId;
        public int quantity;
    }

    public static class ValidNestedPojo {
        public String orderId;
        public NestedItemPojo item;

        @TypeInfo(ListTypeInfoFactory.class)
        public List<NestedItemPojo> items;
    }

    public static class TripleContainer<A, B, C> {
        public A first;
        public B second;
        public C third;
    }

    public static class ValidGenericContainerPojo {
        public TripleContainer<String, Integer, Double> triple;
    }

    public static class ParentPojo {
        public String parentId;
    }

    public static class ChildPojo extends ParentPojo {
        public int childValue;

        @TypeInfo(DurationTypeInfoFactory.class)
        public Duration childDuration;
    }

    public static class ValidInheritancePojo {
        public ChildPojo child;
    }

    public static class BoundedContainer<T extends ParentPojo> {
        public T data;
    }

    public static class ValidBoundedContainerPojo {
        public BoundedContainer<ChildPojo> container;
    }

    public static class ValidTuplePojo {
        public Tuple3<String, Integer, Long> tuple;
    }

    public static class ValidObjectArrayPojo {
        public String[] stringArray;
        public NestedItemPojo[] itemArray;
    }

    public static class CustomEitherTypeInfoFactory<L, R> extends TypeInfoFactory<Either<L, R>> {
        @Override
        @SuppressWarnings("unchecked")
        public TypeInformation<Either<L, R>> createTypeInfo(Type t, Map<String, TypeInformation<?>> genericParameters) {
            var left = (TypeInformation<L>) genericParameters.get("L");
            var right = (TypeInformation<R>) genericParameters.get("R");
            return new EitherTypeInfo<>(left, right);
        }
    }

    public static class ValidEitherPojo {
        @TypeInfo(CustomEitherTypeInfoFactory.class)
        public Either<String, Integer> result;
    }

    public static class ValidSharedChildPojo {
        public NestedItemPojo primaryItem;
        public NestedItemPojo secondaryItem;
    }

    public static class CustomRootTypeInfoFactory extends TypeInfoFactory<ValidAnnotatedRootClass> {
        @Override
        public TypeInformation<ValidAnnotatedRootClass> createTypeInfo(Type t, Map<String, TypeInformation<?>> genericParameters) {
            return new PojoTypeInfo<>(ValidAnnotatedRootClass.class, List.of());
        }
    }

    @TypeInfo(CustomRootTypeInfoFactory.class)
    public static class ValidAnnotatedRootClass {
        private final String data;

        public ValidAnnotatedRootClass(String data) {
            this.data = data;
        }

        public String data() {
            return data;
        }
    }

    // ==========================================
    // 2. Invalid POJO Variants (Structural Rules)
    // ==========================================

    @SuppressWarnings("all")
    private static class PrivatePojo {
        public String name;
    }

    @SuppressWarnings("all")
    public static class NoDefaultConstructorPojo {
        public String name;

        public NoDefaultConstructorPojo(String name) {
            this.name = name;
        }
    }

    @SuppressWarnings("all")
    public static class PrivateFieldNoAccessorsPojo {
        private String name;
    }

    @SuppressWarnings("all")
    public static class PrivateFieldOnlyGetterPojo {
        private String name;

        public String getName() {
            return name;
        }
    }

    @SuppressWarnings("all")
    public static class PrivateFieldOnlySetterPojo {
        private String name;

        public void setName(String name) {
            this.name = name;
        }
    }

    @SuppressWarnings("all")
    public static class PrivateAccessorsPojo {
        private String name;

        private String getName() {
            return name;
        }

        private void setName(String name) {
            this.name = name;
        }
    }

    @SuppressWarnings("all")
    class NonStaticInnerPojo {
        public String name;
    }

    // ==========================================
    // 3. Invalid POJO Variants (Missing @TypeInfo or Unsupported Direct Types)
    // ==========================================

    public static class UnsupportedTypePojo {
        public OffsetDateTime time;
    }

    public static class UnannotatedLocalDateTimePojo {
        public LocalDateTime localDateTime;
    }

    public static class UnannotatedLocalDatePojo {
        public LocalDate localDate;
    }

    public static class UnannotatedLocalTimePojo {
        public LocalTime localTime;
    }

    public static class UnannotatedDurationPojo {
        public Duration duration;
    }

    public static class UnannotatedListPojo {
        public List<String> list;
    }

    public static class UnannotatedMapPojo {
        public Map<String, Integer> map;
    }

    public static class MultipleUnsupportedFieldsPojo {
        public OffsetDateTime time;
        public LocalDateTime localDateTime;
    }

    public static class NestedMultipleUnsupportedPojo {
        public String validField;
        public MultipleUnsupportedFieldsPojo nested;
        public LocalDate unannotatedDate;
    }

    // ==========================================
    // 4. Invalid POJO Variants (Nested & Parameterized Types Falling Back to Kryo)
    // ==========================================

    public static class ListWithUnsupportedElementPojo {
        @TypeInfo(ListTypeInfoFactory.class)
        public List<OffsetDateTime> dates;
    }

    public static class MapWithUnsupportedKeyPojo {
        @TypeInfo(MapTypeInfoFactory.class)
        public Map<OffsetDateTime, String> map;
    }

    public static class MapWithUnsupportedValuePojo {
        @TypeInfo(MapTypeInfoFactory.class)
        public Map<String, OffsetDateTime> map;
    }

    public static class ObjectArrayWithUnsupportedElementPojo {
        public OffsetDateTime[] array;
    }

    public static class TupleWithUnsupportedElementPojo {
        public Tuple3<String, OffsetDateTime, Integer> tuple;
    }

    public static class GenericContainerWithUnsupportedTypePojo {
        public TripleContainer<String, OffsetDateTime, Integer> container;
    }

    public static class ParentWithUnsupportedField {
        public OffsetDateTime unsupportedTime;
    }

    public static class ChildInheritingUnsupportedField extends ParentWithUnsupportedField {
        public String validField;
    }

    public static class WildcardListWithParentPojo {
        @TypeInfo(ListTypeInfoFactory.class)
        public List<? extends ParentPojo> items;
    }

    public static class WildcardListWithUnsupportedTypePojo {
        @TypeInfo(ListTypeInfoFactory.class)
        public List<? extends OffsetDateTime> dates;
    }

    public static class EitherWithUnsupportedLeftPojo {
        @TypeInfo(CustomEitherTypeInfoFactory.class)
        public Either<OffsetDateTime, Integer> result;
    }

    public static class EitherWithUnsupportedRightPojo {
        @TypeInfo(CustomEitherTypeInfoFactory.class)
        public Either<String, OffsetDateTime> result;
    }

    public static class RecursiveTreePojo {
        public String value;
        public RecursiveTreePojo parent;

        @TypeInfo(ListTypeInfoFactory.class)
        public List<RecursiveTreePojo> children;
    }

    // ==========================================
    // Providers
    // ==========================================

    static Stream<Class<?>> validPojoProvider() {
        return Stream.of(
            ValidAnnotatedPojo.class,
            ValidPojoWithGettersSetters.class,
            ValidNestedPojo.class,
            ValidGenericContainerPojo.class,
            ValidInheritancePojo.class,
            ValidBoundedContainerPojo.class,
            ValidTuplePojo.class,
            ValidObjectArrayPojo.class,
            ValidEitherPojo.class,
            ValidSharedChildPojo.class,
            ValidAnnotatedRootClass.class
        );
    }

    static Stream<Class<?>> invalidPojoProvider() {
        return Stream.of(
            PrivatePojo.class,
            NoDefaultConstructorPojo.class,
            PrivateFieldNoAccessorsPojo.class,
            PrivateFieldOnlyGetterPojo.class,
            PrivateFieldOnlySetterPojo.class,
            PrivateAccessorsPojo.class,
            NonStaticInnerPojo.class,
            UnsupportedTypePojo.class,
            UnannotatedLocalDateTimePojo.class,
            UnannotatedLocalDatePojo.class,
            UnannotatedLocalTimePojo.class,
            UnannotatedDurationPojo.class,
            UnannotatedListPojo.class,
            UnannotatedMapPojo.class,
            ListWithUnsupportedElementPojo.class,
            MapWithUnsupportedKeyPojo.class,
            MapWithUnsupportedValuePojo.class,
            ObjectArrayWithUnsupportedElementPojo.class,
            TupleWithUnsupportedElementPojo.class,
            GenericContainerWithUnsupportedTypePojo.class,
            ChildInheritingUnsupportedField.class,
            WildcardListWithParentPojo.class,
            WildcardListWithUnsupportedTypePojo.class,
            EitherWithUnsupportedLeftPojo.class,
            EitherWithUnsupportedRightPojo.class,
            RecursiveTreePojo.class
        );
    }

    // ==========================================
    // Tests
    // ==========================================

    @ParameterizedTest
    @MethodSource("validPojoProvider")
    @DisplayName("Should pass validation when type information describes a valid POJO")
    void shouldPassWhenValidPojoTypeInformation(Class<?> validPojoClass) {
        var typeInfo = TypeExtractor.createTypeInfo(validPojoClass);
        assertDoesNotThrow(() -> validator.validate(typeInfo));
    }

    @ParameterizedTest
    @MethodSource("invalidPojoProvider")
    @DisplayName("Should fail validation when type information describes an invalid POJO")
    void shouldFailWhenInvalidPojoTypeInformation(Class<?> invalidPojoClass) {
        var typeInfo = TypeExtractor.createTypeInfo(invalidPojoClass);
        assertThrows(AssertionFailedError.class, () -> validator.validate(typeInfo));
    }

    @Test
    @DisplayName("Should fail validation when generic type information is nested in a type hint")
    void shouldFailWhenTypeHintContainsUnsupportedType() {
        var typeInfo = TypeInformation.of(new TypeHint<Tuple3<String, OffsetDateTime, Integer>>() {});
        assertThrows(AssertionFailedError.class, () -> validator.validate(typeInfo));
    }

    @Test
    @DisplayName("Should throw NullPointerException when type information is null")
    void shouldThrowWhenTypeInformationIsNull() {
        var exception = assertThrows(
            NullPointerException.class, () -> validator.validate((TypeInformation<?>) null)
        );
        assertEquals("TypeInformation to assert must not be null", exception.getMessage());
    }

    @Test
    @DisplayName("Should fail validation when root type is MissingTypeInfo")
    void shouldFailWhenRootIsMissingTypeInfo() {
        var missing = new MissingTypeInfo("missingFunc", new InvalidTypesException("Type of field could not be determined."));
        var error = assertThrows(AssertionFailedError.class, () -> validator.validate(missing));
        assertTrue(error.getMessage().contains("has missing type information (Type of field could not be determined.)"));
    }

    @Test
    @DisplayName("Should fail validation when root type is MissingTypeInfo without underlying exception")
    void shouldFailWhenRootIsMissingTypeInfoWithoutException() {
        var missing = new MissingTypeInfo("missingFunc", null);
        var error = assertThrows(AssertionFailedError.class, () -> validator.validate(missing));
        assertTrue(error.getMessage().contains("has missing type information (unknown type erasure)"));
    }

    @Test
    @DisplayName("Should fail validation when nested field in list type is MissingTypeInfo")
    void shouldFailWhenNestedFieldIsMissingTypeInfo() {
        var nestedType = new ListTypeInfo<>(
            new MissingTypeInfo("erasedField", new InvalidTypesException("Erased generic parameter"))
        );
        var error = assertThrows(AssertionFailedError.class, () -> validator.validate(nestedType));
        assertTrue(error.getMessage().contains("has missing type information (Erased generic parameter)"));
    }

    @Test
    @DisplayName("Should report dot-path notation when nested POJO field has unsupported type")
    void shouldReportDotPathWhenNestedPojoFieldHasUnsupportedType() {
        var typeInfo = TypeExtractor.createTypeInfo(UnsupportedTypePojo.class);
        var error = assertThrows(AssertionFailedError.class, () -> validator.validate(typeInfo));
        assertTrue(error.getMessage().contains("Field or type '$.time' is recognized as GenericTypeInfo"));
    }

    @Test
    @DisplayName("Should aggregate multiple violations when POJO contains multiple unsupported fields")
    void shouldAggregateMultipleViolationsWhenPojoHasMultipleUnsupportedFields() {
        var typeInfo = TypeExtractor.createTypeInfo(MultipleUnsupportedFieldsPojo.class);
        var error = assertThrows(AssertionFailedError.class, () -> validator.validate(typeInfo));
        var expectedMessage = "Found 2 POJO validation violation(s):\n"
            + "- Field or type '$.localDateTime' is recognized as GenericTypeInfo (java.time.LocalDateTime), which falls back to Kryo serialization.\n"
            + "- Field or type '$.time' is recognized as GenericTypeInfo (java.time.OffsetDateTime), which falls back to Kryo serialization.";
        assertEquals(expectedMessage, error.getMessage());
    }

    @Test
    @DisplayName("Should aggregate multiple violations across nested levels in BFS order")
    void shouldAggregateMultipleViolationsAcrossNestedLevels() {
        var typeInfo = TypeExtractor.createTypeInfo(NestedMultipleUnsupportedPojo.class);
        var error = assertThrows(AssertionFailedError.class, () -> validator.validate(typeInfo));
        var expectedMessage = "Found 3 POJO validation violation(s):\n"
            + "- Field or type '$.unannotatedDate' is recognized as GenericTypeInfo (java.time.LocalDate), which falls back to Kryo serialization.\n"
            + "- Field or type '$.nested.localDateTime' is recognized as GenericTypeInfo (java.time.LocalDateTime), which falls back to Kryo serialization.\n"
            + "- Field or type '$.nested.time' is recognized as GenericTypeInfo (java.time.OffsetDateTime), which falls back to Kryo serialization.";
        assertEquals(expectedMessage, error.getMessage());
    }

    @Test
    @DisplayName("Should aggregate heterogeneous violations combining MissingTypeInfo and GenericTypeInfo in map type")
    void shouldAggregateHeterogeneousViolationsInMapType() {
        var mapType = new MapTypeInfo<>(
            new GenericTypeInfo<>(OffsetDateTime.class),
            new MissingTypeInfo("erasedValue", new InvalidTypesException("Cannot determine field type."))
        );
        var error = assertThrows(AssertionFailedError.class, () -> validator.validate(mapType));
        var expectedMessage = "Found 2 POJO validation violation(s):\n"
            + "- Field or type '$<key>' is recognized as GenericTypeInfo (java.time.OffsetDateTime), which falls back to Kryo serialization.\n"
            + "- Field or type '$<value>' has missing type information (Cannot determine field type.) and cannot be serialized by Flink.";
        assertEquals(expectedMessage, error.getMessage());
    }

    @Test
    @DisplayName("Should pass validation when type information is not a composite or structural type")
    void shouldPassWhenUnhandledLeafType() {
        assertDoesNotThrow(() -> validator.validate(BasicTypeInfo.VOID_TYPE_INFO));
    }

    @Test
    @DisplayName("Should pass validation when custom container TypeInformation has valid nested generic parameters")
    void shouldPassWhenCustomContainerHasValidGenericParameters() {
        var customType = new CustomContainerTypeInfo(Map.of("item", TypeInformation.of(NestedItemPojo.class)));
        assertDoesNotThrow(() -> validator.validate(customType));
    }

    @Test
    @DisplayName("Should fail validation when custom container TypeInformation has nested GenericTypeInfo or MissingTypeInfo")
    void shouldFailWhenCustomContainerHasInvalidGenericParameters() {
        var params = new LinkedHashMap<String, TypeInformation<?>>();
        params.put("payload", new GenericTypeInfo<>(OffsetDateTime.class));
        params.put("erased", new MissingTypeInfo("erasedParam", new InvalidTypesException("Erased generic parameter")));
        var customType = new CustomContainerTypeInfo(params);

        var error = assertThrows(AssertionFailedError.class, () -> validator.validate(customType));
        var expectedMessage = "Found 2 POJO validation violation(s):\n"
            + "- Field or type '$<payload>' is recognized as GenericTypeInfo (java.time.OffsetDateTime), which falls back to Kryo serialization.\n"
            + "- Field or type '$<erased>' has missing type information (Erased generic parameter) and cannot be serialized by Flink.";
        assertEquals(expectedMessage, error.getMessage());
    }

    @Test
    @DisplayName("Should terminate without infinite loop when custom container TypeInformation is self-referential")
    void shouldTerminateWhenCustomContainerIsSelfReferential() {
        var params = new LinkedHashMap<String, TypeInformation<?>>();
        var customType = new CustomContainerTypeInfo(params);
        params.put("self", customType);
        params.put("leaf", BasicTypeInfo.STRING_TYPE_INFO);

        assertDoesNotThrow(() -> validator.validate(customType));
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
        public TypeSerializer<Object> createSerializer(ExecutionConfig config) {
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
    @DisplayName("POJO Serialization and Deserialization")
    class Serialization {

        @Test
        @DisplayName("Should correctly serialize and deserialize a POJO with all @TypeInfo annotations")
        void shouldSerializeAndDeserializeFullAnnotatedPojo() throws IOException {
            var typeInfo = (PojoTypeInfo<ValidAnnotatedPojo>) TypeExtractor.createTypeInfo(ValidAnnotatedPojo.class);
            var serializer = typeInfo.createSerializer(new SerializerConfigImpl());

            var pojo = new ValidAnnotatedPojo();
            pojo.name = "John Doe";
            pojo.value = 42;
            pojo.localDateTime = LocalDateTime.parse("2026-08-13T14:30:00");
            pojo.localDate = LocalDate.parse("2026-08-13");
            pojo.localTime = LocalTime.parse("14:30:00");
            pojo.duration = Duration.ofMinutes(15);
            pojo.list = List.of("alpha", "beta", "gamma");
            pojo.map = Map.of("k1", 100, "k2", 200);

            var out = new DataOutputSerializer(256);
            serializer.serialize(pojo, out);

            var in = new DataInputDeserializer(out.getCopyOfBuffer());
            var deserialized = serializer.deserialize(in);

            assertAll(
                () -> assertEquals(pojo.name, deserialized.name),
                () -> assertEquals(pojo.value, deserialized.value),
                () -> assertEquals(pojo.localDateTime, deserialized.localDateTime),
                () -> assertEquals(pojo.localDate, deserialized.localDate),
                () -> assertEquals(pojo.localTime, deserialized.localTime),
                () -> assertEquals(pojo.duration, deserialized.duration),
                () -> assertEquals(pojo.list, deserialized.list),
                () -> assertEquals(pojo.map, deserialized.map)
            );
        }

    }

}
