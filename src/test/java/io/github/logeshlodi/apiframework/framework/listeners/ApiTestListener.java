package io.github.logeshlodi.apiframework.framework.listeners;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestListener;
import org.testng.ITestResult;

/**
 * <b>Observer</b>: TestNG notifies every registered listener when a test starts, passes,
 * fails or is skipped. Reporting, screenshots, metrics and Slack alerts are built this way,
 * without touching the tests themselves.
 *
 * <p>Registered with {@code @Listeners} on {@code BaseApiTest}. For a whole suite, list it
 * in suites/all-modules.xml or in META-INF/services/org.testng.ITestNGListener instead.
 */
public class ApiTestListener implements ITestListener {

    private static final Logger LOG = LoggerFactory.getLogger(ApiTestListener.class);

    @Override
    public void onTestStart(ITestResult result) {
        LOG.info("START {}", describe(result));
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        LOG.info("PASS  {} ({} ms)", describe(result), result.getEndMillis() - result.getStartMillis());
    }

    @Override
    public void onTestFailure(ITestResult result) {
        Throwable cause = result.getThrowable();
        LOG.error("FAIL  {}: {}", describe(result), cause == null ? "unknown" : cause.getMessage());
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        LOG.warn("SKIP  {}", describe(result));
    }

    private static String describe(ITestResult result) {
        return result.getTestClass().getRealClass().getSimpleName() + "." + result.getMethod().getMethodName();
    }
}
