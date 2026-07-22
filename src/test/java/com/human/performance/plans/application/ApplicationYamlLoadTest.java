package com.human.performance.plans.application;

import static com.human.performance.threadgroups.application.ApplicationThreadGroups.*;

import com.human.performance.api.plans.TemplatePlanFactory;
import com.human.performance.api.yaml.YamlTestConfig;
import com.human.performance.config.application.ApplicationConfig;

import java.nio.file.Path;
import java.util.*;

import org.junit.jupiter.api.*;

@Tag("load")
@Tag("yaml")
class ApplicationYamlLoadTest {
    @Test
    void run() throws Exception {
        Path manifest = Path.of(System.getProperty("load.config"));
        var yamlTestConfig = YamlTestConfig.load(manifest);
        var variables = yamlTestConfig.applyTo(ApplicationConfig.variables());
        var elements = yamlTestConfig.applyTo(ApplicationConfig.yamlElements(manifest));
        var setupThreadGroup = yamlTestConfig.setupThreadGroup("prepare-data", 1, 1);
        var teardownThreadGroup = yamlTestConfig.teardownThreadGroup("cleanup", 1, 1);
        yamlTestConfig.warnUnusedThreadGroups(Set.of("application-create", "application-read"), Set.of("prepare-data"), Set.of("cleanup"));

        TemplatePlanFactory.builder()
                .variables(variables)
                .configElements(elements)
                .setupThreadGroups(List.of(prepare(setupThreadGroup[0], setupThreadGroup[1])))
                .threadGroups(List.of(create(yamlTestConfig.threadGroup(createDefaults())), reads(yamlTestConfig.threadGroup(readsDefaults()))))
                .teardownThreadGroups(List.of(cleanup(teardownThreadGroup[0], teardownThreadGroup[1])))
                .build().run();
    }
}
