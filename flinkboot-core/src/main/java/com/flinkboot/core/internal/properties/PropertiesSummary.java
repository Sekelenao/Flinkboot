package com.flinkboot.core.internal.properties;

import java.util.Map;

/**
 * Internal utility for summarizing configuration property maps in {@code toString()} output
 * without exposing potentially sensitive keys or values.
 */
public final class PropertiesSummary {

    private PropertiesSummary() {
        throw new AssertionError("You cannot instantiate this class");
    }

    /**
     * Returns a redacted summary of the given properties map.
     *
     * @param properties the properties map, or {@code null}
     * @return {@code "null"} if {@code properties} is {@code null}, otherwise {@code "<N entries>"}
     */
    public static String summarize(Map<?, ?> properties) {
        if (properties == null) {
            return "null";
        }
        return "<" + properties.size() + " entries>";
    }
}
