package com.human.performance.internal.validation;

public class YamlConfigurationException extends IllegalArgumentException {
    public YamlConfigurationException(String m) {
        super(m);
    }

    public YamlConfigurationException(String m, Throwable c) {
        super(m, c);
    }
}
