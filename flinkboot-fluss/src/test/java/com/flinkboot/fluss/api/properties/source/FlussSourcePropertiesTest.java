package com.flinkboot.fluss.api.properties.source;

import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import com.flinkboot.core.internal.validation.Validators;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("FlussSourceProperties")
class FlussSourcePropertiesTest {

    private static final YAMLMapper mapper = YAMLMapper.builder()
        .configure(MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES, true)
        .configure(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS, true)
        .findAndAddModules()
        .build();

    private static final Validator validator;
    static {
        try (var factory = Validators.factory()) {
            validator = factory.getValidator();
        }
    }

    @Nested
    @DisplayName("Deserialization")
    class Deserialization {

        @Test
        @DisplayName("Should successfully deserialize from valid YAML with all fields")
        void shouldDeserializeValidYaml() throws Exception {
            var yaml = "name: my-source\n" +
                "bootstrap-servers:\n" +
                "  - localhost:9123\n" +
                "database: my_db\n" +
                "table: my_table\n" +
                "startup-mode: TIMESTAMP\n" +
                "startup-timestamp: 1700000000000\n" +
                "properties:\n" +
                "  client.scanner.fetch.max-bytes: 1048576\n";

            var config = mapper.readValue(yaml, FlussSourceProperties.class);

            assertAll(
                () -> assertNotNull(config),
                () -> assertEquals("my-source", config.name()),
                () -> assertEquals(List.of("localhost:9123"), config.bootstrapServers()),
                () -> assertEquals("my_db", config.database()),
                () -> assertEquals("my_table", config.table()),
                () -> assertEquals(FlussStartupMode.TIMESTAMP, config.startupMode()),
                () -> assertEquals(1700000000000L, config.startupTimestamp().orElseThrow()),
                () -> assertEquals(Map.of("client.scanner.fetch.max-bytes", "1048576"), config.properties())
            );
        }

        @Test
        @DisplayName("Should deserialize successfully from YAML without optional properties")
        void shouldDeserializeWithoutOptionalProperties() throws Exception {
            var yaml = "name: my-source\n" +
                "bootstrap-servers:\n" +
                "  - localhost:9123\n" +
                "database: my_db\n" +
                "table: my_table\n" +
                "startup-mode: EARLIEST\n";

            var config = mapper.readValue(yaml, FlussSourceProperties.class);

            assertAll(
                () -> assertNotNull(config),
                () -> assertEquals("my-source", config.name()),
                () -> assertEquals(List.of("localhost:9123"), config.bootstrapServers()),
                () -> assertEquals("my_db", config.database()),
                () -> assertEquals("my_table", config.table()),
                () -> assertEquals(FlussStartupMode.EARLIEST, config.startupMode()),
                () -> assertTrue(config.startupTimestamp().isEmpty()),
                () -> assertTrue(config.properties().isEmpty())
            );
        }

        @Test
        @DisplayName("Should deserialize case-insensitive enums")
        void shouldDeserializeCaseInsensitiveEnums() throws Exception {
            var yaml = "name: my-source\n" +
                "bootstrap-servers:\n" +
                "  - localhost:9123\n" +
                "database: my_db\n" +
                "table: my_table\n" +
                "startup-mode: latest\n";

            var config = mapper.readValue(yaml, FlussSourceProperties.class);
            assertEquals(FlussStartupMode.LATEST, config.startupMode());
        }
    }

    @Nested
    @DisplayName("Validation")
    class ValidationTests {

        @Test
        @DisplayName("Should pass validation when all fields are valid")
        void shouldPassValidation() {
            var props = new FlussSourceProperties(
                "my-source",
                List.of("localhost:9123"),
                "my_db",
                "my_table",
                FlussStartupMode.EARLIEST,
                null,
                Map.of()
            );

            var violations = validator.validate(props);
            assertTrue(violations.isEmpty());
        }

        @Test
        @DisplayName("Should fail validation when name is blank")
        void shouldFailWhenNameIsBlank() {
            var props = new FlussSourceProperties(
                "",
                List.of("localhost:9123"),
                "my_db",
                "my_table",
                FlussStartupMode.EARLIEST,
                null,
                Map.of()
            );

            var violations = validator.validate(props);
            assertFalse(violations.isEmpty());
        }

        @Test
        @DisplayName("Should fail validation when database is blank")
        void shouldFailWhenDatabaseIsBlank() {
            var props = new FlussSourceProperties(
                "my-source",
                List.of("localhost:9123"),
                "",
                "my_table",
                FlussStartupMode.EARLIEST,
                null,
                Map.of()
            );

            var violations = validator.validate(props);
            assertFalse(violations.isEmpty());
        }

