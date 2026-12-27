package io.github.logeshlodi.apiframework.support;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Properties;

/**
 * Loads a non-secret environment profile from {@code src/test/resources/environments}.
 * A command-line {@code -Dapi.base.url=...} always takes precedence over the profile.
 *
 * <p>Second approach (from Logesh's laptop work): a small static helper with one
 * override rule. The framework way is {@code io.github.logeshlodi.apiframework.framework.config.ConfigManager}
 * with {@code config/*.properties}, which adds environment variables, a typed
 * {@code Environment} enum and a Singleton. Compare the two in
 * {@code docs/laptop-files.md}.
 */
public final class EnvironmentConfig {

    private EnvironmentConfig() {
    }

    /** Loads the profile chosen with {@code -Denv=...}; {@code local} by default. */
    public static Properties load() throws IOException {
        return load(System.getProperty("env", "local"));
    }

    /** Loads a named profile, for example {@code qa}. */
    public static Properties load(String environmentName) throws IOException {
        String environment = environmentName.trim().toLowerCase(Locale.ROOT);
        if (!environment.matches("[a-z0-9-]+")) {
            throw new IllegalArgumentException("Environment names may contain only lowercase letters, numbers and hyphens.");
        }

        String resourcePath = "environments/" + environment + ".properties";
        try (InputStream input = EnvironmentConfig.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (input == null) {
                throw new IllegalArgumentException("Unknown environment profile: " + environment);
            }
            Properties properties = new Properties();
            properties.load(input);
            return properties;
        }
    }

    /** The base URL: {@code -Dapi.base.url} wins over the profile. */
    public static String baseUrl(Properties environment) {
        return baseUrl(environment, System.getProperties());
    }

    /**
     * Same rule with the overrides passed in, so a test can check it without
     * changing JVM-wide system properties (which other classes see in a parallel run).
     */
    public static String baseUrl(Properties environment, Properties overrides) {
        return overrides.getProperty("api.base.url", environment.getProperty("api.base.url"));
    }
}
