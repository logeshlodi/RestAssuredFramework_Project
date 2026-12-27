package io.github.logeshlodi.apiframework.assertions;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.util.List;
import java.util.Map;

import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

/**
 * Live twin of {@link AssertionStylesTest}: Hamcrest matchers, GPath, soft and hard assertions
 * on JSONPlaceholder's ten fake users (https://jsonplaceholder.typicode.com/users).
 *
 * <p>Added December 2026 so the lesson also runs on a real public API. A real API returns a
 * plain JSON array, so the paths start at the root ({@code "name"}, {@code "[0]"}) instead of
 * the fixture's {@code "data"} wrapper. The local-file JsonPath example has no API call and
 * stays only in the local twin. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class AssertionStylesLiveTest {

    private static final String API = PublicApis.JSON_PLACEHOLDER;

    @Test(groups = "live", description = "Hamcrest collection matchers on a JSON array")
    public void hamcrestCollectionMatchers() {
        given().baseUri(API)
        .when()
                .get("/users")
        .then()
                .statusCode(200)
                .body("$", hasSize(10))
                .body("name", hasItems("Leanne Graham", "Clementina DuBuque"))
                .body("id", everyItem(notNullValue()))
                .body("[0]", hasKey("address"))
                .body("[0].address.geo", hasKey("lat"))
                .body("address.city", hasItem("Gwenborough"));
    }

    @Test(groups = "live", description = "GPath filters and aggregates: findAll, find, collect, sum, max")
    public void gpathQueries() {
        JsonPath users = given().baseUri(API).when().get("/users").jsonPath();

        String bret = users.getString("find { it.username == 'Bret' }.name");
        int idSum = users.getInt("collect { it.id }.sum()");
        String highestId = users.getString("max { it.id }.name");
        List<String> firstThree = users.getList("findAll { it.id <= 3 }.name");

        assertEquals(bret, "Leanne Graham");
        assertEquals(idSum, 55);
        assertEquals(highestId, "Clementina DuBuque");
        assertEquals(firstThree, List.of("Leanne Graham", "Ervin Howell", "Clementine Bauch"));

        JsonPath todos = given().baseUri(API).queryParam("userId", 1).when().get("/todos").jsonPath();
        List<Integer> done = todos.getList("findAll { it.completed }.id");
        List<Integer> open = todos.getList("findAll { !it.completed }.id");
        assertEquals(done.size() + open.size(), 20, "user 1 has 20 todos");
        assertTrue(todos.getList("userId").stream().allMatch(id -> Integer.valueOf(1).equals(id)));
    }

    @Test(groups = "live", description = "Soft assertions: every check runs, all failures are reported together")
    public void softAssertions() {
        Response response = given().baseUri(API).when().get("/users/1");
        Map<String, Object> user = response.jsonPath().getMap("$");

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(response.getStatusCode(), 200, "status");
        softly.assertEquals(user.get("id"), 1, "id");
        softly.assertEquals(user.get("name"), "Leanne Graham", "name");
        softly.assertTrue(response.getTime() < 10_000, "response time under 10 s (a public API over the internet)");
        softly.assertAll(); // without this line soft assertions never fail the test
    }

    @Test(groups = "live", description = "Rest Assured hard assertions stop at the first failing then() step")
    public void hardAssertionWithExtraction() {
        String name = given().baseUri(API)
        .when()
                .get("/users/{id}", 1)
        .then()
                .statusCode(200)
                .body("name", equalTo("Leanne Graham"))
                .extract().path("name");

        assertTrue(name.startsWith("Leanne"));
    }
}
