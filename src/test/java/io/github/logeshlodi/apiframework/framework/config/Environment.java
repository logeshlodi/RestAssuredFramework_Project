package io.github.logeshlodi.apiframework.framework.config;

import java.util.Locale;

/**
 * The environments a suite can target. Selected with {@code -Denv=qa} or the {@code ENV}
 * environment variable; {@link #LOCAL} (the in-process fixture) is the default.
 */
public enum Environment {
    LOCAL, DEV, QA, STAGE;

    public static Environment from(String name) {
        if (name == null || name.isBlank()) {
            return LOCAL;
        }
        try {
            return valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown environment '" + name + "'. Use one of: local, dev, qa, stage", e);
        }
    }

    /** Classpath file holding this environment's settings, e.g. /config/qa.properties. */
    String resource() {
        return "/config/" + name().toLowerCase(Locale.ROOT) + ".properties";
    }
}
