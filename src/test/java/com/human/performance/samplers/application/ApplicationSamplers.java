package com.human.performance.samplers.application;

import static us.abstracta.jmeter.javadsl.JmeterDsl.*;

import org.apache.http.entity.ContentType;
import us.abstracta.jmeter.javadsl.http.DslHttpSampler;

public final class ApplicationSamplers {
    private ApplicationSamplers() {
    }

    public static DslHttpSampler create() {
        return httpSampler("application-create", "/api/items")
                .post("{\"name\":\"example\"}", ContentType.APPLICATION_JSON);
    }

    public static DslHttpSampler get() {
        return httpSampler("application-get", "/api/items/1");
    }

    public static DslHttpSampler cleanupRequest() {
        return httpSampler("application-cleanup", "/api/items/1");
    }
}
