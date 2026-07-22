package com.human.performance.api.yaml;

import com.human.performance.api.config.ConfigElements;
import com.human.performance.api.config.VariablesConfig;
import com.human.performance.api.config.http.HttpDefaultsConfig;
import com.human.performance.api.config.http.HeadersConfig;
import com.human.performance.api.config.http.CookieManagerConfig;
import com.human.performance.api.config.reporting.*;
import com.human.performance.api.workload.ThreadGroupSettings;
import com.human.performance.internal.config.yaml.YamlConfigLoader;
import com.human.performance.internal.validation.YamlConfigurationException;

import java.nio.file.Path;
import java.time.Duration;
import java.util.*;
import java.util.logging.Logger;

public final class YamlTestConfig {
    private static final Logger LOG = Logger.getLogger(YamlTestConfig.class.getName());
    private final YamlConfigLoader.Data data;

    private YamlTestConfig(YamlConfigLoader.Data data) {
        this.data = data;
    }

    public static YamlTestConfig load(Path path) {
        return new YamlTestConfig(YamlConfigLoader.load(path));
    }

    public static YamlTestConfig loadFromSystemProperty(String name) {
        String value = System.getProperty(name);
        if (value == null || value.isBlank())
            throw new IllegalArgumentException(name + " must identify test-plan.yaml");
        return load(Path.of(value));
    }

    public VariablesConfig applyTo(VariablesConfig javaConfig) {
        Map<String, String> result = new LinkedHashMap<>(javaConfig.values());
        data.variables().forEach((name, value) -> {
            if (result.containsKey(name)) result.put(name, value);
            else warn("variables." + name, name);
        });
        return new VariablesConfig(result);
    }

    public ConfigElements applyTo(ConfigElements javaConfig) {
        ConfigElements.Builder builder = ConfigElements.builder();
        copy(javaConfig, builder);
        data.elements().forEach((slot, value) -> {
            Map<String, Object> map = map(value, "elements." + slot);
            validateSlot(slot, map);
            if (!exists(javaConfig, slot)) {
                warn("elements." + slot, slot);
                return;
            }
            switch (slot) {
                case "httpDefaults" -> builder.httpDefaults(http(javaConfig.httpDefaults().orElseThrow(), map));
                case "headers" -> builder.headers(HeadersConfig.of(strings(map, "elements.headers")));
                case "cookieManager" -> builder.cookieManager(CookieManagerConfig.builder()
                        .clearEachIteration(bool(map, "clearEachIteration", javaConfig.cookieManager().orElseThrow().clearEachIteration(), "elements.cookieManager"))
                        .policy(cookiePolicy(map, javaConfig.cookieManager().orElseThrow().policy()))
                        .build());
                case "cacheManager" -> {
                }
                case "jtl" -> {
                    var current = javaConfig.jtlWriter().orElseThrow();
                    var jtlBuilder = JtlWriterConfig.builder(current)
                            .path(path(map, "path", current.path()));
                    if (map.containsKey("allFields")) {
                        jtlBuilder.allFields(bool(map, "allFields", false, "elements.jtl"));
                    }
                    if (map.containsKey("saveAsXml")) {
                        jtlBuilder.saveAsXml(bool(map, "saveAsXml", false, "elements.jtl"));
                    }
                    if (map.containsKey("logOnly")) {
                        jtlBuilder.logOnly(jtlSampleStatus(map.get("logOnly")));
                    }
                    if (map.containsKey("fields")) {
                        jtlFields(map.get("fields")).forEach(jtlBuilder::field);
                    }
                    if (map.containsKey("variables")) {
                        jtlBuilder.variables(jtlVariables(map.get("variables")));
                    }
                    builder.jtlWriter(jtlBuilder.build());
                }
                case "resultsTree" -> builder.viewResultsTree(ViewResultsTreeConfig.builder()
                        .limit(integer(map, "limit", javaConfig.resultsTree().orElseThrow().limit(), "elements.resultsTree"))
                        .build());
                case "influx" -> builder.influxBackend(influx(javaConfig.influxBackend().orElseThrow(), map));
                default -> throw new IllegalStateException(slot);
            }
        });
        return builder.build();
    }

