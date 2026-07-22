package com.human.performance.plans.application;

import static com.human.performance.threadgroups.application.ApplicationThreadGroups.*;

import com.human.performance.api.plans.TemplatePlanFactory;
import com.human.performance.config.application.ApplicationConfig;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.*;

@Tag("load")
@Tag("code")
class ApplicationCodeLoadTest {
    @Test
    void run() throws Exception {
        TemplatePlanFactory.builder()
                .variables(ApplicationConfig.variables())
                .configElements(ApplicationConfig.elements(Path.of("build/results/code/run.jtl")))
                .setupThreadGroups(List.of(prepare(1, 1)))
                .threadGroups(List.of(create(createDefaults()), reads(readsDefaults())))
                .teardownThreadGroups(List.of(cleanup(1, 1)))
                .build().run();
    }
}
