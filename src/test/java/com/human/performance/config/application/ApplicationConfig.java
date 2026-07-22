package com.human.performance.config.application;

import com.human.performance.api.config.*;
import com.human.performance.api.config.http.*;
import com.human.performance.api.config.reporting.*;

import java.nio.file.Path;
import java.time.Duration;
import java.util.*;

public final class ApplicationConfig {
    private static final Path DEBUG = Path.of("src/test/resources/config/debug/test-plan.yaml").toAbsolutePath().normalize();
    private static final Path LOAD = Path.of("src/test/resources/config/load/test-plan.yaml").toAbsolutePath().normalize();

    private ApplicationConfig() {
    }

    public static VariablesConfig variables() {
        return VariablesConfig.of(new LinkedHashMap<>(
                        Map.of(
                                "baseProtocol", "http",
                                "baseHost", "localhost",
                                "basePort", "8080",
                                "requestId", "${__UUID()}"
                        )
                )
        );
    }

    public static ConfigElements elements(Path jtl) {
        return base(jtl).build();
    }

    public static ConfigElements yamlElements(Path manifest) {
        Path selected = manifest.toAbsolutePath().normalize();
        if (selected.equals(DEBUG))
            return base(Path.of("build/results/debug/run.jtl"))
                    .viewResultsTree(ViewResultsTreeConfig.builder()
                            .limit(100)
                            .build())
                    .build();
        if (selected.equals(LOAD))
            return base(Path.of("build/results/load/run.jtl"))
                    .influxBackend(InfluxBackendListenerConfig.builder()
                            .protocol("http")
                            .host("localhost")
                            .port(8086)
                            .endpoint("/write")
                            .application("application-api")
                            .measurement("jmeter")
                            .samplersRegex(".*")
                            .percentiles(90F, 95F, 99F)
                            .build())
                    .build();
        throw new IllegalArgumentException("Java plan has no explicit YAML profile for " + manifest);
    }

    private static ConfigElements.Builder base(Path jtl) {
        return ConfigElements.builder()
                .httpDefaults(new HttpDefaultsConfig(
                        "${baseProtocol}",
                        "${baseHost}",
                        "${basePort}",
                        Duration.ofSeconds(10),
                        Duration.ofSeconds(30),
                        true,
                        true))
                .headers(HeadersConfig.builder()
                        .header("Accept", "application/json")
                        .header("Content-Type", "application/json")
                        .build())
                .cookieManager(CookieManagerConfig.builder()
                        .clearEachIteration(true)
                        .policy(CookieManagerConfig.CookiePolicy.STANDARD)
                        .build())
                .cacheManager(CacheManagerConfig.enabled())
                .jtlWriter(JtlWriterConfig.builder(jtl).allFields(false).saveAsXml(false).build());
    }
}
