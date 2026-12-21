package Org.Testing.TestCases;

import java.io.IOException;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import Org.Testing.Payloads.PojoBodyData;
import Org.Testing.Payloads.PojoSimpleUpdatedData;
import Org.Testing.TestResponseValidation.ResponseValidations;
import Org.Testing.TestSteps.HttpMethods;
import Org.Testing.TestUtilities.JsonResParsing;
import Org.Testing.TestUtilities.PropertiesFileLoad;
import io.restassured.response.Response;

/** TC4: PUT (full replace) the friend with updated data. */
public class TC4 {

    private static final Logger LOG = LoggerFactory.getLogger(TC4.class);

    public void testcase4() throws IOException {
        LOG.info("Executing Test Case 4 - PUT");
        // Step 1: load Env.properties.
        Properties properties = PropertiesFileLoad.load();
        // Step 2: build the updated body. PUT replaces the whole resource, so send every field.
        PojoBodyData body = PojoSimpleUpdatedData.getUpdatedBodyData();
        // Step 3: create the HTTP helper.
        HttpMethods http = new HttpMethods(properties);
        // Step 4: PUT /friends/{id}.
        Response response = http.putRequest(body, "QA_URI1", TC2.createdFriendId);
        // Step 5: validate the status code and the updated field.
        ResponseValidations.validateStatusCode(200, response);
        String lastName = JsonResParsing.readValue(response, "lastName");
        LOG.info("Updated lastName: {}", lastName);
        ResponseValidations.validateValue("Singh Bhatti", lastName);
    }
}
