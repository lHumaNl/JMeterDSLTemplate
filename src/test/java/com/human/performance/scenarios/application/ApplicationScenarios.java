package com.human.performance.scenarios.application;

import static com.human.performance.samplers.application.ApplicationSamplers.*;
import static us.abstracta.jmeter.javadsl.JmeterDsl.transaction;

import us.abstracta.jmeter.javadsl.core.controllers.DslTransactionController;

public final class ApplicationScenarios {
    private ApplicationScenarios() {
    }

    public static DslTransactionController createAndGet() {
        return transaction("create-and-get", create(), get());
    }
}
