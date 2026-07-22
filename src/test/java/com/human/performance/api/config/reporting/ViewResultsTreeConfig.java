package com.human.performance.api.config.reporting;

public record ViewResultsTreeConfig(int limit) {
    public ViewResultsTreeConfig {
        if (limit <= 0) throw new IllegalArgumentException("Results Tree limit must be positive");
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private int limit;

        private Builder() {
        }

        public Builder limit(int value) {
            limit = value;
            return this;
        }

        public ViewResultsTreeConfig build() {
            return new ViewResultsTreeConfig(limit);
        }
    }
}
