package com.flinkboot.fluss.api.properties.source;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.flinkboot.core.api.validation.ValidatableProperties;
import com.flinkboot.core.internal.annotation.Generated;
import com.flinkboot.core.internal.properties.PropertiesSummary;
import com.flinkboot.fluss.internal.validation.properties.source.FlussSourcePropertiesValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;

/**
 * Configuration properties for Apache Fluss sources in Apache Flink.
 */
public final class FlussSourceProperties implements Serializable, ValidatableProperties {

    private static final long serialVersionUID = 1L;

    @NotBlank
    private final String name;

    @NotEmpty
    private final List<@NotBlank String> bootstrapServers;

    @NotBlank
    private final String database;

    @NotBlank
    private final String table;

    @NotNull
    private final FlussStartupMode startupMode;

    @PositiveOrZero
    private final Long startupTimestamp;

    private final Map<@NotBlank String, @NotNull String> properties;

    /**
     * Creates a new {@code FlussSourceProperties} instance.
     *
     * @param name             source operator name in Flink DAG
     * @param bootstrapServers list of Fluss coordinator/server addresses
     * @param database         target Fluss database name
     * @param table            target Fluss table name
     * @param startupMode      startup mode (EARLIEST, LATEST, FULL, TIMESTAMP)
     * @param startupTimestamp timestamp in milliseconds (required if startupMode is TIMESTAMP)
     * @param properties       additional Fluss client/scanner configuration properties
     */
    @JsonCreator
    public FlussSourceProperties(
        @JsonProperty("name") String name,
        @JsonProperty("bootstrap-servers") List<String> bootstrapServers,
        @JsonProperty("database") String database,
        @JsonProperty("table") String table,
        @JsonProperty("startup-mode") FlussStartupMode startupMode,
        @JsonProperty("startup-timestamp") Long startupTimestamp,
        @JsonProperty("properties") Map<String, String> properties
    ) {
        this.name = name;
        this.bootstrapServers = bootstrapServers;
        this.database = database;
        this.table = table;
        this.startupMode = startupMode;
        this.startupTimestamp = startupTimestamp;
        this.properties = properties;
    }

    @Override
    public boolean validate(ConstraintValidatorContext context) {
        return FlussSourcePropertiesValidator.validate(this, context);
    }

    /**
     * Returns the source operator name.
     *
     * @return the source name
     */
    public String name() {
        return name;
    }

    /**
     * Returns the list of Fluss bootstrap server addresses.
     *
     * @return the bootstrap servers list
     */
    public List<String> bootstrapServers() {
        if (bootstrapServers == null) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(bootstrapServers);
    }

    /**
     * Returns the Fluss database name.
     *
     * @return the database name
     */
    public String database() {
        return database;
    }

    /**
     * Returns the Fluss table name.
     *
     * @return the table name
     */
    public String table() {
        return table;
    }

    /**
     * Returns the Fluss startup mode.
     *
     * @return the startup mode
     */
    public FlussStartupMode startupMode() {
        return startupMode;
    }

    /**
     * Returns the startup timestamp in milliseconds, if configured.
     *
     * @return an {@link OptionalLong} containing the timestamp, or empty if not set
     */
    public OptionalLong startupTimestamp() {
        if (startupTimestamp == null) {
            return OptionalLong.empty();
        }
        return OptionalLong.of(startupTimestamp);
    }

    /**
     * Returns additional Fluss configuration properties.
     *
     * @return an unmodifiable map of properties
     */
    public Map<String, String> properties() {
        if (properties == null) {
            return Collections.emptyMap();
        }
        return Collections.unmodifiableMap(properties);
    }

    @Override
    @Generated
    public boolean equals(Object other) {
        if (!(other instanceof FlussSourceProperties)) {
            return false;
        }
        var o = (FlussSourceProperties) other;
        return Objects.equals(name, o.name)
            && Objects.equals(bootstrapServers, o.bootstrapServers)
            && Objects.equals(database, o.database)
            && Objects.equals(table, o.table)
            && startupMode == o.startupMode
            && Objects.equals(startupTimestamp, o.startupTimestamp)
            && Objects.equals(properties, o.properties);
    }

    @Override
    @Generated
    public int hashCode() {
        return Objects.hash(name, bootstrapServers, database, table, startupMode, startupTimestamp, properties);
    }

    @Override
    @Generated
    public String toString() {
        return "FlussSourceProperties{" +
            "name='" + name + '\'' +
            ", bootstrapServers=" + bootstrapServers +
            ", database='" + database + '\'' +
            ", table='" + table + '\'' +
            ", startupMode=" + startupMode +
            ", startupTimestamp=" + startupTimestamp +
            ", properties=" + PropertiesSummary.summarize(properties) +
            '}';
    }
}
