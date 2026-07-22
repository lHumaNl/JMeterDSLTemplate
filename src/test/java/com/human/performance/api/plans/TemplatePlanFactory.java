package com.human.performance.api.plans;

import static us.abstracta.jmeter.javadsl.JmeterDsl.*;

import com.human.performance.api.config.*;
import com.human.performance.internal.jmeter.*;

import java.util.*;

import us.abstracta.jmeter.javadsl.core.*;
import us.abstracta.jmeter.javadsl.core.DslTestPlan.TestPlanChild;
import us.abstracta.jmeter.javadsl.core.threadgroups.*;

public final class TemplatePlanFactory {
    private TemplatePlanFactory() {
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private VariablesConfig variables = new VariablesConfig(Map.of());
        private ConfigElements config;
        private List<DslSetupThreadGroup> setup = List.of();
        private List<DslThreadGroup> main = List.of();
        private List<DslTeardownThreadGroup> teardown = List.of();
        private boolean sequential;

        public Builder variables(VariablesConfig v) {
            variables = Objects.requireNonNull(v);
            return this;
        }

        public Builder configElements(ConfigElements v) {
            config = Objects.requireNonNull(v);
            return this;
        }

        public Builder setupThreadGroups(List<DslSetupThreadGroup> v) {
            setup = List.copyOf(v);
            return this;
        }

        public Builder threadGroups(List<? extends DslThreadGroup> v) {
            main = List.copyOf(v);
            return this;
        }

        public Builder teardownThreadGroups(List<DslTeardownThreadGroup> v) {
            teardown = List.copyOf(v);
            return this;
        }

        public Builder runThreadGroupsConsecutively(boolean v) {
            sequential = v;
            return this;
        }

        public DslTestPlan build() {
            List<TestPlanChild> c = new ArrayList<>();
            if (!variables.values().isEmpty()) {
                var vars = vars("User Defined Variables");
                variables.values().forEach(vars::set);
                c.add(vars);
            }
            if (config != null) c.addAll(ConfigElementMapper.globals(config));
            c.addAll(setup);
            c.addAll(main);
            c.addAll(teardown);
            if (config != null) c.addAll(ListenerMapper.listeners(config));
            return testPlan(c.toArray(TestPlanChild[]::new)).sequentialThreadGroups(sequential);
        }
    }
}
