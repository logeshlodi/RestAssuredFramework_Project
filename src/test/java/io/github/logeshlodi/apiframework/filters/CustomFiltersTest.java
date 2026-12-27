package io.github.logeshlodi.apiframework.filters;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.unauthorized;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.List;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;

import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;

/**
 * Module 11a: writing your own Rest Assured filters, and keeping secrets out of logs.
 * (The filter chain itself is introduced in Module 10, CorrelationIdFilter.)
 */
public class CustomFiltersTest {

    private WireMockServer wireMock;

    @BeforeClass
    public void start() {
        wireMock = new WireMockServer(options().dynamicPort());
        wireMock.start();
        // Only "fresh-token" is accepted; anything else gets 401.
        wireMock.stubFor(WireMock.get(urlEqualTo("/accounts")).atPriority(1)
                .withHeader("Authorization", equalTo("Bearer fresh-token"))
                .willReturn(okJson("{\"accounts\":2}")));
        wireMock.stubFor(WireMock.get(urlEqualTo("/accounts")).atPriority(5).willReturn(unauthorized()));
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        wireMock.stop();
    }

    @Test(description = "Token refresh filter: 401 with an expired token -> new token -> one replay succeeds")
    public void refreshesExpiredTokenOnce() {
        wireMock.resetRequests(); // count only this test's calls
        Iterator<String> tokens = List.of("expired-token", "fresh-token").iterator();
        TokenRefreshFilter filter = new TokenRefreshFilter(tokens::next);

        given().baseUri(wireMock.baseUrl()).filter(filter)
        .when()
                .get("/accounts")
        .then()
                .statusCode(200);

        assertEquals(filter.refreshes(), 1);
        wireMock.verify(2, getRequestedFor(urlEqualTo("/accounts")));
    }

    @Test(description = "A wrong credential still fails: the filter replays only once")
    public void doesNotLoopOnBadCredentials() {
        wireMock.resetRequests();
        Iterator<String> tokens = List.of("wrong-1", "wrong-2").iterator();
        TokenRefreshFilter filter = new TokenRefreshFilter(tokens::next);
        given().baseUri(wireMock.baseUrl()).filter(filter)
        .when()
                .get("/accounts")
        .then()
                .statusCode(401);

        assertEquals(filter.refreshes(), 1);
        wireMock.verify(2, getRequestedFor(urlEqualTo("/accounts"))); // original + one replay, no loop
    }

    @Test(description = "Blacklisted headers are masked in Rest Assured's logs")
    public void sensitiveHeadersAreMaskedInLogs() {
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        PrintStream log = new PrintStream(captured, true, StandardCharsets.UTF_8);

        given().baseUri(wireMock.baseUrl())
                .config(RestAssuredConfig.config().logConfig(LogConfig.logConfig()
                        .defaultStream(log)                               // send logs to our stream (normally System.out)
                        .blacklistHeader("Authorization", "X-API-Key")))  // these values are replaced in every log
                .header("Authorization", "Bearer fresh-token")
                .header("X-API-Key", "super-secret-key")
                .log().headers()
        .when()
                .get("/accounts")
        .then()
                .statusCode(200);

        String output = captured.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("Authorization=[ BLACKLISTED ]") || output.contains("Authorization: [ BLACKLISTED ]"), output);
        assertFalse(output.contains("super-secret-key"), output);
        assertFalse(output.contains("fresh-token"), output);
    }
}
