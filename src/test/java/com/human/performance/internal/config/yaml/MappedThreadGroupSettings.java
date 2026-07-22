package com.human.performance.internal.config.yaml;

import com.human.performance.api.workload.ThreadGroupSettings;
import com.human.performance.internal.validation.YamlConfigurationException;

import java.time.Duration;
import java.util.*;
import java.util.regex.*;

final class MappedThreadGroupSettings implements ThreadGroupSettings {
    private static final Pattern D = Pattern.compile("^(0|[1-9]\\d*)([smh])$");
    private final String name, location;
    private final Map<String, Object> values;

    MappedThreadGroupSettings(String n, Map<String, Object> v, String l) {
        name = n;
        values = new LinkedHashMap<>(v);
        location = l;
    }

    public String name() {
        return name;
    }

    String location() {
        return location;
    }

    Map<String, Object> values() {
        return values;
    }

    MappedThreadGroupSettings merge(Map<String, Object> base) {
        Map<String, Object> m = new LinkedHashMap<>(base);
        m.putAll(values);
        return new MappedThreadGroupSettings(name, m, location);
    }

    public ClosedSettings closed() {
        exact(values, Set.of("stages"));
        List<ClosedStage> out = new ArrayList<>();
        for (var s : stages(Set.of("users", "ramp", "hold")))
            out.add(new ClosedStage(integer(s, "users"), duration(s, "ramp", true), duration(s, "hold", false)));
        return new ClosedSettings(out);
    }

    public RequestRateSettings rps() {
        exact(values, Set.of("maxThreads", "stages"));
        return new RequestRateSettings(integer(values, "maxThreads"), rates("requestsPerSecond"));
    }

    public ArrivalSettings arrivals() {
        exact(values, Set.of("maxThreads", "stages"));
        return new ArrivalSettings(integer(values, "maxThreads"), rates("iterationsPerSecond"));
    }

    public IterationsSettings iterations() {
        exact(values, Set.of("threads", "iterations"));
        return new IterationsSettings(integer(values, "threads"), integer(values, "iterations"));
    }

    private List<RateStage> rates(String f) {
        List<RateStage> out = new ArrayList<>();
        for (var s : stages(Set.of(f, "ramp", "hold")))
            out.add(new RateStage(decimal(s, f), duration(s, "ramp", true), duration(s, "hold", false)));
        return out;
    }

    private List<Map<String, Object>> stages(Set<String> fields) {
        Object raw = values.get("stages");
        if (!(raw instanceof List<?>)) fail("stages must be non-empty");
        List<?> list = (List<?>) raw;
        if (list.isEmpty()) fail("stages must be non-empty");
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object item : list) {
            if (!(item instanceof Map<?, ?>)) fail("stage must be mapping");
            Map<String, Object> m = new LinkedHashMap<>();
            ((Map<?, ?>) item).forEach((k, v) -> m.put(String.valueOf(k), v));
            exact(m, fields);
            out.add(m);
        }
        return out;
    }

    private void exact(Map<String, Object> m, Set<String> f) {
        if (!m.keySet().equals(f)) fail("requires exactly " + f + " but found " + m.keySet());
    }

    private int integer(Map<String, Object> m, String f) {
        Object v = m.get(f);
        if (!(v instanceof Number)) fail(f + " must be positive integer");
        Number n = (Number) v;
        if (n.doubleValue() != n.intValue() || n.intValue() <= 0) fail(f + " must be positive integer");
        return n.intValue();
    }

    private double decimal(Map<String, Object> m, String f) {
        Object v = m.get(f);
        if (!(v instanceof Number)) fail(f + " must be positive");
        double n = ((Number) v).doubleValue();
        if (!Double.isFinite(n) || n <= 0) fail(f + " must be positive");
        return n;
    }

    private Duration duration(Map<String, Object> m, String f, boolean zero) {
        Object v = m.get(f);
        if (!(v instanceof String)) fail(f + " must use s, m, or h");
        Matcher x = D.matcher((String) v);
        if (!x.matches()) fail(f + " must use s, m, or h");
        long n = Long.parseLong(x.group(1));
        if (!zero && n == 0) fail(f + " must be positive");
        return switch (x.group(2)) {
            case "s" -> Duration.ofSeconds(n);
            case "m" -> Duration.ofMinutes(n);
            default -> Duration.ofHours(n);
        };
    }

    private void fail(String m) {
        throw new YamlConfigurationException(location + " thread group '" + name + "' " + m);
    }
}
