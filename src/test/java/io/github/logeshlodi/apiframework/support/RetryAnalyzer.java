package io.github.logeshlodi.apiframework.support;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

/**
 * Re-runs a failed TestNG test up to {@value #MAX_RETRIES} more times.
 *
 * <p>Use it only for failures caused by the environment (a 503 from a shared test
 * server, a network blip). Retrying a real product bug hides it, so keep retries
 * few, log every one, and track flaky tests instead of letting retries pile up.
 * TestNG reports each failed attempt as "skipped" and the final attempt as pass/fail.
 */
public class RetryAnalyzer implements IRetryAnalyzer {

    private static final Logger LOG = LoggerFactory.getLogger(RetryAnalyzer.class);
    private static final int MAX_RETRIES = 2;

    private int attempts;

    @Override
    public boolean retry(ITestResult result) {
        if (attempts < MAX_RETRIES) {
            attempts++;
            Throwable cause = result.getThrowable();
            LOG.warn("Retrying {} (attempt {} of {}) after: {}", result.getName(), attempts, MAX_RETRIES,
                    cause == null ? "failure" : cause.getMessage());
            return true;
        }
        return false;
    }
}
