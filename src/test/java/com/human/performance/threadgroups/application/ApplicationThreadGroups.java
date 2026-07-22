package com.human.performance.threadgroups.application;

import static com.human.performance.samplers.application.ApplicationSamplers.*;
import static com.human.performance.scenarios.application.ApplicationScenarios.*;

import com.human.performance.api.threadgroups.ThreadGroups;
import com.human.performance.api.workload.ThreadGroupSettings;

import java.time.Duration;
import java.util.List;

import us.abstracta.jmeter.javadsl.core.threadgroups.*;

public final class ApplicationThreadGroups {
    private ApplicationThreadGroups() {
    }

    public static ThreadGroupSettings createDefaults() {
        return ThreadGroupSettings.arrivals("application-create", 20, List.of(new ThreadGroupSettings.RateStage(1, Duration.ofSeconds(1), Duration.ofSeconds(10))));
    }

    public static ThreadGroupSettings readsDefaults() {
        return ThreadGroupSettings.iterations("application-read", 1, 2);
    }

    public static DslThreadGroup create(ThreadGroupSettings s) {
        return ThreadGroups.arrivals(s, createAndGet());
    }

    public static DslThreadGroup reads(ThreadGroupSettings s) {
        return ThreadGroups.iterations(s, get());
    }

    public static DslSetupThreadGroup prepare(int t, int i) {
        return ThreadGroups.setup("prepare-data", t, i, com.human.performance.samplers.application.ApplicationSamplers.create());
    }

    public static DslTeardownThreadGroup cleanup(int t, int i) {
        return ThreadGroups.teardown("cleanup", t, i, cleanupRequest());
    }
}
