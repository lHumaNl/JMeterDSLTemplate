package com.human.performance.internal.jmeter;

import static us.abstracta.jmeter.javadsl.JmeterDsl.*;

import com.human.performance.api.config.ConfigElements;
import com.human.performance.api.config.reporting.JtlWriterConfig;

import java.nio.file.*;
import java.util.*;

import us.abstracta.jmeter.javadsl.core.DslTestPlan.TestPlanChild;

public final class ListenerMapper {
    private ListenerMapper() {
    }

    public static List<TestPlanChild> listeners(ConfigElements jtlWriterConfig) {
        List<TestPlanChild> planChildList = new ArrayList<>();
        jtlWriterConfig.jtlWriter().ifPresent(path -> {
            if (Files.exists(path.path())) throw new IllegalStateException("JTL file already exists: " + path.path());
            try {
                Path parent = path.path().toAbsolutePath().getParent();
                if (parent != null) Files.createDirectories(parent);
            } catch (Exception e) {
                throw new IllegalStateException("Cannot create JTL directory", e);
            }
            var writer = jtlWriter(path.path().toString());
            path.saveAsXml().ifPresent(writer::saveAsXml);
            path.allFields().ifPresent(writer::withAllFields);
            if (path.sampleStatus() != JtlWriterConfig.SampleStatus.ALL) {
                writer.logOnly(us.abstracta.jmeter.javadsl.core.listeners.JtlWriter.SampleStatus
                        .valueOf(path.sampleStatus().name()));
            }
            path.fields().forEach((field, enabled) -> configureField(writer, field, enabled));
            if (!path.variables().isEmpty()) {
                writer.withVariables(path.variables().toArray(String[]::new));
            }
            planChildList.add(writer);
        });
        jtlWriterConfig.resultsTree().ifPresent(v -> planChildList.add(resultsTreeVisualizer().resultsLimit(v.limit())));
        jtlWriterConfig.influxBackend().ifPresent(v -> {
            float[] p = new float[v.percentiles().size()];
            for (int i = 0; i < p.length; i++) p[i] = v.percentiles().get(i);
            var l = influxDbListener(v.url())
                    .application(v.application())
                    .measurement(v.measurement())
                    .samplersRegex(v.samplersRegex())
                    .percentiles(p);
            v.customTags().forEach(l::tag);
            planChildList.add(l);
        });
        return planChildList;
    }

    private static void configureField(
            us.abstracta.jmeter.javadsl.core.listeners.JtlWriter writer,
            JtlWriterConfig.Field field,
            boolean enabled
    ) {
        switch (field) {
            case ELAPSED_TIME -> writer.withElapsedTime(enabled);
            case RESPONSE_MESSAGE -> writer.withResponseMessage(enabled);
            case SUCCESS -> writer.withSuccess(enabled);
            case SENT_BYTE_COUNT -> writer.withSentByteCount(enabled);
            case RESPONSE_FILENAME -> writer.withResponseFilename(enabled);
            case ENCODING -> writer.withEncoding(enabled);
            case IDLE_TIME -> writer.withIdleTime(enabled);
            case RESPONSE_HEADERS -> writer.withResponseHeaders(enabled);
            case ASSERTION_RESULTS -> writer.withAssertionResults(enabled);
            case FIELD_NAMES -> writer.withFieldNames(enabled);
            case LABEL -> writer.withLabel(enabled);
            case THREAD_NAME -> writer.withThreadName(enabled);
            case ASSERTION_FAILURE_MESSAGE -> writer.withAssertionFailureMessage(enabled);
            case ACTIVE_THREAD_COUNTS -> writer.withActiveThreadCounts(enabled);
            case LATENCY -> writer.withLatency(enabled);
            case SAMPLE_AND_ERROR_COUNTS -> writer.withSampleAndErrorCounts(enabled);
            case REQUEST_HEADERS -> writer.withRequestHeaders(enabled);
            case RESPONSE_DATA -> writer.withResponseData(enabled);
            case TIMESTAMP -> writer.withTimeStamp(enabled);
            case RESPONSE_CODE -> writer.withResponseCode(enabled);
            case DATA_TYPE -> writer.withDataType(enabled);
            case RECEIVED_BYTE_COUNT -> writer.withReceivedByteCount(enabled);
            case URL -> writer.withUrl(enabled);
            case CONNECT_TIME -> writer.withConnectTime(enabled);
            case HOSTNAME -> writer.withHostname(enabled);
            case SAMPLER_DATA -> writer.withSamplerData(enabled);
            case SUB_RESULTS -> writer.withSubResults(enabled);
        }
    }
}
