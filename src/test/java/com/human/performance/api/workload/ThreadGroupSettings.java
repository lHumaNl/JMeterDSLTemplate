package com.human.performance.api.workload;

import java.time.Duration;
import java.util.*;

public interface ThreadGroupSettings {
    String name();

    default ClosedSettings closed() {
        throw mismatch("CLOSED");
    }

    default RequestRateSettings rps() {
        throw mismatch("RPS");
    }

    default ArrivalSettings arrivals() {
        throw mismatch("ARRIVALS");
    }

    default IterationsSettings iterations() {
        throw mismatch("ITERATIONS");
    }

    static ThreadGroupSettings closed(String name, List<ClosedStage> stages) {
        return new Typed(name, new ClosedSettings(stages), null, null, null);
    }

    static ThreadGroupSettings rps(String name, int max, List<RateStage> stages) {
        return new Typed(name, null, new RequestRateSettings(max, stages), null, null);
    }

    static ThreadGroupSettings arrivals(String name, int max, List<RateStage> stages) {
        return new Typed(name, null, null, new ArrivalSettings(max, stages), null);
    }

    static ThreadGroupSettings iterations(String name, int threads, int iterations) {
        return new Typed(name, null, null, null, new IterationsSettings(threads, iterations));
    }

    record ClosedStage(int users, Duration ramp, Duration hold) {
        public ClosedStage {
            if (users <= 0) throw new IllegalArgumentException("users must be positive");
            durations(ramp, hold);
        }
    }

    record RateStage(double target, Duration ramp, Duration hold) {
        public RateStage {
            if (!Double.isFinite(target) || target <= 0) throw new IllegalArgumentException("target must be positive");
            durations(ramp, hold);
        }
    }

    record ClosedSettings(List<ClosedStage> stages) {
        public ClosedSettings {
            stages = validateStages(stages);
        }
    }

    record RequestRateSettings(int maxThreads, List<RateStage> stages) {
        public RequestRateSettings {
            if (maxThreads <= 0) throw new IllegalArgumentException("maxThreads must be positive");
            stages = validateStages(stages);
        }
    }

    record ArrivalSettings(int maxThreads, List<RateStage> stages) {
        public ArrivalSettings {
            if (maxThreads <= 0) throw new IllegalArgumentException("maxThreads must be positive");
            stages = validateStages(stages);
        }
    }

    record IterationsSettings(int threads, int iterations) {
        public IterationsSettings {
            if (threads <= 0 || iterations <= 0)
                throw new IllegalArgumentException("threads and iterations must be positive");
        }
    }

    private static void durations(Duration ramp, Duration hold) {
        if (ramp == null || ramp.isNegative()) throw new IllegalArgumentException("ramp must not be negative");
        if (hold == null || hold.isZero() || hold.isNegative())
            throw new IllegalArgumentException("hold must be positive");
    }

    private static <T> List<T> validateStages(List<T> values) {
        if (values == null || values.isEmpty() || values.stream().anyMatch(Objects::isNull))
            throw new IllegalArgumentException("stages must be non-empty");
        return List.copyOf(values);
    }

    private IllegalArgumentException mismatch(String expected) {
        return new IllegalArgumentException("thread group '" + name() + "' is not valid for " + expected);
    }

    final class Typed implements ThreadGroupSettings {
        private final String name;
        private final ClosedSettings closed;
        private final RequestRateSettings rps;
        private final ArrivalSettings arrivals;
        private final IterationsSettings iterations;

        private Typed(String n, ClosedSettings c, RequestRateSettings r, ArrivalSettings a, IterationsSettings i) {
            if (n == null || n.isBlank()) throw new IllegalArgumentException("name must not be blank");
            name = n;
            closed = c;
            rps = r;
            arrivals = a;
            iterations = i;
        }

        public String name() {
            return name;
        }

        public ClosedSettings closed() {
            if (closed == null) throw ThreadGroupSettings.super.mismatch("CLOSED");
            return closed;
        }

        public RequestRateSettings rps() {
            if (rps == null) throw ThreadGroupSettings.super.mismatch("RPS");
            return rps;
        }

        public ArrivalSettings arrivals() {
            if (arrivals == null) throw ThreadGroupSettings.super.mismatch("ARRIVALS");
            return arrivals;
        }

        public IterationsSettings iterations() {
            if (iterations == null) throw ThreadGroupSettings.super.mismatch("ITERATIONS");
            return iterations;
        }
    }
}
