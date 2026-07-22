package com.human.performance.internal.contract;

import java.nio.file.*;

import us.abstracta.jmeter.javadsl.core.DslTestPlan;

final class JmxSupport {
    static String save(DslTestPlan p, Path d) throws Exception {
        Files.createDirectories(d);
        Path f = d.resolve("plan.jmx");
        p.saveAsJmx(f.toString());
        return Files.readString(f);
    }

    static void order(String text, String... values) {
        int previous = -1;
        for (String v : values) {
            int current = text.indexOf(v);
            if (current <= previous) throw new AssertionError(v + " out of order");
            previous = current;
        }
    }
}
