package Org.Testing.TestCases;

import java.io.IOException;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import Org.Testing.Payloads.PojoBodyData;
import Org.Testing.Payloads.PojoSimpleBody;
import Org.Testing.TestResponseValidation.ResponseValidations;
import Org.Testing.TestSteps.HttpMethods;
import Org.Testing.TestUtilities.JsonResParsing;
import Org.Testing.TestUtilities.PropertiesFileLoad;
import io.restassured.response.Response;

/** TC2: POST a new friend and remember its id for TC1, TC4 and TC3. */
public class TC2 {

    private static final Logger LOG = LoggerFactory.getLogger(TC2.class);

    /**
     * Shared state between ordered tests: simple, and how many real suites start.
     * Trade-off: the tests can no longer run alone or in parallel. Enterprise suites
     * usually create their own data per test (see AdvancedApiTest) instead.
     */
    static String createdFriendId;

    public void testcase2() throws IOException {
        LOG.info("Executing Test Case 2 - POST");
        // Step 1: load Env.properties.
        Properties properties = PropertiesFileLoad.load();
        // Step 2: create the HTTP helper.
        HttpMethods http = new HttpMethods(properties);
        // Step 3: build the request body from a POJO.
        PojoBodyData body = PojoSimpleBody.getBodyData();
        // Step 4: POST it and collect the response.
        Response response = http.postRequest(body, "QA_URI1");
        // Step 5: 201 Created is the correct status for a successful POST.
        ResponseValidations.validateStatusCode(201, response);
        // Step 6: store the generated id for the next tests.
        createdFriendId = JsonResParsing.readValue(response, "id");
        LOG.info("Created friend id: {}", createdFriendId);
        // Step 7: validate the id.
        ResponseValidations.validateValue("999", createdFriendId);
    }
}
