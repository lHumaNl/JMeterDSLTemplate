package com.human.performance.api.config.reporting;

import java.nio.file.Path;
import java.util.*;

public final class JtlWriterConfig {
    public enum SampleStatus {
        ALL,
        SUCCESS,
        ERROR
    }

    public enum Field {
        ELAPSED_TIME,
        RESPONSE_MESSAGE,
        SUCCESS,
        SENT_BYTE_COUNT,
        RESPONSE_FILENAME,
        ENCODING,
        IDLE_TIME,
        RESPONSE_HEADERS,
        ASSERTION_RESULTS,
        FIELD_NAMES,
        LABEL,
        THREAD_NAME,
        ASSERTION_FAILURE_MESSAGE,
        ACTIVE_THREAD_COUNTS,
        LATENCY,
        SAMPLE_AND_ERROR_COUNTS,
        REQUEST_HEADERS,
        RESPONSE_DATA,
        TIMESTAMP,
        RESPONSE_CODE,
        DATA_TYPE,
        RECEIVED_BYTE_COUNT,
        URL,
        CONNECT_TIME,
        HOSTNAME,
        SAMPLER_DATA,
        SUB_RESULTS
    }

    private final Path path;
    private final Boolean allFields;
    private final Boolean saveAsXml;
    private final SampleStatus sampleStatus;
    private final Map<Field, Boolean> fields;
    private final List<String> variables;

    private JtlWriterConfig(Builder builder) {
        if (builder.path == null || builder.path.toString().isBlank()) {
            throw new IllegalArgumentException("JTL path must not be blank");
        }
        path = builder.path;
        allFields = builder.allFields;
        saveAsXml = builder.saveAsXml;
        sampleStatus = builder.sampleStatus;
        fields = Collections.unmodifiableMap(new EnumMap<>(builder.fields));
        variables = List.copyOf(builder.variables);
    }

    public static JtlWriterConfig detailedXml(Path p) {
        return builder(p).allFields(true).saveAsXml(true).build();
    }

    public static JtlWriterConfig leanCsv(Path p) {
        return builder(p).allFields(false).saveAsXml(false).build();
    }

    public static Builder builder(Path path) {
        return new Builder(path);
    }

    public static Builder builder(JtlWriterConfig source) {
        return new Builder(source);
    }

    public Path path() {
        return path;
    }

    public Optional<Boolean> allFields() {
        return Optional.ofNullable(allFields);
    }

    public Optional<Boolean> saveAsXml() {
        return Optional.ofNullable(saveAsXml);
    }

    public SampleStatus sampleStatus() {
        return sampleStatus;
    }

    public Map<Field, Boolean> fields() {
        return fields;
    }

    public List<String> variables() {
        return variables;
    }

    public static final class Builder {
        private Path path;
        private Boolean allFields;
        private Boolean saveAsXml;
        private SampleStatus sampleStatus = SampleStatus.ALL;
        private final EnumMap<Field, Boolean> fields = new EnumMap<>(Field.class);
        private final List<String> variables = new ArrayList<>();

        private Builder(Path path) {
            this.path = path;
        }

        private Builder(JtlWriterConfig source) {
            path = source.path;
            allFields = source.allFields;
            saveAsXml = source.saveAsXml;
            sampleStatus = source.sampleStatus;
            fields.putAll(source.fields);
            variables.addAll(source.variables);
        }

        public Builder path(Path value) {
            path = value;
            return this;
        }

        public Builder allFields(boolean value) {
            allFields = value;
            return this;
        }

        public Builder saveAsXml(boolean value) {
            saveAsXml = value;
            return this;
        }

        public Builder logOnly(SampleStatus value) {
            sampleStatus = Objects.requireNonNull(value, "sampleStatus");
            return this;
        }

        public Builder field(Field field, boolean enabled) {
            fields.put(Objects.requireNonNull(field, "field"), enabled);
            return this;
        }

        public Builder variables(String... names) {
            for (String name : names) {
                if (name == null || name.isBlank()) {
                    throw new IllegalArgumentException("JTL variable name must not be blank");
                }
                variables.add(name);
            }
            return this;
        }

        public JtlWriterConfig build() {
            return new JtlWriterConfig(this);
        }
    }
}
