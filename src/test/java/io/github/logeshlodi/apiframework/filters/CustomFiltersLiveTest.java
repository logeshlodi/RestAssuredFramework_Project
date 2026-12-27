package io.github.logeshlodi.apiframework.filters;

import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;

/**
 * Live twin of {@link CustomFiltersTest}: the token-refresh filter against a real OAuth server
 * (Duende's public demo) and header masking on a call to Postman Echo.
 *
 * <p>Added December 2026. The first token is a deliberately invalid one, so the demo API answers
 * 401 exactly as it would for an expired token; the filter then fetches a real token and replays
 * once. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class CustomFiltersLiveTest {

    @Test(groups = "live", description = "Token refresh filter: 401 with an expired token -> new token -> one replay succeeds")
    public void refreshesExpiredTokenOnce() {
        Iterator<Supplier<String>> tokens = List.<Supplier<String>>of(() -> "expired-token", PublicApis::duendeAccessToken).iterator();
        TokenRefreshFilter filter = new TokenRefreshFilter(() -> tokens.next().get());

        given().baseUri(PublicApis.DUENDE_DEMO).filter(filter)
        .when()
                .get("/api/test")
        .then()
                .statusCode(200);

        assertEquals(filter.refreshes(), 1);
    }

    @Test(groups = "live", description = "A wrong credential still fails: the filter replays only once")
    public void doesNotLoopOnBadCredentials() {
        Iterator<String> tokens = List.of("wrong-1", "wrong-2").iterator();
        TokenRefreshFilter filter = new TokenRefreshFilter(tokens::next);

        given().baseUri(PublicApis.DUENDE_DEMO).filter(filter)
        .when()
                .get("/api/test")
        .then()
                .statusCode(401);

        assertEquals(filter.refreshes(), 1); // original + one replay, no loop
    }

    @Test(groups = "live", description = "Blacklisted headers are masked in Rest Assured's logs")
    public void sensitiveHeadersAreMaskedInLogs() {
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        PrintStream log = new PrintStream(captured, true, StandardCharsets.UTF_8);

        given().baseUri(PublicApis.POSTMAN_ECHO)
                .config(RestAssuredConfig.config().logConfig(LogConfig.logConfig()
                        .defaultStream(log)                               // send logs to our stream (normally System.out)
                        .blacklistHeader("Authorization", "X-API-Key")))  // these values are replaced in every log
                .header("Authorization", "Bearer fresh-token")
                .header("X-API-Key", "super-secret-key")
                .log().headers()
        .when()
                .get("/headers")
        .then()
                .statusCode(200);

        String output = captured.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("Authorization=[ BLACKLISTED ]") || output.contains("Authorization: [ BLACKLISTED ]"), output);
        assertFalse(output.contains("super-secret-key"), output);
        assertFalse(output.contains("fresh-token"), output);
    }
}
