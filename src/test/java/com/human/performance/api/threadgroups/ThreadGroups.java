package com.human.performance.api.threadgroups;

import static us.abstracta.jmeter.javadsl.JmeterDsl.*;

import com.human.performance.api.workload.ThreadGroupSettings;

import java.time.Duration;
import java.util.List;

import us.abstracta.jmeter.javadsl.core.threadgroups.*;
import us.abstracta.jmeter.javadsl.core.threadgroups.BaseThreadGroup.ThreadGroupChild;
import us.abstracta.jmeter.javadsl.core.threadgroups.RpsThreadGroup.EventType;

public final class ThreadGroups {
    private ThreadGroups() {
    }

    public static DslThreadGroup closed(ThreadGroupSettings s, ThreadGroupChild... c) {
        var v = s.closed();
        DslDefaultThreadGroup g = threadGroup(name(s.name()));
        for (var x : v.stages()) {
            g.rampTo(x.users(), x.ramp());
            g.holdFor(x.hold());
        }
        return g.children(c);
    }

    public static DslThreadGroup rps(ThreadGroupSettings s, ThreadGroupChild... c) {
        var v = s.rps();
        return rate(s.name(), v.maxThreads(), v.stages(), EventType.REQUESTS, c);
    }

    public static DslThreadGroup arrivals(ThreadGroupSettings s, ThreadGroupChild... c) {
        var v = s.arrivals();
        return rate(s.name(), v.maxThreads(), v.stages(), EventType.ITERATIONS, c);
    }

    private static DslThreadGroup rate(String name, int max, List<ThreadGroupSettings.RateStage> stages, EventType e, ThreadGroupChild... c) {
        RpsThreadGroup g = rpsThreadGroup(name(name)).maxThreads(max).counting(e);
        g.rampTo(0, Duration.ZERO);
        for (var x : stages) {
            g.rampTo(x.target(), x.ramp());
            g.holdFor(x.hold());
        }
        return g.children(c);
    }

    public static DslDefaultThreadGroup iterations(ThreadGroupSettings s, ThreadGroupChild... c) {
        var v = s.iterations();
        return iterations(s.name(), v.threads(), v.iterations(), c);
    }

    public static DslDefaultThreadGroup iterations(String n, int t, int i, ThreadGroupChild... c) {
        counts(t, i);
        return threadGroup(name(n), t, i, c);
    }

    public static DslSetupThreadGroup setup(String n, int t, int i, ThreadGroupChild... c) {
        counts(t, i);
        return setupThreadGroup(name(n), c).threadCount(t).iterations(i);
    }

    public static DslTeardownThreadGroup teardown(String n, int t, int i, ThreadGroupChild... c) {
        counts(t, i);
        return teardownThreadGroup(name(n), c).threadCount(t).iterations(i);
    }

    private static String name(String n) {
        if (n == null || n.isBlank()) throw new IllegalArgumentException("thread group name must not be blank");
        return n.trim();
    }

    private static void counts(int t, int i) {
        if (t <= 0 || i <= 0) throw new IllegalArgumentException("threads and iterations must be positive");
    }
}