    public ThreadGroupSettings threadGroup(ThreadGroupSettings javaSettings) {
        ThreadGroupSettings yaml = data.main().get(javaSettings.name());
        return yaml == null ? javaSettings : YamlConfigLoader.merge(javaSettings, yaml);
    }

    public int[] setupThreadGroup(String name, int threads, int iterations) {
        return lifecycle(name, threads, iterations, data.setup());
    }

    public int[] teardownThreadGroup(String name, int threads, int iterations) {
        return lifecycle(name, threads, iterations, data.teardown());
    }

    public void warnUnusedThreadGroups(Set<String> main, Set<String> setup, Set<String> teardown) {
        warnUnused(data.main(), main);
        warnUnused(data.setup(), setup);
        warnUnused(data.teardown(), teardown);
    }

    private int[] lifecycle(String name, int threads, int iterations, Map<String, ThreadGroupSettings> values) {
        ThreadGroupSettings yaml = values.get(name);
        if (yaml == null) return new int[]{threads, iterations};
        Map<String, Object> raw = YamlConfigLoader.values(yaml);
        String location = YamlConfigLoader.location(yaml);
        if (raw.isEmpty() || !Set.of("threads", "iterations").containsAll(raw.keySet()))
            throw error(location, "allows only threads and iterations");
        return new int[]{integer(raw, "threads", threads, location), integer(raw, "iterations", iterations, location)};
    }

    private void warnUnused(Map<String, ThreadGroupSettings> values, Set<String> active) {
        values.forEach((name, value) -> {
            if (!active.contains(name)) warn(YamlConfigLoader.location(value), name);
        });
    }

    private void warn(String location, String name) {
        LOG.warning(data.manifest() + ":" + location + " override ignored because Java plan has no '" + name + "'");
    }

    private static boolean exists(ConfigElements c, String slot) {
        return switch (slot) {
            case "httpDefaults" -> c.httpDefaults().isPresent();
            case "headers" -> c.headers().isPresent();
            case "cookieManager" -> c.cookieManager().isPresent();
            case "cacheManager" -> c.cacheManager().isPresent();
            case "jtl" -> c.jtlWriter().isPresent();
            case "resultsTree" -> c.resultsTree().isPresent();
            case "influx" -> c.influxBackend().isPresent();
            default -> false;
        };
    }

    private static void copy(ConfigElements c, ConfigElements.Builder b) {
        c.httpDefaults().ifPresent(b::httpDefaults);
        c.headers().ifPresent(b::headers);
        c.cookieManager().ifPresent(b::cookieManager);
        c.cacheManager().ifPresent(b::cacheManager);
        c.jtlWriter().ifPresent(b::jtlWriter);
        c.resultsTree().ifPresent(b::viewResultsTree);
        c.influxBackend().ifPresent(b::influxBackend);
    }

    private static HttpDefaultsConfig http(HttpDefaultsConfig current, Map<String, Object> map) {
        var b = HttpDefaultsConfig.builder();
        optional(map, "protocol", current.protocol().orElse(null), b::protocol);
        optional(map, "host", current.host().orElse(null), b::host);
        optional(map, "port", current.port().orElse(null), b::port);
        Duration connection = duration(map, "connectionTimeout", current.connectionTimeout().orElse(null), "elements.httpDefaults");
        if (connection != null) b.connectionTimeout(connection);
        Duration response = duration(map, "responseTimeout", current.responseTimeout().orElse(null), "elements.httpDefaults");
        if (response != null) b.responseTimeout(response);
        if (map.containsKey("followRedirects"))
            b.followRedirects(bool(map, "followRedirects", false, "elements.httpDefaults"));
        else current.followRedirects().ifPresent(b::followRedirects);
        if (map.containsKey("keepAlive")) b.keepAlive(bool(map, "keepAlive", false, "elements.httpDefaults"));
        else current.keepAlive().ifPresent(b::keepAlive);
        return b.build();
    }

