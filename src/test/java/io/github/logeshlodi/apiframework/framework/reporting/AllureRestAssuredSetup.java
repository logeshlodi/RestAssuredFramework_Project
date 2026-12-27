package io.github.logeshlodi.apiframework.framework.reporting;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;

/**
 * Module 13: attaches every Rest Assured request and response to the Allure report.
 *
 * <p>A JUnit Platform {@link LauncherSessionListener} runs once, before any engine
 * (TestNG, Cucumber, Jupiter) starts, because it is registered in
 * {@code META-INF/services/org.junit.platform.launcher.LauncherSessionListener}.
 * That makes it the one place to add a global filter without touching any test.
 *
 * <p>Global Rest Assured state is shared by all threads, so it is set once here and
 * never changed by tests (see {@code Parallel/} for per-thread state).
 */
public class AllureRestAssuredSetup implements LauncherSessionListener {

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        // Allure 3 stores request and response together as one "HTTP exchange" attachment.
        RestAssured.filters(new AllureRestAssured().setAttachmentName("HTTP exchange"));
    }
}
