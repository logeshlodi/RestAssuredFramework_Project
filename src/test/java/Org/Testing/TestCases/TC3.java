package Org.Testing.TestCases;

import java.io.IOException;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import Org.Testing.TestResponseValidation.ResponseValidations;
import Org.Testing.TestSteps.HttpMethods;
import Org.Testing.TestUtilities.PropertiesFileLoad;
import io.restassured.response.Response;

/** TC3: DELETE the friend, which also cleans up the test data. */
public class TC3 {

    private static final Logger LOG = LoggerFactory.getLogger(TC3.class);

    public void testcase3() throws IOException {
        LOG.info("Executing Test Case 3 - DELETE");
        // Step 1: load Env.properties.
        Properties properties = PropertiesFileLoad.load();
        // Step 2: create the HTTP helper.
        HttpMethods http = new HttpMethods(properties);
        // Step 3: DELETE /friends/{id}.
        Response response = http.deleteRequest(TC2.createdFriendId, "QA_URI1");
        // Step 4: validate the status code (some APIs return 204 No Content instead).
        ResponseValidations.validateStatusCode(200, response);
        LOG.info("Friend {} deleted", TC2.createdFriendId);
    }
}