        @Test
        @DisplayName("Should fail validation when table is blank")
        void shouldFailWhenTableIsBlank() {
            var props = new FlussSourceProperties(
                "my-source",
                List.of("localhost:9123"),
                "my_db",
                "",
                FlussStartupMode.EARLIEST,
                null,
                Map.of()
            );

            var violations = validator.validate(props);
            assertFalse(violations.isEmpty());
        }

        @Test
        @DisplayName("Should fail validation when TIMESTAMP mode is used without timestamp")
        void shouldFailValidationWhenTimestampModeWithoutTimestamp() {
            var props = new FlussSourceProperties(
                "my-source",
                List.of("localhost:9123"),
                "my_db",
                "my_table",
                FlussStartupMode.TIMESTAMP,
                null,
                Map.of()
            );

            var violations = validator.validate(props);
            assertAll(
                () -> assertEquals(1, violations.size()),
                () -> assertTrue(violations.stream().anyMatch(v ->
                    v.getPropertyPath().toString().equals("startup-timestamp")
                        && v.getMessage().equals("startup-timestamp is required when startup-mode is TIMESTAMP")
                ))
            );
        }

        @Test
        @DisplayName("Should fail validation when timestamp is specified with non-TIMESTAMP mode")
        void shouldFailValidationWhenTimestampSpecifiedWithNonTimestampMode() {
            var props = new FlussSourceProperties(
                "my-source",
                List.of("localhost:9123"),
                "my_db",
                "my_table",
                FlussStartupMode.EARLIEST,
                1700000000000L,
                Map.of()
            );

            var violations = validator.validate(props);
            assertAll(
                () -> assertEquals(1, violations.size()),
                () -> assertTrue(violations.stream().anyMatch(v ->
                    v.getPropertyPath().toString().equals("startup-timestamp")
                        && v.getMessage().equals("startup-timestamp must not be specified when startup-mode is EARLIEST")
                ))
            );
        }

        @Test
        @DisplayName("Should fail validation when required fields are null")
        void shouldFailWhenRequiredFieldsAreNull() {
            assertAll(
                () -> assertFalse(validator.validate(new FlussSourceProperties(null, List.of("s"), "d", "t", FlussStartupMode.EARLIEST, null, null)).isEmpty()),
                () -> assertFalse(validator.validate(new FlussSourceProperties("n", null, "d", "t", FlussStartupMode.EARLIEST, null, null)).isEmpty()),
                () -> assertFalse(validator.validate(new FlussSourceProperties("n", List.of("s"), null, "t", FlussStartupMode.EARLIEST, null, null)).isEmpty()),
                () -> assertFalse(validator.validate(new FlussSourceProperties("n", List.of("s"), "d", null, FlussStartupMode.EARLIEST, null, null)).isEmpty()),
                () -> assertFalse(validator.validate(new FlussSourceProperties("n", List.of("s"), "d", "t", null, null, null)).isEmpty())
            );
        }

        @Test
        @DisplayName("Should fail validation when bootstrap-servers contains a blank element")
        void shouldFailWhenBootstrapServersContainsBlankElement() {
            var props = new FlussSourceProperties(
                "my-source",
                List.of("   "),
                "my_db",
                "my_table",
                FlussStartupMode.EARLIEST,
                null,
                Map.of()
            );

            var violations = validator.validate(props);

            assertAll(
                () -> assertFalse(violations.isEmpty()),
                () -> assertTrue(
                    violations.stream()
                        .anyMatch(v -> v.getPropertyPath().toString().startsWith("bootstrap-servers"))
                )
            );
        }

        @Test
        @DisplayName("Should fail validation when bootstrap-servers contains a null element")
        void shouldFailWhenBootstrapServersContainsNullElement() {
            var props = new FlussSourceProperties(
                "my-source",
                Collections.singletonList(null),
                "my_db",
                "my_table",
                FlussStartupMode.EARLIEST,
                null,
                Map.of()
            );

            var violations = validator.validate(props);

            assertAll(
                () -> assertFalse(violations.isEmpty()),
                () -> assertTrue(
                    violations.stream()
                        .anyMatch(v -> v.getPropertyPath().toString().startsWith("bootstrap-servers"))
                )
            );
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   ", "\t\n"})
        @DisplayName("Should fail validation when properties contains a blank key")
        void shouldFailWhenPropertiesContainsBlankKey(String blankKey) {
            var props = new FlussSourceProperties(
                "my-source",
                List.of("localhost:9123"),
                "my_db",
                "my_table",
                FlussStartupMode.EARLIEST,
                null,
                Map.of(blankKey, "value")
            );

            var violations = validator.validate(props);
            assertAll(
                () -> assertEquals(1, violations.size()),
                () -> assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().startsWith("properties")))
            );
        }

