package com.human.performance.internal.contract;

import static org.junit.jupiter.api.Assertions.*;

import com.human.performance.api.config.*;
import com.human.performance.api.config.http.HeadersConfig;
import com.human.performance.api.config.http.HttpDefaultsConfig;
import com.human.performance.api.yaml.YamlTestConfig;
import com.human.performance.api.workload.ThreadGroupSettings;

import java.nio.file.*;
import java.util.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class YamlContractTest {
    @TempDir
    Path temp;

    private Path write(String n, String s) throws Exception {
        Path p = temp.resolve(n);
        Files.createDirectories(p.getParent());
        return Files.writeString(p, s);
    }

    @Test
    void emptyManifest() throws Exception {
        var y = YamlTestConfig.load(write("empty.yaml", "{}"));
        assertEquals("8080", y.applyTo(VariablesConfig.of(Map.of("basePort", "8080"))).values().get("basePort"));
    }

    @Test
    void overridesAndPreservesOptionalFields() throws Exception {
        Path m = write("x/test-plan.yaml", "variables: variables.yaml\nelements: elements.yaml\nworkload: workload.yaml\n");
        write("x/variables.yaml", "basePort: '${__P(port,8080)}'\nunknown: ignored\n");
        write("x/elements.yaml", "httpDefaults:\n  port: '${basePort}'\n");
        write("x/workload.yaml", "threadGroups:\n  app:\n    threads: 3\n    iterations: 4\nsetupThreadGroups:\n  prepare:\n    threads: 2\n");
        var y = YamlTestConfig.load(m);
        var c = y.applyTo(ConfigElements.builder().httpDefaults(HttpDefaultsConfig.builder().port(8080).build()).build());
        assertEquals("${basePort}", c.httpDefaults().orElseThrow().port().orElseThrow());
        assertTrue(c.httpDefaults().orElseThrow().followRedirects().isEmpty());
        assertEquals(3, y.threadGroup(ThreadGroupSettings.iterations("app", 1, 1)).iterations().threads());
        assertArrayEquals(new int[]{2, 1}, y.setupThreadGroup("prepare", 1, 1));
    }

    @Test
    void rejectsStrictFailures() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> YamlTestConfig.load(write("unknown.yaml", "mode: load\n")));
        assertThrows(IllegalArgumentException.class, () -> YamlTestConfig.load(write("null.yaml", "variables:\n")));
        assertThrows(IllegalArgumentException.class, () -> YamlTestConfig.load(write("absolute.yaml", "variables: /tmp/x.yaml\n")));
        assertThrows(IllegalArgumentException.class, () -> YamlTestConfig.load(write("duplicate.yaml", "variables: a.yaml\nvariables: b.yaml\n")));
        assertThrows(IllegalArgumentException.class, () -> YamlTestConfig.load(write("recursive.yaml", "variables: recursive.yaml\n")));
        Path nested = write("n/test-plan.yaml", "elements: elements.yaml\n");
        write("n/elements.yaml", "httpDefaults:\n  typo: value\n");
        assertThrows(IllegalArgumentException.class, () -> YamlTestConfig.load(nested).applyTo(ConfigElements.builder().httpDefaults(HttpDefaultsConfig.builder().port(8080).build()).build()));
        Path life = write("l/test-plan.yaml", "workload: workload.yaml\n");
        write("l/workload.yaml", "setupThreadGroups:\n  prepare:\n    threads: 1.5\n");
        assertThrows(IllegalArgumentException.class, () -> YamlTestConfig.load(life).setupThreadGroup("prepare", 1, 1));
    }

    @Test
    void rejectsBlankYamlHeaderName() throws Exception {
        Path manifest = write("headers/test-plan.yaml", "elements: elements.yaml\n");
        write("headers/elements.yaml", "headers:\n  ' ': value\n");
        var javaConfig = ConfigElements.builder()
                .headers(HeadersConfig.builder().header("Accept", "application/json").build())
                .build();

        assertThrows(IllegalArgumentException.class,
                () -> YamlTestConfig.load(manifest).applyTo(javaConfig));
    }
}
