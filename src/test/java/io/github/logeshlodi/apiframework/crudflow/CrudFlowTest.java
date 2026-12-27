package io.github.logeshlodi.apiframework.crudflow;

import java.io.IOException;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.support.LearningApiFixture;
import io.github.logeshlodi.apiframework.crudflow.testcases.ReadFriendTestCase;
import io.github.logeshlodi.apiframework.crudflow.testcases.CreateFriendTestCase;
import io.github.logeshlodi.apiframework.crudflow.testcases.DeleteFriendTestCase;
import io.github.logeshlodi.apiframework.crudflow.testcases.UpdateFriendTestCase;

/**
 * Module 1: the original ordered CRUD flow (Create, Read, Update, Delete).
 *
 * <p>The TC numbers come from the original course material; the run order is
 * TC2 (POST) -> TC1 (GET) -> TC4 (PUT) -> TC3 (DELETE).
 *
 * <p>Two TestNG ordering tools are shown together:
 * <ul>
 *   <li>{@code priority} sets the order;</li>
 *   <li>{@code dependsOnMethods} skips the later steps when an earlier one fails,
 *       so one broken POST shows as 1 failure + 3 skips instead of 4 confusing failures.</li>
 * </ul>
 *
 * <p>To run this flow against a real server instead of the in-process fixture, see
 * "Run the CRUD flow against json-server" in the README.
 */
public class CrudFlowTest {

    private final LearningApiFixture apiFixture = new LearningApiFixture();
    private boolean usingLocalFixture;

    @BeforeClass(alwaysRun = true)
    public void startLocalApi() throws IOException {
        // Use the local fixture unless a real environment was supplied with -Dapi.base.url or API_BASE_URL.
        String externalUrl = System.getProperty("api.base.url", System.getenv("API_BASE_URL"));
        if (externalUrl == null || externalUrl.isBlank()) {
            apiFixture.start();
            System.setProperty("api.base.url", apiFixture.baseUrl());
            usingLocalFixture = true;
        }
    }

    @AfterClass(alwaysRun = true)
    public void stopLocalApi() {
        if (usingLocalFixture) {
            apiFixture.close();
            System.clearProperty("api.base.url");
        }
    }

    @Test(priority = 1, description = "TC2: POST creates a friend")
    public void createFriend() throws IOException {
        new CreateFriendTestCase().run();
    }

    @Test(priority = 2, dependsOnMethods = "createFriend", description = "TC1: GET reads the friend")
    public void readFriend() throws IOException {
        new ReadFriendTestCase().run();
    }

    @Test(priority = 3, dependsOnMethods = "createFriend", description = "TC4: PUT updates the friend")
    public void updateFriend() throws IOException {
        new UpdateFriendTestCase().run();
    }

    @Test(priority = 4, dependsOnMethods = { "readFriend", "updateFriend" }, description = "TC3: DELETE removes the friend")
    public void deleteFriend() throws IOException {
        new DeleteFriendTestCase().run();
    }
}
