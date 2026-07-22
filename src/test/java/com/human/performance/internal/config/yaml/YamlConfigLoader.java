package com.human.performance.internal.config.yaml;

import com.human.performance.api.workload.ThreadGroupSettings;
import com.human.performance.internal.validation.YamlConfigurationException;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import org.yaml.snakeyaml.*;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

public final class YamlConfigLoader {
    private static final Set<String> MANIFEST = Set.of("variables", "elements", "workload");

    private YamlConfigLoader() {
    }

    public record Data(Path manifest, Map<String, String> variables, Map<String, Object> elements,
                       Map<String, ThreadGroupSettings> main, Map<String, ThreadGroupSettings> setup,
                       Map<String, ThreadGroupSettings> teardown) {
    }

    public static String location(ThreadGroupSettings s) {
        return ((MappedThreadGroupSettings) s).location();
    }

    public static Map<String, Object> values(ThreadGroupSettings s) {
        return ((MappedThreadGroupSettings) s).values();
    }

    public static ThreadGroupSettings merge(ThreadGroupSettings base, ThreadGroupSettings override) {
        return ((MappedThreadGroupSettings) override).merge(toMap(base));
    }

    private static Map<String, Object> toMap(ThreadGroupSettings b) {
        try {
            var v = b.closed();
            List<Map<String, Object>> s = new ArrayList<>();
            for (var x : v.stages())
                s.add(Map.of("users", x.users(), "ramp", duration(x.ramp()), "hold", duration(x.hold())));
            return Map.of("stages", s);
        } catch (IllegalArgumentException ignored) {
        }
        try {
            var v = b.rps();
            return rateMap(v.maxThreads(), v.stages(), "requestsPerSecond");
        } catch (IllegalArgumentException ignored) {
        }
        try {
            var v = b.arrivals();
            return rateMap(v.maxThreads(), v.stages(), "iterationsPerSecond");
        } catch (IllegalArgumentException ignored) {
        }
        var v = b.iterations();
        return Map.of("threads", v.threads(), "iterations", v.iterations());
    }

    private static Map<String, Object> rateMap(int max, List<ThreadGroupSettings.RateStage> stages, String field) {
        List<Map<String, Object>> s = new ArrayList<>();
        for (var x : stages) s.add(Map.of(field, x.target(), "ramp", duration(x.ramp()), "hold", duration(x.hold())));
        return Map.of("maxThreads", max, "stages", s);
    }

    private static String duration(java.time.Duration v) {
        long s = v.toSeconds();
        if (s != 0 && s % 3600 == 0) return s / 3600 + "h";
        if (s != 0 && s % 60 == 0) return s / 60 + "m";
        return s + "s";
    }

    public static Data load(Path input) {
        Path manifest = input.toAbsolutePath().normalize();
        Map<String, Object> refs = read(manifest);
        only(refs, MANIFEST, manifest.toString());
        Map<String, String> vars = new LinkedHashMap<>();
        Map<String, Object> elements = Map.of();
        Map<String, ThreadGroupSettings> main = Map.of(), setup = Map.of(), teardown = Map.of();
        if (refs.containsKey("variables")) {
            Path p = ref(refs, "variables", manifest);
            read(p).forEach((k, v) -> {
                if (v == null || v instanceof Map || v instanceof List) error(p + "." + k, "must be scalar");
                vars.put(k, String.valueOf(v));
            });
        }
        if (refs.containsKey("elements")) {
            Path p = ref(refs, "elements", manifest);
            elements = read(p);
            only(elements, Set.of("httpDefaults", "headers", "cookieManager", "cacheManager", "jtl", "resultsTree", "influx"), p.toString());
        }
        if (refs.containsKey("workload")) {
            Path p = ref(refs, "workload", manifest);
            Map<String, Object> w = read(p);
            only(w, Set.of("threadGroups", "setupThreadGroups", "teardownThreadGroups"), p.toString());
            main = groups(w.get("threadGroups"), p + ".threadGroups");
            setup = groups(w.get("setupThreadGroups"), p + ".setupThreadGroups");
            teardown = groups(w.get("teardownThreadGroups"), p + ".teardownThreadGroups");
        }
        return new Data(manifest, Collections.unmodifiableMap(vars), elements, main, setup, teardown);
    }

    private static Map<String, ThreadGroupSettings> groups(Object raw, String location) {
        if (raw == null) return Map.of();
        Map<String, Object> m = map(raw, location);
        Map<String, ThreadGroupSettings> result = new LinkedHashMap<>();
        m.forEach((name, value) -> {
            Map<String, Object> d = map(value, location + "." + name);
            only(d, Set.of("maxThreads", "stages", "threads", "iterations"), location + "." + name);
            if (d.containsKey("stages")) {
                Object rawStages = d.get("stages");
                if (!(rawStages instanceof List<?>)) error(location + "." + name + ".stages", "must be list");
                List<?> stages = (List<?>) rawStages;
                for (int i = 0; i < stages.size(); i++) {
                    Map<String, Object> stage = map(stages.get(i), location + "." + name + ".stages[" + i + "]");
                    only(stage, Set.of("users", "requestsPerSecond", "iterationsPerSecond", "ramp", "hold"), location + "." + name + ".stages[" + i + "]");
                }
            }
            result.put(name, new MappedThreadGroupSettings(name, d, location + "." + name));
        });
        return Collections.unmodifiableMap(result);
    }

    private static Path ref(Map<String, Object> r, String f, Path manifest) {
        Object v = r.get(f);
        if (v == null) error(manifest + "." + f, "must not be null");
        if (!(v instanceof String) || ((String) v).isBlank()) error(manifest + "." + f, "must be relative path");
        Path p = Path.of((String) v);
        if (p.isAbsolute()) error(manifest + "." + f, "must be relative path");
        Path resolved = manifest.getParent().resolve(p).normalize();
        if (resolved.equals(manifest)) error(manifest + "." + f, "recursive include is not supported");
        return resolved;
    }

    private static Map<String, Object> read(Path p) {
        if (!Files.isRegularFile(p)) error(p.toString(), "file is missing");
        try (Reader r = Files.newBufferedReader(p)) {
            Object o = yaml().load(r);
            return o == null ? Map.of() : map(o, p.toString());
        } catch (IOException | YAMLException e) {
            throw new YamlConfigurationException("Cannot parse " + p, e);
        }
    }

    private static Map<String, Object> map(Object o, String l) {
        if (!(o instanceof Map<?, ?>)) error(l, "must be mapping");
        Map<String, Object> r = new LinkedHashMap<>();
        ((Map<?, ?>) o).forEach((k, v) -> {
            if (!(k instanceof String) || ((String) k).isBlank()) error(l, "invalid key");
            r.put((String) k, v);
        });
        return r;
    }

    private static void only(Map<String, Object> m, Set<String> a, String l) {
        m.keySet().stream().filter(k -> !a.contains(k)).findFirst().ifPresent(k -> error(l, "unknown field '" + k + "'"));
    }

    private static void error(String l, String m) {
        throw new YamlConfigurationException(l + " " + m);
    }

    private static Yaml yaml() {
        LoaderOptions o = new LoaderOptions();
        o.setAllowDuplicateKeys(false);
        return new Yaml(new SafeConstructor(o));
    }
}