    private static InfluxBackendListenerConfig influx(InfluxBackendListenerConfig c, Map<String, Object> m) {
        var builder = InfluxBackendListenerConfig.builder(c)
                .protocol(string(m, "protocol", c.protocol()))
                .host(string(m, "host", c.host()))
                .port(string(m, "port", c.port()))
                .endpoint(string(m, "endpoint", c.endpoint()))
                .database(string(m, "database", c.database()))
                .basicAuth(string(m, "username", c.username()), string(m, "password", c.password()))
                .application(string(m, "application", c.application()))
                .measurement(string(m, "measurement", c.measurement()))
                .samplersRegex(string(m, "samplersRegex", c.samplersRegex()));
        if (m.containsKey("percentiles")) {
            builder.percentiles(floats(m.get("percentiles"), "elements.influx.percentiles"));
        }
        if (m.containsKey("customTags")) {
            builder.customTags(strings(map(m.get("customTags"), "elements.influx.customTags"), "elements.influx.customTags"));
        }
        return builder.build();
    }

    private static void validateSlot(String slot, Map<String, Object> map) {
        Set<String> allowed = switch (slot) {
            case "httpDefaults" ->
                    Set.of("protocol", "host", "port", "connectionTimeout", "responseTimeout", "followRedirects", "keepAlive");
            case "headers" -> null;
            case "cookieManager" -> Set.of("clearEachIteration", "policy");
            case "cacheManager" -> Set.of();
            case "jtl" -> Set.of("path", "allFields", "saveAsXml", "logOnly", "fields", "variables");
            case "resultsTree" -> Set.of("limit");
            case "influx" ->
                    Set.of("protocol", "host", "port", "endpoint", "database", "username", "password", "application", "measurement", "samplersRegex", "percentiles", "customTags");
            default -> throw error("elements", "unknown slot '" + slot + "'");
        };
        if (allowed != null) map.keySet().stream().filter(k -> !allowed.contains(k)).findFirst().ifPresent(k -> {
            throw error("elements." + slot, "unknown field '" + k + "'");
        });
    }

    private static Map<String, Object> map(Object value, String location) {
        if (!(value instanceof Map<?, ?> raw)) throw error(location, "must be a mapping");
        Map<String, Object> result = new LinkedHashMap<>();
        raw.forEach((k, v) -> {
            if (!(k instanceof String)) throw error(location, "contains non-string key");
            result.put((String) k, v);
        });
        return result;
    }

    private static Map<String, String> strings(Map<String, Object> map, String location) {
        Map<String, String> result = new LinkedHashMap<>();
        map.forEach((k, v) -> {
            if (v == null || v instanceof Map || v instanceof List) throw error(location + "." + k, "must be scalar");
            result.put(k, String.valueOf(v));
        });
        return result;
    }

    private static List<Float> floats(Object value, String location) {
        if (!(value instanceof List<?> list) || list.isEmpty()) throw error(location, "must be a non-empty list");
        List<Float> result = new ArrayList<>();
        for (Object item : list) {
            if (!(item instanceof Number number)) throw error(location, "must contain numbers");
            result.add(number.floatValue());
        }
        return result;
    }

    private static String string(Map<String, Object> map, String key, String fallback) {
        if (!map.containsKey(key)) return fallback;
        Object value = map.get(key);
        if (value == null || value instanceof Map || value instanceof List)
            throw error("elements.influx." + key, "must be scalar");
        return String.valueOf(value);
    }

    private static boolean bool(Map<String, Object> map, String key, boolean fallback, String location) {
        if (!map.containsKey(key)) return fallback;
        if (!(map.get(key) instanceof Boolean value)) throw error(location + "." + key, "must be boolean");
        return value;
    }

