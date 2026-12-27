package io.github.logeshlodi.apiframework.resilience;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.emptyString;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;

import java.util.ArrayList;
import java.util.List;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

/**
 * Live twin of {@link ResiliencePatternsTest} for the two patterns a public API really offers:
 * pagination by "next" links (the Pokemon API) and conditional GET with ETags (JSONPlaceholder).
 *
 * <p>Added December 2026. The async-job, idempotency-key and 429 rate-limit lessons need a server
 * that changes its answer on cue, which no free public API does on demand, so they stay
 * WireMock-only in the local twin. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class ResiliencePatternsLiveTest {

    @Test(groups = "live", description = "Pagination: follow 'next' links until there are none, collecting every item")
    public void collectsAllPages() {
        List<String> all = new ArrayList<>();
        String next = PublicApis.POKEAPI + "/api/v2/pokemon-color?limit=4";
        int pages = 0;
        int expectedTotal = -1;
        while (next != null && pages < 10) { // the upper bound protects against a server that loops forever
            JsonPath page = given().when().get(next).then().statusCode(200).extract().jsonPath();
            all.addAll(page.getList("results.name", String.class));
            expectedTotal = page.getInt("count");
            next = page.getString("next");
            pages++;
        }
        assertEquals(all.size(), expectedTotal, all.toString());
        assertEquals(pages, (expectedTotal + 3) / 4, "4 items per page");
        assertEquals(all.get(0), "black");
    }

    @Test(groups = "live", description = "Conditional GET: send the ETag back as If-None-Match and get 304 Not Modified")
    public void etagGivesNotModified() {
        Response first = given().baseUri(PublicApis.JSON_PLACEHOLDER).when().get("/posts/1");
        String etag = first.getHeader("ETag");
        assertEquals(first.getStatusCode(), 200);
        assertNotNull(etag, "JSONPlaceholder sends an ETag");

        given().baseUri(PublicApis.JSON_PLACEHOLDER).header("If-None-Match", etag)
        .when()
                .get("/posts/1")
        .then()
                .statusCode(304)
                .body(emptyString());
    }
}
