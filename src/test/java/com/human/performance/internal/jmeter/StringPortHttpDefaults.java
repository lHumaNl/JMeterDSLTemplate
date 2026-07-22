package com.human.performance.internal.jmeter;

import us.abstracta.jmeter.javadsl.http.DslHttpDefaults;

public final class StringPortHttpDefaults extends DslHttpDefaults {
    public StringPortHttpDefaults port(String value) {
        this.port = value;
        return this;
    }
}
