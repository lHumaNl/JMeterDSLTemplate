package com.human.performance.internal.contract;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;

import org.junit.jupiter.api.Test;

class ArchitectureContractTest {
    @Test
    void applicationPackagesContainNoInfrastructureOrInternalImports() throws Exception {
        Path root = Path.of("src/test/java/com/human/performance");
        for (String p : new String[]{"config", "samplers", "scenarios", "threadgroups", "plans"})
            try (var files = Files.walk(root.resolve(p))) {
                for (Path f : files.filter(x -> x.toString().endsWith(".java")).toList()) {
                    String s = Files.readString(f);
                    assertFalse(s.contains("com.human.performance.internal"), f.toString());
                    assertFalse(f.getFileName().toString().endsWith("Test.java") && !s.contains("@Tag(\"load\")"), f.toString());
                }
            }
    }
}
