package com.human.performance.internal.contract;

import static org.junit.jupiter.api.Assertions.*;
import static us.abstracta.jmeter.javadsl.JmeterDsl.*;

import com.human.performance.api.threadgroups.ThreadGroups;
import com.human.performance.api.workload.ThreadGroupSettings;

import java.nio.file.Path;
import java.time.Duration;
import java.util.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class WorkloadContractTest {
    @TempDir
    Path temp;

    @Test
    void supportsAllModelsAndStages() throws Exception {
        var closed = ThreadGroups.closed(ThreadGroupSettings.closed("closed", List.of(new ThreadGroupSettings.ClosedStage(1, Duration.ZERO, Duration.ofSeconds(1)), new ThreadGroupSettings.ClosedStage(2, Duration.ofMinutes(1), Duration.ofHours(1)))), dummySampler("c", "OK"));
        var rps = ThreadGroups.rps(ThreadGroupSettings.rps("rps", 10, List.of(new ThreadGroupSettings.RateStage(2, Duration.ofSeconds(1), Duration.ofSeconds(1)))), dummySampler("r", "OK"));
        var arrivals = ThreadGroups.arrivals(ThreadGroupSettings.arrivals("arrivals", 10, List.of(new ThreadGroupSettings.RateStage(3, Duration.ofSeconds(1), Duration.ofSeconds(1)))), dummySampler("a", "OK"));
        var fixed = ThreadGroups.iterations(ThreadGroupSettings.iterations("fixed", 2, 3), dummySampler("f", "OK"));
        String j = JmxSupport.save(testPlan(closed, rps, arrivals, fixed), temp);
        JmxSupport.order(j, "testname=\"closed\"", "testname=\"rps\"", "testname=\"arrivals\"", "testname=\"fixed\"");
        assertTrue(j.contains("UltimateThreadGroup"));
        assertTrue(j.contains("VariableThroughputTimer"));
        assertTrue(j.contains("TestAction"));
    }

    @Test
    void rejectsInvalidDirectConfiguration() {
        assertThrows(IllegalArgumentException.class, () -> ThreadGroups.rps(ThreadGroupSettings.arrivals("bad", 1, List.of(new ThreadGroupSettings.RateStage(1, Duration.ZERO, Duration.ofSeconds(1))))));
        assertThrows(IllegalArgumentException.class, () -> ThreadGroups.iterations("bad", 0, 1));
        assertThrows(IllegalArgumentException.class, () -> ThreadGroups.setup("bad", 1, 0));
        assertThrows(IllegalArgumentException.class, () -> ThreadGroups.teardown("bad", -1, 1));
    }
}
