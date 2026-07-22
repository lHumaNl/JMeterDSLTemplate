package com.human.performance.internal.contract;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;

import org.junit.jupiter.api.Test;

class GradleContractTest {
    @Test
    void tasksAndTagsAreConfigured() throws Exception {
        String g = Files.readString(Path.of("build.gradle"));
        assertTrue(g.contains("excludeTags 'load'"));
        assertTrue(g.contains("registerLoadTask('loadCode', 'code')"));
        assertTrue(g.contains("registerLoadTask('loadYaml', 'yaml')"));
        assertTrue(g.contains("loadYaml requires -Pload.config=<test-plan.yaml>"));
    }
}
