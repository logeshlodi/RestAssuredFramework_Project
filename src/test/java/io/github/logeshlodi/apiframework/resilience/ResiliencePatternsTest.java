package io.github.logeshlodi.apiframework.resilience;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static io.restassured.RestAssured.given;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.emptyString;
import static org.testng.Assert.assertEquals;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.stubbing.Scenario;

import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

/**
 * Module 11b: behaviours real APIs have that simple CRUD examples skip:
 * pagination, asynchronous jobs, caching with ETags, idempotency keys and rate limits.
 * All are simulated with WireMock so they are deterministic.
 */
public class ResiliencePatternsTest {

    private WireMockServer wireMock;

    @BeforeClass
    public void start() {
        wireMock = new WireMockServer(options().dynamicPort());
        wireMock.start();

        // Pagination: three pages linked by "next"; the last page has next = null.
        wireMock.stubFor(WireMock.get(urlPathEqualTo("/transactions")).withQueryParam("page", equalTo("1"))
                .willReturn(okJson("{\"items\":[\"t1\",\"t2\"],\"next\":\"/transactions?page=2\"}")));
        wireMock.stubFor(WireMock.get(urlPathEqualTo("/transactions")).withQueryParam("page", equalTo("2"))
                .willReturn(okJson("{\"items\":[\"t3\",\"t4\"],\"next\":\"/transactions?page=3\"}")));
        wireMock.stubFor(WireMock.get(urlPathEqualTo("/transactions")).withQueryParam("page", equalTo("3"))
                .willReturn(okJson("{\"items\":[\"t5\"],\"next\":null}")));

        // Async job: POST returns 202 + Location; status is PENDING twice, then DONE.
        wireMock.stubFor(WireMock.post(urlEqualTo("/reports"))
                .willReturn(aResponse().withStatus(202).withHeader("Location", "/reports/77")));
        wireMock.stubFor(WireMock.get(urlEqualTo("/reports/77")).inScenario("report").whenScenarioStateIs(Scenario.STARTED)
                .willReturn(okJson("{\"status\":\"PENDING\"}")).willSetStateTo("pending-2"));
        wireMock.stubFor(WireMock.get(urlEqualTo("/reports/77")).inScenario("report").whenScenarioStateIs("pending-2")
                .willReturn(okJson("{\"status\":\"PENDING\"}")).willSetStateTo("done"));
        wireMock.stubFor(WireMock.get(urlEqualTo("/reports/77")).inScenario("report").whenScenarioStateIs("done")
                .willReturn(okJson("{\"status\":\"DONE\",\"url\":\"/files/report-77.csv\"}")));

        // ETag caching: a matching If-None-Match gets 304 with no body.
        wireMock.stubFor(WireMock.get(urlEqualTo("/catalog")).withHeader("If-None-Match", absent())
                .willReturn(okJson("{\"cards\":[\"VISA\",\"RUPAY\"]}").withHeader("ETag", "\"v42\"")));
        wireMock.stubFor(WireMock.get(urlEqualTo("/catalog")).withHeader("If-None-Match", equalTo("\"v42\""))
                .willReturn(aResponse().withStatus(304).withHeader("ETag", "\"v42\"")));

        // Idempotency: the first POST with a key creates (201), a replay with the same key returns the same payment (200).
        wireMock.stubFor(WireMock.post(urlEqualTo("/payments")).inScenario("idem").whenScenarioStateIs(Scenario.STARTED)
                .withHeader("Idempotency-Key", equalTo("order-1001"))
                .willReturn(aResponse().withStatus(201).withHeader("Content-Type", "application/json")
                        .withBody("{\"paymentId\":\"pay_1\",\"amount\":500}"))
                .willSetStateTo("created"));
        wireMock.stubFor(WireMock.post(urlEqualTo("/payments")).inScenario("idem").whenScenarioStateIs("created")
                .withHeader("Idempotency-Key", equalTo("order-1001"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                        .withHeader("Idempotent-Replayed", "true")
                        .withBody("{\"paymentId\":\"pay_1\",\"amount\":500}")));

        // Rate limit: first call 429 with Retry-After: 1, then 200.
        wireMock.stubFor(WireMock.get(urlEqualTo("/quotes")).inScenario("rate").whenScenarioStateIs(Scenario.STARTED)
                .willReturn(aResponse().withStatus(429).withHeader("Retry-After", "1")).willSetStateTo("ok"));
        wireMock.stubFor(WireMock.get(urlEqualTo("/quotes")).inScenario("rate").whenScenarioStateIs("ok")
                .willReturn(okJson("{\"rate\":83.2}")));
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        wireMock.stop();
    }

    @Test(description = "Pagination: follow 'next' links until there are none, collecting every item")
    public void collectsAllPages() {
        List<String> all = new ArrayList<>();
        String next = "/transactions?page=1";
        int pages = 0;
        while (next != null && pages < 10) { // the upper bound protects against a server that loops forever
            JsonPath page = given().baseUri(wireMock.baseUrl()).when().get(next).then().statusCode(200).extract().jsonPath();
            all.addAll(page.getList("items", String.class));
            next = page.getString("next");
            pages++;
        }
        assertEquals(all, List.of("t1", "t2", "t3", "t4", "t5"));
        assertEquals(pages, 3);
    }

    @Test(description = "Async job: 202 Accepted, then poll the Location with Awaitility until DONE")
    public void pollsAsyncJobUntilDone() {
        String location = given().baseUri(wireMock.baseUrl()).contentType(ContentType.JSON).body("{\"type\":\"daily\"}")
        .when()
                .post("/reports")
        .then()
                .statusCode(202)
                .extract().header("Location");

        // No Thread.sleep: Awaitility retries the check every 100 ms and fails after 5 s.
        await().atMost(Duration.ofSeconds(5)).pollInterval(Duration.ofMillis(100))
                .until(() -> given().baseUri(wireMock.baseUrl()).get(location).jsonPath().getString("status"), "DONE"::equals);

        assertEquals(given().baseUri(wireMock.baseUrl()).get(location).jsonPath().getString("url"), "/files/report-77.csv");
    }

    @Test(description = "Conditional GET: send the ETag back as If-None-Match and get 304 Not Modified")
    public void etagGivesNotModified() {
        Response first = given().baseUri(wireMock.baseUrl()).when().get("/catalog");
        String etag = first.getHeader("ETag");
        assertEquals(first.getStatusCode(), 200);

        given().baseUri(wireMock.baseUrl()).header("If-None-Match", etag)
        .when()
                .get("/catalog")
        .then()
                .statusCode(304)
                .body(emptyString());
    }

    @Test(description = "Idempotency key: retrying the same payment does not charge twice")
    public void idempotencyKeyPreventsDuplicates() {
        String body = "{\"amount\":500,\"currency\":\"INR\"}";
        String first = given().baseUri(wireMock.baseUrl()).contentType(ContentType.JSON).header("Idempotency-Key", "order-1001")
                .body(body).post("/payments").then().statusCode(201).extract().path("paymentId");
        Response replay = given().baseUri(wireMock.baseUrl()).contentType(ContentType.JSON).header("Idempotency-Key", "order-1001")
                .body(body).post("/payments");

        assertEquals(replay.getStatusCode(), 200);
        assertEquals(replay.jsonPath().getString("paymentId"), first, "same payment returned, not a new one");
        assertEquals(replay.getHeader("Idempotent-Replayed"), "true");
        wireMock.verify(2, postRequestedFor(urlEqualTo("/payments")));
    }

    @Test(description = "429 Too Many Requests: wait Retry-After seconds, then retry")
    public void backsOffOnRateLimit() throws InterruptedException {
        long start = System.nanoTime();
        Response response = new RetryAfterHandler(3, Duration.ofSeconds(2))
                .call(() -> given().baseUri(wireMock.baseUrl()).get("/quotes"));
        long waitedMs = (System.nanoTime() - start) / 1_000_000;

        assertEquals(response.getStatusCode(), 200);
        assertEquals(response.jsonPath().getDouble("rate"), 83.2);
        org.testng.Assert.assertTrue(waitedMs >= 1_000, "waited " + waitedMs + " ms");
    }
}
