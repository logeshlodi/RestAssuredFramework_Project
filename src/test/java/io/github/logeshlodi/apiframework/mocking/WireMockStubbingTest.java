package io.github.logeshlodi.apiframework.mocking;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.serviceUnavailable;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;

import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.stubbing.Scenario;

import io.github.logeshlodi.apiframework.support.RetryAnalyzer;
import io.restassured.http.ContentType;

/**
 * Module 7: API mocking with WireMock, the most common Java tool for it.
 *
 * <p>Why mock: test your client against responses that are hard to get from a real
 * service (errors, slowness, dropped connections), and test before the real API exists.
 * When not to: a mock only proves your test against your assumptions, so keep some
 * contract or live tests against the real service (see {@code io.github.logeshlodi.apiframework.live}).
 */
public class WireMockStubbingTest {

    private WireMockServer wireMock;

    @BeforeClass
    public void startWireMock() {
        wireMock = new WireMockServer(options().dynamicPort());
        wireMock.start();

        // A plain stub: GET /accounts/123 returns a JSON body.
        wireMock.stubFor(WireMock.get(urlEqualTo("/accounts/123"))
                .willReturn(okJson("{\"id\":\"123\",\"currency\":\"INR\",\"balance\":2500.75}")));

        // Request matching: only a POST with this exact JSON body gets 201.
        wireMock.stubFor(WireMock.post(urlEqualTo("/payments"))
                .withHeader("Content-Type", containing("application/json"))
                .withRequestBody(equalToJson("{\"amount\":100,\"currency\":\"INR\"}"))
                .willReturn(aResponse().withStatus(201).withHeader("Content-Type", "application/json")
                        .withBody("{\"status\":\"ACCEPTED\"}")));

        // A slow endpoint, for response-time checks.
        wireMock.stubFor(WireMock.get(urlEqualTo("/slow")).willReturn(okJson("{}").withFixedDelay(300)));

        // A broken connection, for client error handling.
        wireMock.stubFor(WireMock.get(urlEqualTo("/broken"))
                .willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));

        // A stateful scenario: the first call fails with 503, every later call succeeds.
        wireMock.stubFor(WireMock.get(urlEqualTo("/flaky")).inScenario("flaky service")
                .whenScenarioStateIs(Scenario.STARTED)
                .willReturn(serviceUnavailable())
                .willSetStateTo("recovered"));
        wireMock.stubFor(WireMock.get(urlEqualTo("/flaky")).inScenario("flaky service")
                .whenScenarioStateIs("recovered")
                .willReturn(okJson("{\"status\":\"UP\"}")));
    }

    @AfterClass(alwaysRun = true)
    public void stopWireMock() {
        if (wireMock != null) {
            wireMock.stop();
        }
    }

    @Test(description = "Stub a response and verify how many times it was called")
    public void stubAndVerify() {
        given().baseUri(wireMock.baseUrl()).accept(ContentType.JSON)
        .when()
                .get("/accounts/123")
        .then()
                .statusCode(200)
                .body("currency", equalTo("INR"))
                .body("balance", equalTo(2500.75f));

        wireMock.verify(1, getRequestedFor(urlPathEqualTo("/accounts/123"))
                .withHeader("Accept", containing("application/json")));
    }

    @Test(description = "Match on the request body; a wrong body gets WireMock's 404")
    public void matchRequestBody() {
        given().baseUri(wireMock.baseUrl()).contentType(ContentType.JSON).body("{\"amount\":100,\"currency\":\"INR\"}")
        .when()
                .post("/payments")
        .then()
                .statusCode(201)
                .body("status", equalTo("ACCEPTED"));

        given().baseUri(wireMock.baseUrl()).contentType(ContentType.JSON).body("{\"amount\":-1,\"currency\":\"INR\"}")
        .when()
                .post("/payments")
        .then()
                .statusCode(404);

        wireMock.verify(2, postRequestedFor(urlEqualTo("/payments")));
    }

    @Test(description = "Simulate a slow dependency")
    public void simulateLatency() {
        given().baseUri(wireMock.baseUrl())
        .when()
                .get("/slow")
        .then()
                .statusCode(200)
                .time(greaterThanOrEqualTo(300L));
    }

    @Test(description = "Simulate a dropped connection")
    public void simulateConnectionFault() {
        Assert.expectThrows(Exception.class, () -> given().baseUri(wireMock.baseUrl()).when().get("/broken"));
    }

    @Test(retryAnalyzer = RetryAnalyzer.class,
            description = "Retry: the first call gets 503, the TestNG retry gets 200")
    public void retryRecoversFromTransientFailure() {
        given().baseUri(wireMock.baseUrl())
        .when()
                .get("/flaky")
        .then()
                .statusCode(200)
                .body("status", equalTo("UP"));
    }
}
