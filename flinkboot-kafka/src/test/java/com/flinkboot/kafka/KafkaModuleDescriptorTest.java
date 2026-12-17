package com.flinkboot.kafka;

import com.flinkboot.kafka.api.properties.source.KafkaSourceProperties;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.lang.module.ModuleDescriptor;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class KafkaModuleDescriptorTest {

    @Test
    void jakartaValidationIsRequiredTransitively() throws Exception {
        Path classesDirectory = Path.of(KafkaSourceProperties.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI());
        ModuleDescriptor descriptor;
        try (InputStream moduleInfo = Files.newInputStream(classesDirectory.resolve("module-info.class"))) {
            descriptor = ModuleDescriptor.read(moduleInfo);
        }
        ModuleDescriptor.Requires validation = descriptor.requires().stream()
                .filter(requires -> requires.name().equals("jakarta.validation"))
                .findFirst()
                .orElseThrow();
        assertTrue(validation.modifiers().contains(ModuleDescriptor.Requires.Modifier.TRANSITIVE),
                "jakarta.validation must be required transitively but was " + validation.modifiers());
    }
}
