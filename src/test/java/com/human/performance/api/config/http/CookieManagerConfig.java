package com.human.performance.api.config.http;

import java.util.Objects;

public record CookieManagerConfig(boolean clearEachIteration, CookiePolicy policy) {
    public enum CookiePolicy {
        STANDARD,
        STANDARD_STRICT,
        BEST_MATCH,
        RFC2965,
        RFC2109,
        NETSCAPE
    }

    public CookieManagerConfig(boolean clearEachIteration) {
        this(clearEachIteration, CookiePolicy.STANDARD);
    }

    public CookieManagerConfig {
        policy = Objects.requireNonNull(policy, "policy");
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private boolean clearEachIteration;
        private CookiePolicy policy = CookiePolicy.STANDARD;

        private Builder() {
        }

        public Builder clearEachIteration(boolean value) {
            clearEachIteration = value;
            return this;
        }

        public Builder policy(CookiePolicy value) {
            policy = Objects.requireNonNull(value, "policy");
            return this;
        }

        public CookieManagerConfig build() {
            return new CookieManagerConfig(clearEachIteration, policy);
        }
    }
}
