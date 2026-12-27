package io.github.logeshlodi.apiframework.framework.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

/**
 * <b>Singleton</b> configuration manager.
 *
 * <p>Why a Singleton here: configuration is read-only after loading, needed everywhere,
 * and should be read from disk once. The "initialization-on-demand holder" idiom below
 * gives lazy, thread-safe creation with no locking: the JVM loads {@code Holder} (and
 * runs its initializer exactly once) the first time {@link #getInstance()} is called.
 *
 * <p>Lookup order for a key such as {@code base.url} (highest first):
 * <ol>
 *   <li>JVM system property {@code -Dbase.url=...}</li>
 *   <li>environment variable {@code BASE_URL} (dots and dashes become underscores, upper case)</li>
 *   <li>the environment file, e.g. {@code config/qa.properties}</li>
 * </ol>
 *
 * <p>When NOT to use a Singleton: for anything with mutable state, or anything tests
 * need to replace. Singletons are global state, which makes tests order-dependent.
 * That is why {@link #forEnvironment(Environment, Map)} also exists: tests build their
 * own instance instead of touching the shared one.
 */
public final class ConfigManager {

    private final Environment environment;
    private final Properties fileProperties;
    private final Map<String, String> overrides;

    private ConfigManager(Environment environment, Map<String, String> overrides) {
        this.environment = environment;
        this.overrides = Map.copyOf(overrides);
        this.fileProperties = load(environment);
    }

    private static final class Holder {
        private static final ConfigManager INSTANCE = new ConfigManager(
                Environment.from(System.getProperty("env", System.getenv("ENV"))), Map.of());
    }

    /** The shared instance for the environment chosen with -Denv / ENV. */
    public static ConfigManager getInstance() {
        return Holder.INSTANCE;
    }

    /** A separate, non-shared instance; overrides win over everything else. Meant for tests. */
    public static ConfigManager forEnvironment(Environment environment, Map<String, String> overrides) {
        return new ConfigManager(environment, overrides);
    }

    public Environment environment() {
        return environment;
    }

    public Optional<String> find(String key) {
        String value = overrides.get(key);
        if (value == null) {
            value = System.getProperty(key);
        }
        if (value == null) {
            value = System.getenv(key.replace('.', '_').replace('-', '_').toUpperCase(Locale.ROOT));
        }
        if (value == null) {
            value = fileProperties.getProperty(key);
        }
        return Optional.ofNullable(value).map(String::trim).filter(trimmed -> !trimmed.isEmpty());
    }

    public String get(String key) {
        return find(key).orElseThrow(() -> new IllegalStateException(
                "Missing configuration '" + key + "' for environment " + environment
                        + ". Set it in " + environment.resource() + ", as -D" + key + "=..., or as an environment variable."));
    }

    public String get(String key, String defaultValue) {
        return find(key).orElse(defaultValue);
    }

    public int getInt(String key, int defaultValue) {
        return find(key).map(Integer::parseInt).orElse(defaultValue);
    }

    private static Properties load(Environment environment) {
        Properties properties = new Properties();
        try (InputStream in = ConfigManager.class.getResourceAsStream(environment.resource())) {
            if (in == null) {
                throw new IllegalStateException("Config file not found on the classpath: " + environment.resource());
            }
            properties.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return properties;
    }
}
