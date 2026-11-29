package com.flinkboot.core.integration;

import com.flinkboot.core.api.typing.collection.ListTypeInfoFactory;
import com.flinkboot.core.api.typing.time.DurationTypeInfoFactory;
import org.apache.flink.api.common.typeinfo.TypeInfo;

import java.time.Duration;
import java.util.List;

public final class MetricEvent {

    public String key;
    public long count;

    @TypeInfo(DurationTypeInfoFactory.class)
    public Duration processingTime;

    @TypeInfo(ListTypeInfoFactory.class)
    public List<String> tags;
}
