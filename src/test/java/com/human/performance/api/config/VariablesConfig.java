package com.human.performance.api.config;

import java.util.*;

public record VariablesConfig(Map<String, String> values) {
    public VariablesConfig {
        values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    public static VariablesConfig of(Map<String, String> v) {
        return new VariablesConfig(v);
    }
}
