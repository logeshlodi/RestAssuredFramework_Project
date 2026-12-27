package io.github.logeshlodi.apiframework.crudflow.utils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Loads {@code env.properties} and resolves the API base URL.
 *
 * <p>Precedence (highest first), a common enterprise configuration pattern:
 * <ol>
 *   <li>JVM system property {@code -Dapi.base.url=...} (set by the test fixture or on the command line)</li>
 *   <li>Environment variable {@code API_BASE_URL} (CI pipelines, Docker)</li>
 *   <li>{@code API_BASE_URL} in {@code env.properties} (local default)</li>
 * </ol>
 * Secrets must never live in this file; read them from environment variables or a CI secret store.
 */
public final class PropertiesFileUtils {

    private static final String DEFAULT_FILE = "env.properties";

    private PropertiesFileUtils() {
    }

    public static Properties load() throws IOException {
        return load(DEFAULT_FILE);
    }

    public static Properties load(String path) throws IOException {
        Properties properties = new Properties();
        Path requestedPath = Path.of(path);
        Path configPath = Files.isRegularFile(requestedPath) ? requestedPath : Path.of(DEFAULT_FILE);

        try (InputStream inputStream = Files.newInputStream(configPath)) {
            properties.load(inputStream);
        }

        String fromEnvironment = System.getenv("API_BASE_URL");
        String fallback = fromEnvironment != null && !fromEnvironment.isBlank()
                ? fromEnvironment
                : properties.getProperty("API_BASE_URL", "http://localhost:3000");
        String baseUrl = System.getProperty("api.base.url", fallback).replaceAll("/+$", "");

        properties.setProperty("API_BASE_URL", baseUrl);
        properties.setProperty("QA_URI1", baseUrl + "/friends");
        return properties;
    }
}
