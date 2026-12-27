package io.github.logeshlodi.apiframework.designpatterns;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

import java.util.Map;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.framework.config.ConfigManager;
import io.github.logeshlodi.apiframework.framework.config.Environment;

/** Singleton + environment configuration (see docs/design-patterns.md, section 1). */
public class ConfigManagerTest {

    @Test(description = "Singleton: every caller gets the same instance")
    public void getInstanceAlwaysReturnsTheSameObject() {
        assertSame(ConfigManager.getInstance(), ConfigManager.getInstance());
    }

    @Test(description = "Without -Denv or ENV the suite targets the local fixture")
    public void defaultEnvironmentIsLocal() {
        assertEquals(ConfigManager.getInstance().environment(), Environment.LOCAL);
        assertEquals(ConfigManager.getInstance().get("auth.type"), "none");
    }

    @Test(description = "Each environment reads its own file")
    public void environmentFilesAreSeparate() {
        ConfigManager qa = ConfigManager.forEnvironment(Environment.QA, Map.of());
        ConfigManager stage = ConfigManager.forEnvironment(Environment.STAGE, Map.of());

        assertEquals(qa.get("base.url"), "https://qa.api.example.test");
        assertEquals(stage.get("base.url"), "https://stage.api.example.test");
        assertEquals(qa.get("auth.type"), "oauth2");
    }

    @Test(description = "Overrides win over the file; secrets are absent from non-local files")
    public void overridesAndMissingSecrets() {
        ConfigManager qa = ConfigManager.forEnvironment(Environment.QA, Map.of("base.url", "http://localhost:9999"));
        assertEquals(qa.get("base.url"), "http://localhost:9999");

        // The QA file holds no client secret: it must come from an environment variable or CI secret.
        IllegalStateException missing = expectThrows(IllegalStateException.class, () -> qa.get("auth.oauth.client-secret"));
        assertTrue(missing.getMessage().contains("environment variable"));
    }

    @Test(description = "A typo in the environment name fails fast with a clear message")
    public void unknownEnvironmentFailsFast() {
        IllegalArgumentException error = expectThrows(IllegalArgumentException.class, () -> Environment.from("prodd"));
        assertTrue(error.getMessage().contains("local, dev, qa, stage"));
        assertEquals(Environment.from("Qa"), Environment.QA);
    }
}