        @Test
        @DisplayName("Should allow empty string value in properties when key is valid")
        void shouldAllowEmptyValueInProperties() {
            var props = new FlussSourceProperties(
                "my-source",
                List.of("localhost:9123"),
                "my_db",
                "my_table",
                FlussStartupMode.EARLIEST,
                null,
                Map.of("key", "")
            );

            assertTrue(validator.validate(props).isEmpty());
        }
    }

    @Nested
    @DisplayName("Constructor")
    class ConstructorTests {

        @Test
        @DisplayName("Should instantiate successfully without throwing exceptions even with null parameters")
        void shouldInstantiateSuccessfully() {
            var props = new FlussSourceProperties(null, null, null, null, null, null, null);
            assertNotNull(props);
        }
    }

    @Nested
    @DisplayName("Bootstrap servers")
    class BootstrapServersTests {

        @Test
        @DisplayName("Should return empty unmodifiable list when constructed with empty bootstrap-servers")
        void shouldReturnEmptyUnmodifiableListForEmptyBootstrapServers() {
            var props = new FlussSourceProperties(
                    "src",
                    Collections.emptyList(),
                    "db",
                    "tbl",
                    FlussStartupMode.EARLIEST,
                    null,
                    Map.of()
            );

            var servers = props.bootstrapServers();
            assertNotNull(servers, "bootstrapServers() should never return null");
            assertTrue(servers.isEmpty(), "Expected empty list when constructed with empty list");
            assertThrows(UnsupportedOperationException.class, () -> servers.add("x"), "Returned list must be unmodifiable");
        }

        @Test
        @DisplayName("Should return empty list when bootstrapServers is null (defensive getter)")
        void shouldHandleNullBootstrapServersInConstructor() {
            var props = new FlussSourceProperties(
                    "src",
                    null,
                    "db",
                    "tbl",
                    FlussStartupMode.EARLIEST,
                    null,
                    Map.of()
            );

            var servers = props.bootstrapServers();
            assertNotNull(servers, "bootstrapServers() should never return null even if supplied null in ctor");
            assertTrue(servers.isEmpty(), "Expected empty list when bootstrapServers is null");
        }

        @Test
        @DisplayName("Should return unmodifiable bootstrap-servers list")
        void shouldReturnUnmodifiableBootstrapServers() {
            var props = new FlussSourceProperties(
                    "src",
                    new ArrayList<>(List.of("localhost:9123")),
                    "db",
                    "tbl",
                    FlussStartupMode.EARLIEST,
                    null,
                    Map.of()
            );

            var servers = props.bootstrapServers();
            assertThrows(UnsupportedOperationException.class, () -> servers.add("other:9123"));
        }
    }

    @Nested
    @DisplayName("Properties")
    class PropertiesTests {

        @Test
        @DisplayName("Should return unmodifiable properties map")
        void shouldReturnUnmodifiableProperties() {
            var props = new FlussSourceProperties(
                    "src",
                    List.of("localhost:9123"),
                    "db",
                    "tbl",
                    FlussStartupMode.EARLIEST,
                    null,
                    new HashMap<>(Map.of("k", "v"))
            );

            var map = props.properties();
            assertThrows(UnsupportedOperationException.class, () -> map.put("new", "val"));
        }

        @Test
        @DisplayName("Should return empty unmodifiable map when properties is null")
        void shouldReturnEmptyMapWhenPropertiesIsNull() {
            var props = new FlussSourceProperties(
                    "src",
                    List.of("localhost:9123"),
                    "db",
                    "tbl",
                    FlussStartupMode.EARLIEST,
                    null,
                    null
            );

            var map = props.properties();
            assertNotNull(map, "properties() should never return null");
            assertTrue(map.isEmpty(), "Expected empty map when constructed with null properties");
            assertThrows(UnsupportedOperationException.class, () -> map.put("k", "v"), "Returned map must be unmodifiable");
        }
    }

    @Nested
    @DisplayName("ToString")
    class ToString {

        @Test
        @DisplayName("Should summarize properties count without exposing map keys or values")
        void shouldSummarizePropertiesInToString() {
            var props = new FlussSourceProperties(
                "src",
                List.of("localhost:9123"),
                "db",
                "tbl",
                FlussStartupMode.EARLIEST,
                null,
                Map.of("client.security.oauth.secret", "top-secret-token")
            );
            var result = props.toString();

            assertAll(
                () -> assertTrue(result.contains("properties=<1 entries>")),
                () -> assertFalse(result.contains("client.security.oauth.secret")),
                () -> assertFalse(result.contains("top-secret-token"))
            );
        }

        @Test
        @DisplayName("Should render null when properties map is null")
        void shouldRenderNullWhenPropertiesIsNull() {
            var props = new FlussSourceProperties(
                "src",
                List.of("localhost:9123"),
                "db",
                "tbl",
                FlussStartupMode.EARLIEST,
                null,
                null
            );

            assertTrue(props.toString().contains("properties=null"));
        }
    }
}
