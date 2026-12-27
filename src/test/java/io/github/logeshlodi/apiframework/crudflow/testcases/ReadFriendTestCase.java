package io.github.logeshlodi.apiframework.crudflow.testcases;

import java.io.IOException;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.github.logeshlodi.apiframework.crudflow.validation.ResponseValidationUtils;
import io.github.logeshlodi.apiframework.crudflow.http.HttpMethodsClient;
import io.github.logeshlodi.apiframework.crudflow.utils.JsonResponseUtils;
import io.github.logeshlodi.apiframework.crudflow.utils.PropertiesFileUtils;
import io.restassured.response.Response;

/** TC1 in the original course: GET the friend that {@link CreateFriendTestCase} (TC2) created. */
public class ReadFriendTestCase {

    private static final Logger LOG = LoggerFactory.getLogger(ReadFriendTestCase.class);

    public void run() throws IOException {
        LOG.info("Executing Test Case 1 - GET");
        // Step 1: load env.properties (base URL and URI keys).
        Properties properties = PropertiesFileUtils.load();
        // Step 2: create the HTTP helper with that configuration.
        HttpMethodsClient http = new HttpMethodsClient(properties);
        // Step 3: GET /friends/{id}, using the id that CreateFriendTestCase stored.
        Response response = http.getRequest(CreateFriendTestCase.createdFriendId, "QA_URI1");
        // Step 4: validate the status code.
        ResponseValidationUtils.validateStatusCode(200, response);
        // Step 5: read one field from the JSON body and validate it.
        String firstName = JsonResponseUtils.readValue(response, "firstName");
        LOG.info("firstName returned: {}", firstName);
        ResponseValidationUtils.validateValue("Arshbir", firstName);
    }
}
