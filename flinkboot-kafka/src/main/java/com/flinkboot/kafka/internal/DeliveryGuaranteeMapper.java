package com.flinkboot.kafka.internal;

import com.flinkboot.kafka.api.properties.sink.KafkaDeliveryGuarantee;
import org.apache.flink.connector.base.DeliveryGuarantee;

import java.util.Objects;

/**
 * Maps {@link KafkaDeliveryGuarantee} values to Flink {@link DeliveryGuarantee} instances.
 */
public final class DeliveryGuaranteeMapper {

    private DeliveryGuaranteeMapper() {
        throw new AssertionError("You cannot instantiate this class");
    }

    /**
     * Resolves the Flink {@link DeliveryGuarantee} for the given {@link KafkaDeliveryGuarantee}.
     *
     * @param guarantee the Flinkboot Kafka delivery guarantee
     * @return the corresponding Flink {@link DeliveryGuarantee}
     * @throws NullPointerException if {@code guarantee} is {@code null}
     */
    public static DeliveryGuarantee map(KafkaDeliveryGuarantee guarantee) {
        Objects.requireNonNull(guarantee, "guarantee must not be null");
        switch (guarantee) {
            case EXACTLY_ONCE:
                return DeliveryGuarantee.EXACTLY_ONCE;
            case AT_LEAST_ONCE:
                return DeliveryGuarantee.AT_LEAST_ONCE;
            case NONE:
                return DeliveryGuarantee.NONE;
        }
        throw new AssertionError("Unsupported delivery guarantee: " + guarantee);
    }
}
