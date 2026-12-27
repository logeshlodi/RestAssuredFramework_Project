package io.github.logeshlodi.apiframework.assertions;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import io.github.logeshlodi.apiframework.support.LearningApiFixture;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

/**
 * Module 4: assertion styles and JSON path (GPath) queries.
 *
 * <ul>
 *   <li>Hamcrest matchers inside {@code then()}: readable, and Rest Assured reports
 *       every failing {@code body(...)} check together.</li>
 *   <li>Extract + TestNG asserts: when values feed later logic.</li>
 *   <li>{@link SoftAssert}: collect several failures, report them once at {@code assertAll()}.</li>
 *   <li>GPath: Groovy expressions such as {@code findAll}, {@code find}, {@code sum}, {@code max}.</li>
 * </ul>
 */
public class AssertionStylesTest {

    private final LearningApiFixture api = new LearningApiFixture();

    @BeforeClass
    public void start() throws IOException {
        api.start();
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        api.close();
    }

    @Test(description = "Hamcrest collection matchers on a JSON array")
    public void hamcrestCollectionMatchers() {
        given().baseUri(api.baseUrl())
        .when()
                .get("/users")
        .then()
                .statusCode(200)
                .body("data", hasSize(3))
                .body("data.name", hasItems("Ada Lovelace", "Grace Hopper"))
                .body("data.id", everyItem(notNullValue()))
                .body("data[0]", hasKey("roles"))
                .body("data[0].roles", hasItem("admin"))
                .body("total", greaterThan(0));
    }

    @Test(description = "GPath filters and aggregates: findAll, find, collect, sum, max")
    public void gpathQueries() {
        JsonPath json = given().baseUri(api.baseUrl()).when().get("/users").jsonPath();

        List<String> activeNames = json.getList("data.findAll { it.active }.name");
        String firstAdmin = json.getString("data.find { it.roles.contains('admin') }.name");
        int totalAge = json.getInt("data.age.sum()");
        String oldest = json.getString("data.max { it.age }.name");
        List<String> over30 = json.getList("data.findAll { it.age > 30 }.name");

        assertEquals(activeNames, List.of("Ada Lovelace", "Interview User"));
        assertEquals(firstAdmin, "Ada Lovelace");
        assertEquals(totalAge, 151);
        assertEquals(oldest, "Grace Hopper");
        assertEquals(over30, List.of("Ada Lovelace", "Grace Hopper"));
    }

    @Test(description = "JsonPath also parses plain JSON files, for example test data or saved responses")
    public void jsonPathOnALocalFile() throws IOException {
        try (InputStream file = getClass().getResourceAsStream("/testdata/lotto.json")) {
            JsonPath lotto = JsonPath.from(file);

            assertEquals(lotto.getInt("lotto.lottoId"), 5);
            List<Integer> winnerIds = lotto.getList("lotto.winners.winnerId");
            assertEquals(winnerIds, List.of(23, 54));
            // Winners whose ticket includes the number 23.
            List<Integer> withTwentyThree = lotto.getList("lotto.winners.findAll { it.numbers.contains(23) }.winnerId");
            assertEquals(withTwentyThree, List.of(23));
        }
    }

    @Test(description = "Soft assertions: every check runs, all failures are reported together")
    public void softAssertions() {
        Response response = given().baseUri(api.baseUrl()).when().get("/users/42");
        Map<String, Object> user = response.jsonPath().getMap("$");

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(response.getStatusCode(), 200, "status");
        softly.assertEquals(user.get("id"), "42", "id");
        softly.assertEquals(user.get("name"), "Interview User", "name");
        softly.assertTrue(response.getTime() < 2_000, "response time under 2 s");
        softly.assertAll(); // without this line soft assertions never fail the test
    }

    @Test(description = "Rest Assured hard assertions stop at the first failing then() step")
    public void hardAssertionWithExtraction() {
        String name = given().baseUri(api.baseUrl())
        .when()
                .get("/users/{id}", "1")
        .then()
                .statusCode(200)
                .body("name", equalTo("Ada Lovelace"))
                .extract().path("name");

        assertTrue(name.startsWith("Ada"));
    }
}
