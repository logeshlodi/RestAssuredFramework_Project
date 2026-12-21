package Org.Testing.TestCases;

import java.io.IOException;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import Org.Testing.TestResponseValidation.ResponseValidations;
import Org.Testing.TestSteps.HttpMethods;
import Org.Testing.TestUtilities.JsonResParsing;
import Org.Testing.TestUtilities.PropertiesFileLoad;
import io.restassured.response.Response;

/** TC1: GET the friend that TC2 created. */
public class TC1 {

    private static final Logger LOG = LoggerFactory.getLogger(TC1.class);

    public void testcase1() throws IOException {
        LOG.info("Executing Test Case 1 - GET");
        // Step 1: load Env.properties (base URL and URI keys).
        Properties properties = PropertiesFileLoad.load();
        // Step 2: create the HTTP helper with that configuration.
        HttpMethods http = new HttpMethods(properties);
        // Step 3: GET /friends/{id}, using the id that TC2 stored.
        Response response = http.getRequest(TC2.createdFriendId, "QA_URI1");
        // Step 4: validate the status code.
        ResponseValidations.validateStatusCode(200, response);
        // Step 5: read one field from the JSON body and validate it.
        String firstName = JsonResParsing.readValue(response, "firstName");
        LOG.info("firstName returned: {}", firstName);
        ResponseValidations.validateValue("Arshbir", firstName);
    }
}
