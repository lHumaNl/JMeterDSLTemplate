package com.human.performance.api.config.reporting;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

public record InfluxBackendListenerConfig(String protocol, String host, String port, String endpoint, String database,
                                          String username, String password, String application, String measurement,
                                          String samplersRegex, List<Float> percentiles,
                                          Map<String, String> customTags) {
    public InfluxBackendListenerConfig {
        protocol = text(protocol, "protocol");
        host = text(host, "host");
        port = text(port, "port");
        endpoint = text(endpoint, "endpoint");
        application = text(application, "application");
        measurement = text(measurement, "measurement");
        samplersRegex = text(samplersRegex, "samplersRegex");
        Pattern.compile(samplersRegex);
        if ((username == null) != (password == null))
            throw new IllegalArgumentException("Influx auth requires username and password together");
        percentiles = List.copyOf(percentiles);
        if (percentiles.isEmpty() || percentiles.stream().anyMatch(v -> v == null || v <= 0 || v >= 100))
            throw new IllegalArgumentException("invalid percentiles");
        customTags = Collections.unmodifiableMap(new LinkedHashMap<>(customTags == null ? Map.of() : customTags));
    }

    public InfluxBackendListenerConfig(String protocol, String host, String port, String endpoint, String database, String username, String password, String application, String measurement, String samplersRegex, List<Float> percentiles) {
        this(protocol, host, port, endpoint, database, username, password, application, measurement, samplersRegex, percentiles, Map.of());
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Builder builder(InfluxBackendListenerConfig source) {
        return new Builder(source);
    }

    public String url() {
        String base = protocol + "://" + host + ":" + port + endpoint;
        List<String> q = new ArrayList<>();
        add(q, "db", database);
        add(q, "u", username);
        add(q, "p", password);
        return q.isEmpty() ? base : base + "?" + String.join("&", q);
    }

    private static void add(List<String> q, String k, String v) {
        if (v != null)
            q.add(k + "=" + (v.matches("^\\$\\{[^{}]+}$") ? v : URLEncoder.encode(v, StandardCharsets.UTF_8)));
    }

    private static String text(String v, String f) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException(f + " must not be blank");
        return v.trim();
    }

    public static final class Builder {
        private String protocol;
        private String host;
        private String port;
        private String endpoint;
        private String database;
        private String username;
        private String password;
        private String application;
        private String measurement;
        private String samplersRegex = ".*";
        private List<Float> percentiles = List.of(90F, 95F, 99F);
        private final Map<String, String> customTags = new LinkedHashMap<>();

        private Builder() {
        }

        private Builder(InfluxBackendListenerConfig source) {
            protocol = source.protocol();
            host = source.host();
            port = source.port();
            endpoint = source.endpoint();
            database = source.database();
            username = source.username();
            password = source.password();
            application = source.application();
            measurement = source.measurement();
            samplersRegex = source.samplersRegex();
            percentiles = source.percentiles();
            customTags.putAll(source.customTags());
        }

        public Builder protocol(String value) {
            protocol = value;
            return this;
        }

        public Builder host(String value) {
            host = value;
            return this;
        }

        public Builder port(String value) {
            port = value;
            return this;
        }

        public Builder port(int value) {
            return port(Integer.toString(value));
        }

        public Builder endpoint(String value) {
            endpoint = value;
            return this;
        }

        public Builder database(String value) {
            database = value;
            return this;
        }

        public Builder basicAuth(String username, String password) {
            this.username = username;
            this.password = password;
            return this;
        }

        public Builder application(String value) {
            application = value;
            return this;
        }

        public Builder measurement(String value) {
            measurement = value;
            return this;
        }

        public Builder samplersRegex(String value) {
            samplersRegex = value;
            return this;
        }

        public Builder percentiles(Float... values) {
            percentiles = List.of(values);
            return this;
        }

        public Builder percentiles(List<Float> values) {
            percentiles = List.copyOf(values);
            return this;
        }

        public Builder customTag(String name, String value) {
            customTags.put(text(name, "custom tag name"), text(value, "custom tag value"));
            return this;
        }

        public Builder customTags(Map<String, String> values) {
            customTags.clear();
            values.forEach(this::customTag);
            return this;
        }

        public InfluxBackendListenerConfig build() {
            return new InfluxBackendListenerConfig(protocol, host, port, endpoint, database,
                    username, password, application, measurement, samplersRegex, percentiles,
                    customTags);
        }
    }
}
