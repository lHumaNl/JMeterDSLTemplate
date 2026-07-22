package com.human.performance.api.config.http;

import java.time.Duration;
import java.util.Optional;

public final class HttpDefaultsConfig {
    private final String protocol, host, port;
    private final Duration connectionTimeout, responseTimeout;
    private final Boolean followRedirects, keepAlive;

    public HttpDefaultsConfig(String protocol, String host, String port, Duration connectionTimeout,
                              Duration responseTimeout, boolean followRedirects, boolean keepAlive) {
        this(builder().protocol(protocol).host(host).port(port).connectionTimeout(connectionTimeout)
                .responseTimeout(responseTimeout).followRedirects(followRedirects).keepAlive(keepAlive));
    }

    public HttpDefaultsConfig(String protocol, String host, int port, Duration connectionTimeout,
                              Duration responseTimeout, boolean followRedirects, boolean keepAlive) {
        this(protocol, host, Integer.toString(port), connectionTimeout, responseTimeout,
                followRedirects, keepAlive);
    }

    private HttpDefaultsConfig(Builder b) {
        protocol = b.protocol;
        host = b.host;
        port = b.port;
        connectionTimeout = b.connectionTimeout;
        responseTimeout = b.responseTimeout;
        followRedirects = b.followRedirects;
        keepAlive = b.keepAlive;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Optional<String> protocol() {
        return Optional.ofNullable(protocol);
    }

    public Optional<String> host() {
        return Optional.ofNullable(host);
    }

    public Optional<String> port() {
        return Optional.ofNullable(port);
    }

    public Optional<Duration> connectionTimeout() {
        return Optional.ofNullable(connectionTimeout);
    }

    public Optional<Duration> responseTimeout() {
        return Optional.ofNullable(responseTimeout);
    }

    public Optional<Boolean> followRedirects() {
        return Optional.ofNullable(followRedirects);
    }

    public Optional<Boolean> keepAlive() {
        return Optional.ofNullable(keepAlive);
    }

    public static final class Builder {
        private String protocol, host, port;
        private Duration connectionTimeout, responseTimeout;
        private Boolean followRedirects, keepAlive;

        public Builder protocol(String v) {
            protocol = text(v, "protocol");
            return this;
        }

        public Builder host(String v) {
            host = text(v, "host");
            return this;
        }

        public Builder port(int v) {
            return port(Integer.toString(v));
        }

        public Builder port(String v) {
            v = text(v, "port");
            if (v.matches("\\d+")) {
                long n;
                try {
                    n = Long.parseLong(v);
                } catch (NumberFormatException e) {
                    n = 0;
                }
                if (n < 1 || n > 65535) throw new IllegalArgumentException("port must be between 1 and 65535");
            } else if (!v.matches("^\\$\\{[^{}]+}$"))
                throw new IllegalArgumentException("port must be a literal 1..65535 or JMeter expression");
            port = v;
            return this;
        }

        public Builder connectionTimeout(Duration v) {
            connectionTimeout = positive(v, "connectionTimeout");
            return this;
        }

        public Builder responseTimeout(Duration v) {
            responseTimeout = positive(v, "responseTimeout");
            return this;
        }

        public Builder followRedirects(boolean v) {
            followRedirects = v;
            return this;
        }

        public Builder keepAlive(boolean v) {
            keepAlive = v;
            return this;
        }

        public HttpDefaultsConfig build() {
            return new HttpDefaultsConfig(this);
        }

        private static String text(String v, String f) {
            if (v == null || v.isBlank()) throw new IllegalArgumentException(f + " must not be blank");
            return v.trim();
        }

        private static Duration positive(Duration v, String f) {
            if (v == null || v.isZero() || v.isNegative()) throw new IllegalArgumentException(f + " must be positive");
            return v;
        }
    }
}
