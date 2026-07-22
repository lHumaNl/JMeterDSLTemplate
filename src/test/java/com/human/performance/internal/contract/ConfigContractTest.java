package com.human.performance.internal.contract;

import static org.junit.jupiter.api.Assertions.*;
import static us.abstracta.jmeter.javadsl.JmeterDsl.dummySampler;

import com.human.performance.api.config.*;
import com.human.performance.api.config.http.*;
import com.human.performance.api.config.reporting.*;
import com.human.performance.api.plans.TemplatePlanFactory;
import com.human.performance.api.threadgroups.ThreadGroups;

import java.nio.file.*;
import java.time.Duration;
import java.util.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class ConfigContractTest {
    @TempDir
    Path temp;

    @Test
    void preservesPortAndSemanticOrder() throws Exception {
        Path jtl = temp.resolve("result.jtl");
        var influx = InfluxBackendListenerConfig.builder()
                .protocol("http")
                .host("localhost")
                .port(8086)
                .endpoint("/write")
                .application("app")
                .measurement("jmeter")
                .percentiles(90F, 99F)
                .customTag("environment", "test")
                .build();
        var config = ConfigElements.builder()
                .httpDefaults(new HttpDefaultsConfig("${protocol}", "${host}", "${basePort}", Duration.ofSeconds(1), Duration.ofSeconds(2), true, true))
                .headers(HeadersConfig.builder().header("Accept", "application/json").build())
                .jtlWriter(JtlWriterConfig.leanCsv(jtl))
                .viewResultsTree(ViewResultsTreeConfig.builder().limit(10).build())
                .influxBackend(influx)
                .build();
        var setup = ThreadGroups.setup("prepare", 1, 1, dummySampler("setup request", "OK"));
        var main = ThreadGroups.iterations("main", 1, 1, dummySampler("main request", "OK"));
        var down = ThreadGroups.teardown("cleanup", 1, 1, dummySampler("cleanup request", "OK"));
        String j = JmxSupport.save(TemplatePlanFactory.builder().variables(VariablesConfig.of(Map.of("basePort", "8080"))).configElements(config).setupThreadGroups(List.of(setup)).threadGroups(List.of(main)).teardownThreadGroups(List.of(down)).runThreadGroupsConsecutively(true).build(), temp);
        JmxSupport.order(j, "User Defined Variables", "HTTP Request Defaults", "testname=\"prepare\"", "testname=\"main\"", "testname=\"cleanup\"", "Simple Data Writer", "View Results Tree", "InfluxdbBackendListenerClient");
        assertTrue(j.contains("${basePort}"));
        assertTrue(j.contains("InfluxdbBackendListenerClient"));
        assertTrue(j.contains("environment"));
        assertTrue(j.contains("test"));
        assertFalse(j.contains("influxdbToken"));
        assertTrue(j.contains("TestPlan.serialize_threadgroups"));
        assertTrue(j.contains(">true<"));
    }

    @Test
    void rejectsExistingJtl() {
        Path f = temp.resolve("exists.jtl");
        assertDoesNotThrow(() -> Files.writeString(f, "x"));
        var c = ConfigElements.builder().jtlWriter(JtlWriterConfig.leanCsv(f)).build();
        assertThrows(IllegalStateException.class, () -> TemplatePlanFactory.builder().configElements(c).build());
    }

    @Test
    void validatesExplicitElements() {
        assertThrows(IllegalArgumentException.class, () -> ViewResultsTreeConfig.builder().limit(0).build());
        assertThrows(IllegalArgumentException.class, () -> HttpDefaultsConfig.builder().port("65536"));
        assertThrows(IllegalArgumentException.class, () -> HttpDefaultsConfig.builder().port("abc"));
        assertThrows(IllegalArgumentException.class, () -> HeadersConfig.of(Map.of(" ", "value")));
        assertTrue(ConfigElements.builder().build().jtlWriter().isEmpty());
    }

    @Test
    void buildersDefensivelyCopyCollectionsAndCopyInfluxConfiguration() {
        List<Float> percentiles = new ArrayList<>(List.of(90F, 99F));
        Map<String, String> tags = new LinkedHashMap<>(Map.of("environment", "test"));
        var source = InfluxBackendListenerConfig.builder()
                .protocol("http")
                .host("localhost")
                .port(8086)
                .endpoint("/write")
                .application("app")
                .measurement("jmeter")
                .percentiles(percentiles)
                .customTags(tags)
                .build();

        percentiles.add(50F);
        tags.put("changed", "outside");
        var copy = InfluxBackendListenerConfig.builder(source)
                .customTag("copy", "only")
                .build();

        assertEquals(List.of(90F, 99F), source.percentiles());
        assertEquals(Map.of("environment", "test"), source.customTags());
        assertFalse(source.customTags().containsKey("copy"));
        assertEquals("only", copy.customTags().get("copy"));

        Map<String, String> headers = new LinkedHashMap<>(Map.of("Accept", "application/json"));
        var headerConfig = HeadersConfig.of(headers);
        headers.put("Changed", "outside");
        assertEquals(Map.of("Accept", "application/json"), headerConfig.values());
    }

    @Test
    void mapsCookiePolicyAndDetailedJtlOptions() throws Exception {
        var jtl = JtlWriterConfig.builder(temp.resolve("errors.jtl"))
                .logOnly(JtlWriterConfig.SampleStatus.ERROR)
                .saveAsXml(false)
                .field(JtlWriterConfig.Field.REQUEST_HEADERS, true)
                .field(JtlWriterConfig.Field.RESPONSE_DATA, true)
                .variables("requestId", "tenantId")
                .build();
        var config = ConfigElements.builder()
                .cookieManager(CookieManagerConfig.builder()
                        .clearEachIteration(true)
                        .policy(CookieManagerConfig.CookiePolicy.STANDARD_STRICT)
                        .build())
                .cacheManager(CacheManagerConfig.enabled())
                .jtlWriter(jtl)
                .build();

        String jmx = JmxSupport.save(
                TemplatePlanFactory.builder().configElements(config).build(), temp.resolve("options"));

        assertTrue(jmx.contains("standard-strict"));
        assertTrue(jmx.contains("requestHeaders"));
        assertTrue(jmx.contains("responseData"));
        assertEquals(List.of("requestId", "tenantId"), jtl.variables());
    }
}
