package io.github.logeshlodi.apiframework.designpatterns;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.framework.auth.AuthStrategy;
import io.github.logeshlodi.apiframework.framework.auth.BasicAuth;
import io.github.logeshlodi.apiframework.framework.auth.BearerTokenAuth;
import io.github.logeshlodi.apiframework.framework.auth.NoAuth;
import io.github.logeshlodi.apiframework.framework.auth.OAuth2ClientCredentialsAuth;
import io.github.logeshlodi.apiframework.live.PublicApis;

/**
 * Live twin of {@link AuthStrategyTest}: the same Strategy classes authenticate against real
 * public APIs, and the test body stays the same for every scheme.
 *
 * <ul>
 *   <li>Basic: Postman Echo's /basic-auth with its documented demo login;</li>
 *   <li>Bearer: httpbin.org's /bearer, which accepts any token but rejects none;</li>
 *   <li>OAuth 2.0 client credentials: Duende's public demo server and its /api/test.</li>
 * </ul>
 * Added December 2026. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class AuthStrategyLiveTest {

    @DataProvider(name = "strategies")
    public Object[][] strategies() {
        return new Object[][] {
                { new BasicAuth(PublicApis.POSTMAN_ECHO_USER, PublicApis.POSTMAN_ECHO_PASSWORD), PublicApis.POSTMAN_ECHO, "/basic-auth" },
                { new BearerTokenAuth("demo-token"), PublicApis.HTTPBIN, "/bearer" },
                { new OAuth2ClientCredentialsAuth(PublicApis.DUENDE_DEMO + "/connect/token",
                        PublicApis.DUENDE_CLIENT_ID, PublicApis.duendeClientSecret()), PublicApis.DUENDE_DEMO, "/api/test" },
        };
    }

    @Test(groups = "live", dataProvider = "strategies", description = "Each strategy authenticates; the test never changes")
    public void eachStrategyAuthenticates(AuthStrategy auth, String baseUrl, String protectedPath) {
        auth.apply(given().baseUri(baseUrl))
        .when()
                .get(protectedPath)
        .then()
                .statusCode(200);
    }

    @Test(groups = "live", description = "Null Object strategy: no credentials, so protected endpoints answer 401")
    public void noAuthIsRejected() {
        new NoAuth().apply(given().baseUri(PublicApis.HTTPBIN)).when().get("/bearer").then().statusCode(401);
    }

    @Test(groups = "live", description = "A new strategy can be a lambda, because AuthStrategy has one method")
    public void lambdaStrategy() {
        AuthStrategy customHeader = request -> request.header("X-API-Key", "demo-api-key");
        // Postman Echo echoes the headers it received.
        customHeader.apply(given().baseUri(PublicApis.POSTMAN_ECHO)).when().get("/headers")
                .then().statusCode(200).body("headers.'x-api-key'", equalTo("demo-api-key"));
    }

    @Test(groups = "live", description = "OAuth token is cached and refreshed only near expiry")
    public void oauthTokenIsCachedUntilExpiry() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-27T10:00:00Z"));
        OAuth2ClientCredentialsAuth oauth = new OAuth2ClientCredentialsAuth(PublicApis.DUENDE_DEMO + "/connect/token",
                PublicApis.DUENDE_CLIENT_ID, PublicApis.duendeClientSecret(), clock);
        for (int call = 0; call < 3; call++) {
            oauth.apply(given().baseUri(PublicApis.DUENDE_DEMO)).when().get("/api/test").then().statusCode(200);
        }
        assertEquals(oauth.tokenRequests(), 1, "three calls, one token request");
        clock.advance(Duration.ofSeconds(3_590)); // the demo's tokens live 3600 s; refresh margin is 30 s
        oauth.apply(given().baseUri(PublicApis.DUENDE_DEMO)).when().get("/api/test").then().statusCode(200);
        assertEquals(oauth.tokenRequests(), 2, "token refreshed near expiry");
    }

    @Test(groups = "live", description = "Strategy names are safe to log: no secrets in them")
    public void namesHideSecrets() {
        String name = new BasicAuth(PublicApis.POSTMAN_ECHO_USER, PublicApis.POSTMAN_ECHO_PASSWORD).name();
        assertTrue(name.contains(PublicApis.POSTMAN_ECHO_USER) && !name.contains(PublicApis.POSTMAN_ECHO_PASSWORD), name);
    }

    /** A clock the test can move forward: time injected as a dependency. */
    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
