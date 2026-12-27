package io.github.logeshlodi.apiframework.crudflow.validation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;

import io.restassured.response.Response;

/**
 * Reusable assertions for the original CRUD flow.
 *
 * <p>TestNG's {@code Assert.assertEquals(actual, expected)} takes the ACTUAL value
 * first. The original code passed them the other way round, which produces
 * misleading failure messages ("expected [real value] but found [expected value]").
 * (JUnit's {@code assertEquals} is the opposite: expected first.)
 */
public final class ResponseValidationUtils {

    private static final Logger LOG = LoggerFactory.getLogger(ResponseValidationUtils.class);

    private ResponseValidationUtils() {
    }

    public static void validateStatusCode(int expectedStatusCode, Response response) {
        Assert.assertEquals(response.getStatusCode(), expectedStatusCode,
                "Unexpected status code. Body: " + response.asString());
        LOG.info("Response status {} validated", expectedStatusCode);
    }

    public static void validateValue(String expectedValue, String actualValue) {
        Assert.assertEquals(actualValue, expectedValue);
        LOG.info("Response value '{}' validated", actualValue);
    }
}