    private static CookieManagerConfig.CookiePolicy cookiePolicy(
            Map<String, Object> map,
            CookieManagerConfig.CookiePolicy fallback
    ) {
        if (!map.containsKey("policy")) {
            return fallback;
        }
        Object value = map.get("policy");
        if (!(value instanceof String text)) {
            throw error("elements.cookieManager.policy", "must be a string");
        }
        try {
            return CookieManagerConfig.CookiePolicy.valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw error("elements.cookieManager.policy", "uses unsupported policy '" + text + "'");
        }
    }

    private static JtlWriterConfig.SampleStatus jtlSampleStatus(Object value) {
        if (!(value instanceof String text)) {
            throw error("elements.jtl.logOnly", "must be ALL, SUCCESS, or ERROR");
        }
        try {
            return JtlWriterConfig.SampleStatus.valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw error("elements.jtl.logOnly", "must be ALL, SUCCESS, or ERROR");
        }
    }

    private static Map<JtlWriterConfig.Field, Boolean> jtlFields(Object value) {
        Map<String, Object> raw = map(value, "elements.jtl.fields");
        Map<JtlWriterConfig.Field, Boolean> fields = new EnumMap<>(JtlWriterConfig.Field.class);
        raw.forEach((name, enabled) -> {
            JtlWriterConfig.Field field;
            try {
                field = JtlWriterConfig.Field.valueOf(name.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                throw error("elements.jtl.fields." + name, "is unsupported");
            }
            if (!(enabled instanceof Boolean flag)) {
                throw error("elements.jtl.fields." + name, "must be boolean");
            }
            fields.put(field, flag);
        });
        return fields;
    }

    private static String[] jtlVariables(Object value) {
        if (!(value instanceof List<?> list)) {
            throw error("elements.jtl.variables", "must be a list");
        }
        return list.stream().map(item -> {
            if (!(item instanceof String name) || name.isBlank()) {
                throw error("elements.jtl.variables", "must contain non-blank strings");
            }
            return name;
        }).toArray(String[]::new);
    }

    private static int integer(Map<String, Object> map, String key, int fallback, String location) {
        if (!map.containsKey(key)) return fallback;
        Object value = map.get(key);
        if (!(value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long))
            throw error(location + "." + key, "must be a positive integer");
        long number = ((Number) value).longValue();
        if (number <= 0 || number > Integer.MAX_VALUE) throw error(location + "." + key, "must be a positive integer");
        return (int) number;
    }

    private static Path path(Map<String, Object> map, String key, Path fallback) {
        if (!map.containsKey(key)) return fallback;
        Object value = map.get(key);
        if (!(value instanceof String text) || text.isBlank())
            throw error("elements.jtl." + key, "must be a non-blank string");
        return Path.of(text);
    }

    private static Duration duration(Map<String, Object> map, String key, Duration fallback, String location) {
        if (!map.containsKey(key)) return fallback;
        Object value = map.get(key);
        if (!(value instanceof String text) || !text.matches("[1-9]\\d*[smh]"))
            throw error(location + "." + key, "must use s, m, or h");
        long amount = Long.parseLong(text.substring(0, text.length() - 1));
        return switch (text.charAt(text.length() - 1)) {
            case 's' -> Duration.ofSeconds(amount);
            case 'm' -> Duration.ofMinutes(amount);
            default -> Duration.ofHours(amount);
        };
    }

    private static void optional(Map<String, Object> map, String key, String fallback, java.util.function.Consumer<String> consumer) {
        String value = fallback;
        if (map.containsKey(key)) {
            Object raw = map.get(key);
            if (raw == null || raw instanceof Map || raw instanceof List)
                throw error("elements.httpDefaults." + key, "must be scalar");
            value = String.valueOf(raw);
        }
        if (value != null) consumer.accept(value);
    }

    private static Map<String, Object> merge(Map<String, Object> base, Map<String, Object> override) {
        Map<String, Object> result = new LinkedHashMap<>(base);
        result.putAll(override);
        return result;
    }

    private static YamlConfigurationException error(String location, String message) {
        return new YamlConfigurationException(location + " " + message);
    }
}
