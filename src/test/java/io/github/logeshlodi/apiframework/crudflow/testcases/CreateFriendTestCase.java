package io.github.logeshlodi.apiframework.crudflow.testcases;

import java.io.IOException;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.github.logeshlodi.apiframework.payloads.PojoBodyData;
import io.github.logeshlodi.apiframework.payloads.PojoSimpleBody;
import io.github.logeshlodi.apiframework.crudflow.validation.ResponseValidationUtils;
import io.github.logeshlodi.apiframework.crudflow.http.HttpMethodsClient;
import io.github.logeshlodi.apiframework.crudflow.utils.JsonResponseUtils;
import io.github.logeshlodi.apiframework.crudflow.utils.PropertiesFileUtils;
import io.restassured.response.Response;

/** TC2 in the original course: POST a new friend and remember its id for the read (TC1), update (TC4) and delete (TC3) test cases. */
public class CreateFriendTestCase {

    private static final Logger LOG = LoggerFactory.getLogger(CreateFriendTestCase.class);

    /**
     * Shared state between ordered tests: simple, and how many real suites start.
     * Trade-off: the tests can no longer run alone or in parallel. Enterprise suites
     * usually create their own data per test (see AdvancedApiTest) instead.
     */
    static String createdFriendId;

    public void run() throws IOException {
        LOG.info("Executing Test Case 2 - POST");
        // Step 1: load env.properties.
        Properties properties = PropertiesFileUtils.load();
        // Step 2: create the HTTP helper.
        HttpMethodsClient http = new HttpMethodsClient(properties);
        // Step 3: build the request body from a POJO.
        PojoBodyData body = PojoSimpleBody.getBodyData();
        // Step 4: POST it and collect the response.
        Response response = http.postRequest(body, "QA_URI1");
        // Step 5: 201 Created is the correct status for a successful POST.
        ResponseValidationUtils.validateStatusCode(201, response);
        // Step 6: store the generated id for the next tests.
        createdFriendId = JsonResponseUtils.readValue(response, "id");
        LOG.info("Created friend id: {}", createdFriendId);
        // Step 7: validate the id.
        ResponseValidationUtils.validateValue("999", createdFriendId);
    }
}
