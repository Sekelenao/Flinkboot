package com.flinkboot.test.integration;

import com.flinkboot.core.api.typing.time.DurationTypeInfoFactory;
import org.apache.flink.api.common.typeinfo.TypeInfo;

import java.time.Duration;

public final class OrderEvent {

    public String orderId;

    @TypeInfo(DurationTypeInfoFactory.class)
    public Duration latency;
}
