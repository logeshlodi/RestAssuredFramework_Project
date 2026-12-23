package Org.Testing.Support;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Loads a non-secret environment profile from src/test/resources/environments.
 * A command-line api.base.url property always takes precedence over the profile.
 */
public final class EnvironmentConfig {

    private EnvironmentConfig() {
    }

    public static Properties load() throws IOException {
        String environment = System.getProperty("env", "local").trim().toLowerCase();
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

    public static String baseUrl(Properties environment) {
        return System.getProperty("api.base.url", environment.getProperty("api.base.url"));
    }
}
