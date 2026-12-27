package io.github.logeshlodi.apiframework.cucumber;

import java.io.IOException;

import io.github.logeshlodi.apiframework.support.LearningApiFixture;
import io.cucumber.java.AfterAll;
import io.cucumber.java.BeforeAll;

/** Starts the local API once for the whole Cucumber run. */
public final class LocalApiHooks {

    private static final LearningApiFixture API_FIXTURE = new LearningApiFixture();

    private LocalApiHooks() {
    }

    @BeforeAll
    public static void startLocalApi() throws IOException {
        API_FIXTURE.start();
    }

    @AfterAll
    public static void stopLocalApi() {
        API_FIXTURE.close();
    }

    static String baseUrl() {
        return API_FIXTURE.baseUrl();
    }
}
