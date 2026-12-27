package io.github.logeshlodi.apiframework.designpatterns;

import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.util.List;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.framework.base.BaseApiTest;
import io.github.logeshlodi.apiframework.framework.client.Friend;
import io.github.logeshlodi.apiframework.framework.client.FriendsApiClient;
import io.github.logeshlodi.apiframework.framework.client.UserSummary;
import io.github.logeshlodi.apiframework.framework.client.UsersApiClient;
import io.github.logeshlodi.apiframework.framework.testdata.FriendMother;

/**
 * API client (Service Object) + Object Mother + Template Method base class
 * (docs/design-patterns.md, sections 4, 6 and 7).
 *
 * <p>Compare with the original CRUD flow (crudflow.testcases, TC1-TC4): no URLs, no specs and no JSON paths in the
 * test; each test is independent, so they can run in any order or in parallel.
 */
public class ApiClientPatternTest extends BaseApiTest {

    private FriendsApiClient friends;
    private UsersApiClient users;

    @Override
    protected void afterSetUp() {
        friends = new FriendsApiClient(spec);
        users = new UsersApiClient(spec);
    }

    @Test(description = "Create through the client, read back as a typed record")
    public void createAndReadFriend() {
        String id = friends.create(FriendMother.student())
                .then().statusCode(201).extract().path("id");

        Friend friend = friends.getFriend(id);

        assertEquals(friend.firstName(), "Arshbir");
        assertEquals(friend.lastName(), "Singh");
    }

    @Test(description = "PUT and PATCH through the client")
    public void updateFriend() {
        friends.update("999", FriendMother.updatedProfessional())
                .then().statusCode(200).body("lastName", equalTo("Singh Bhatti"));
        friends.patch("999", "{\"profession\":\"QA Engineer\"}")
                .then().statusCode(200).body("profession", equalTo("QA Engineer"));
    }

    @Test(description = "Negative case: the raw method exposes the error response")
    public void createWithoutFirstNameIsRejected() {
        friends.create(FriendMother.withoutFirstName())
                .then().statusCode(400).body("error", equalTo("firstName is required"));
    }

    @Test(description = "Delete through the client")
    public void deleteFriend() {
        friends.delete("999").then().statusCode(200).body("deleted", equalTo(true));
    }

    @Test(description = "Generic Page<UserSummary> mapped with TypeRef")
    public void listUsersAsTypedRecords() {
        assertEquals(users.usersPage().total(), 3);
        List<UserSummary> all = users.listUsers();

        assertEquals(all.size(), 3);
        assertTrue(all.stream().anyMatch(user -> user.name().equals("Grace Hopper") && !user.active()));
        assertEquals(all.stream().mapToInt(UserSummary::age).sum(), 151);
    }
}
