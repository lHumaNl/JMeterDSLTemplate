package com.human.performance.api.config;

import com.human.performance.api.config.http.*;
import com.human.performance.api.config.reporting.*;

import java.util.*;

public final class ConfigElements {
    private final HttpDefaultsConfig http;
    private final HeadersConfig headers;
    private final CookieManagerConfig cookies;
    private final CacheManagerConfig cache;
    private final JtlWriterConfig jtl;
    private final ViewResultsTreeConfig tree;
    private final InfluxBackendListenerConfig influx;

    private ConfigElements(Builder b) {
        http = b.http;
        headers = b.headers;
        cookies = b.cookies;
        cache = b.cache;
        jtl = b.jtl;
        tree = b.tree;
        influx = b.influx;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Optional<HttpDefaultsConfig> httpDefaults() {
        return Optional.ofNullable(http);
    }

    public Optional<HeadersConfig> headers() {
        return Optional.ofNullable(headers);
    }

    public Optional<CookieManagerConfig> cookieManager() {
        return Optional.ofNullable(cookies);
    }

    public Optional<CacheManagerConfig> cacheManager() {
        return Optional.ofNullable(cache);
    }

    public Optional<JtlWriterConfig> jtlWriter() {
        return Optional.ofNullable(jtl);
    }

    public Optional<ViewResultsTreeConfig> resultsTree() {
        return Optional.ofNullable(tree);
    }

    public Optional<InfluxBackendListenerConfig> influxBackend() {
        return Optional.ofNullable(influx);
    }

    public static final class Builder {
        private HttpDefaultsConfig http;
        private HeadersConfig headers;
        private CookieManagerConfig cookies;
        private CacheManagerConfig cache;
        private JtlWriterConfig jtl;
        private ViewResultsTreeConfig tree;
        private InfluxBackendListenerConfig influx;

        public Builder httpDefaults(HttpDefaultsConfig v) {
            http = Objects.requireNonNull(v);
            return this;
        }

        public Builder headers(HeadersConfig v) {
            headers = Objects.requireNonNull(v);
            return this;
        }

        public Builder cookieManager(CookieManagerConfig v) {
            cookies = Objects.requireNonNull(v);
            return this;
        }

        public Builder cacheManager(CacheManagerConfig v) {
            cache = Objects.requireNonNull(v);
            return this;
        }

        public Builder jtlWriter(JtlWriterConfig v) {
            jtl = Objects.requireNonNull(v);
            return this;
        }

        public Builder viewResultsTree(ViewResultsTreeConfig v) {
            tree = Objects.requireNonNull(v);
            return this;
        }

        public Builder influxBackend(InfluxBackendListenerConfig v) {
            influx = Objects.requireNonNull(v);
            return this;
        }

        public ConfigElements build() {
            return new ConfigElements(this);
        }
    }
}
