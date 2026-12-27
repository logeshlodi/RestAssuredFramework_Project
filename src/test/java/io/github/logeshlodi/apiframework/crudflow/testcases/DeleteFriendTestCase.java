package io.github.logeshlodi.apiframework.crudflow.testcases;

import java.io.IOException;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.github.logeshlodi.apiframework.crudflow.validation.ResponseValidationUtils;
import io.github.logeshlodi.apiframework.crudflow.http.HttpMethodsClient;
import io.github.logeshlodi.apiframework.crudflow.utils.PropertiesFileUtils;
import io.restassured.response.Response;

/** TC3 in the original course: DELETE the friend, which also cleans up the test data. */
public class DeleteFriendTestCase {

    private static final Logger LOG = LoggerFactory.getLogger(DeleteFriendTestCase.class);

    public void run() throws IOException {
        LOG.info("Executing Test Case 3 - DELETE");
        // Step 1: load env.properties.
        Properties properties = PropertiesFileUtils.load();
        // Step 2: create the HTTP helper.
        HttpMethodsClient http = new HttpMethodsClient(properties);
        // Step 3: DELETE /friends/{id}.
        Response response = http.deleteRequest(CreateFriendTestCase.createdFriendId, "QA_URI1");
        // Step 4: validate the status code (some APIs return 204 No Content instead).
        ResponseValidationUtils.validateStatusCode(200, response);
        LOG.info("Friend {} deleted", CreateFriendTestCase.createdFriendId);
    }
}
