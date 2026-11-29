package com.flinkboot.test.internal.pojo.handler;

import com.flinkboot.test.internal.pojo.PojoValidationTask;
import org.apache.flink.api.common.typeinfo.TypeInformation;

import java.util.Objects;
import java.util.function.Consumer;

public final class GenericParametersTypeHandler implements TypeInformationHandler {

    @Override
    public boolean supports(TypeInformation<?> typeInfo) {
        Objects.requireNonNull(typeInfo, "typeInfo must not be null");
        var genericParameters = typeInfo.getGenericParameters();
        return genericParameters != null && !genericParameters.isEmpty();
    }

    @Override
    public boolean isStructural() {
        return true;
    }

    @Override
    public void handle(PojoValidationTask<?> task, Consumer<PojoValidationTask<?>> enqueuer, Consumer<String> errors) {
        Objects.requireNonNull(task, "task must not be null");
        Objects.requireNonNull(enqueuer, "enqueuer must not be null");
        Objects.requireNonNull(errors, "errors must not be null");
        var genericParameters = task.typeInfo().getGenericParameters();
        if (genericParameters == null) {
            return;
        }
        for (var entry : genericParameters.entrySet()) {
            enqueuer.accept(new PojoValidationTask<>(task.path() + "<" + entry.getKey() + ">", entry.getValue()));
        }
    }

}
