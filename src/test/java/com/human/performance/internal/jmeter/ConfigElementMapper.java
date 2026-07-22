package com.human.performance.internal.jmeter;

import static us.abstracta.jmeter.javadsl.JmeterDsl.*;

import com.human.performance.api.config.ConfigElements;

import java.util.*;

import us.abstracta.jmeter.javadsl.core.DslTestPlan.TestPlanChild;

public final class ConfigElementMapper {
    private ConfigElementMapper() {
    }

    public static List<TestPlanChild> globals(ConfigElements c) {
        List<TestPlanChild> planChildList = new ArrayList<>();
        c.httpDefaults().ifPresent(config -> {
            var defaults = new StringPortHttpDefaults();
            config.protocol().ifPresent(defaults::protocol);
            config.host().ifPresent(defaults::host);
            config.port().ifPresent(defaults::port);
            config.connectionTimeout().ifPresent(defaults::connectionTimeout);
            config.responseTimeout().ifPresent(defaults::responseTimeout);
            config.followRedirects().ifPresent(defaults::followRedirects);
            config.keepAlive().ifPresent(defaults::useKeepAlive);
            planChildList.add(defaults);
        });
        c.headers().ifPresent(v -> {
            var h = httpHeaders();
            v.values().forEach(h::header);
            planChildList.add(h);
        });
        c.cookieManager().ifPresent(v -> planChildList.add(httpCookies()
                .clearCookiesBetweenIterations(v.clearEachIteration())
                .cookiePolicy(us.abstracta.jmeter.javadsl.http.DslCookieManager.CookiePolicy
                        .valueOf(v.policy().name()))));
        c.cacheManager().ifPresent(v -> planChildList.add(httpCache()));
        return planChildList;
    }
}
