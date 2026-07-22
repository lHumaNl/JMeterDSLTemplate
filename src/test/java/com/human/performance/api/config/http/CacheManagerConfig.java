package com.human.performance.api.config.http;

public record CacheManagerConfig() {
    public static CacheManagerConfig enabled() {
        return new CacheManagerConfig();
    }

    /**
     * @deprecated use {@link #enabled()} since this configuration has no optional fields.
     */
    @Deprecated
    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private Builder() {
        }

        public CacheManagerConfig build() {
            return new CacheManagerConfig();
        }
    }
}
