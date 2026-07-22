package com.human.performance.api.config.http;

import java.util.*;

public record HeadersConfig(Map<String, String> values) {
    public HeadersConfig {
        Map<String, String> validated = new LinkedHashMap<>();
        values.forEach((name, value) -> {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("header name must not be blank");
            }
            if (value == null) {
                throw new IllegalArgumentException("header value must not be null");
            }
            validated.put(name, value);
        });
        values = Collections.unmodifiableMap(validated);
    }

    public static HeadersConfig of(Map<String, String> v) {
        return new HeadersConfig(v);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private final Map<String, String> values = new LinkedHashMap<>();

        private Builder() {
        }

        public Builder header(String name, String value) {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("header name must not be blank");
            }
            if (value == null) {
                throw new IllegalArgumentException("header value must not be null");
            }
            values.put(name, value);
            return this;
        }

        public Builder headers(Map<String, String> headers) {
            headers.forEach(this::header);
            return this;
        }

        public HeadersConfig build() {
            return new HeadersConfig(values);
        }
    }
}
