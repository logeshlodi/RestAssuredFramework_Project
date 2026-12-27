package io.github.logeshlodi.apiframework.crudflow.testcases;

import java.io.IOException;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.github.logeshlodi.apiframework.payloads.PojoBodyData;
import io.github.logeshlodi.apiframework.payloads.PojoSimpleUpdatedData;
import io.github.logeshlodi.apiframework.crudflow.validation.ResponseValidationUtils;
import io.github.logeshlodi.apiframework.crudflow.http.HttpMethodsClient;
import io.github.logeshlodi.apiframework.crudflow.utils.JsonResponseUtils;
import io.github.logeshlodi.apiframework.crudflow.utils.PropertiesFileUtils;
import io.restassured.response.Response;

/** TC4 in the original course: PUT (full replace) the friend with updated data. */
public class UpdateFriendTestCase {

    private static final Logger LOG = LoggerFactory.getLogger(UpdateFriendTestCase.class);

    public void run() throws IOException {
        LOG.info("Executing Test Case 4 - PUT");
        // Step 1: load env.properties.
        Properties properties = PropertiesFileUtils.load();
        // Step 2: build the updated body. PUT replaces the whole resource, so send every field.
        PojoBodyData body = PojoSimpleUpdatedData.getUpdatedBodyData();
        // Step 3: create the HTTP helper.
        HttpMethodsClient http = new HttpMethodsClient(properties);
        // Step 4: PUT /friends/{id}.
        Response response = http.putRequest(body, "QA_URI1", CreateFriendTestCase.createdFriendId);
        // Step 5: validate the status code and the updated field.
        ResponseValidationUtils.validateStatusCode(200, response);
        String lastName = JsonResponseUtils.readValue(response, "lastName");
        LOG.info("Updated lastName: {}", lastName);
        ResponseValidationUtils.validateValue("Singh Bhatti", lastName);
    }
}
