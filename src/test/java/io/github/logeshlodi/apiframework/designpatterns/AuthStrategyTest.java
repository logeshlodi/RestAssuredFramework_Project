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
import java.util.Map;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.framework.auth.AuthStrategy;
import io.github.logeshlodi.apiframework.framework.auth.AuthStrategyFactory;
import io.github.logeshlodi.apiframework.framework.auth.NoAuth;
import io.github.logeshlodi.apiframework.framework.auth.OAuth2ClientCredentialsAuth;
import io.github.logeshlodi.apiframework.framework.base.BaseApiTest;
import io.github.logeshlodi.apiframework.framework.config.ConfigManager;
import io.github.logeshlodi.apiframework.framework.config.Environment;
import io.github.logeshlodi.apiframework.support.LearningApiFixture;

/**
 * Strategy + Factory (docs/design-patterns.md, sections 2 and 3): the SAME test body
 * runs with every auth scheme; only the {@code auth.type} setting changes.
 */
public class AuthStrategyTest extends BaseApiTest {

    @DataProvider(name = "authTypes")
    public Object[][] authTypes() {
        return new Object[][] {
                { "basic", "/secure/basic" },
                { "bearer", "/secure/bearer" },
                { "api-key", "/secure/api-key" },
                { "oauth2", "/secure/oauth" },
        };
    }

    @Test(dataProvider = "authTypes", description = "Factory picks the strategy from config; the test never changes")
    public void eachStrategyAuthenticates(String authType, String protectedPath) {
        ConfigManager localWithAuth = ConfigManager.forEnvironment(Environment.LOCAL, Map.of("auth.type", authType));
        AuthStrategy auth = AuthStrategyFactory.fromConfig(localWithAuth, baseUrl);

        auth.apply(given().spec(spec))
        .when()
                .get(protectedPath)
        .then()
                .statusCode(200);
    }

    @Test(description = "Null Object strategy: no credentials, so protected endpoints answer 401")
    public void noAuthIsRejected() {
        new NoAuth().apply(given().spec(spec)).when().get("/secure/bearer").then().statusCode(401);
    }

    @Test(description = "A new strategy can be a lambda, because AuthStrategy has one method")
    public void lambdaStrategy() {
        AuthStrategy customHeader = request -> request.header("X-API-Key", "demo-api-key");
        customHeader.apply(given().spec(spec)).when().get("/secure/api-key")
                .then().statusCode(200).body("scheme", equalTo("api-key"));
    }

    @Test(description = "OAuth token is cached and refreshed only near expiry")
    public void oauthTokenIsCachedUntilExpiry() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-21T10:00:00Z"));
        OAuth2ClientCredentialsAuth oauth = new OAuth2ClientCredentialsAuth(baseUrl + "/oauth/token",
                LearningApiFixture.OAUTH_CLIENT_ID, LearningApiFixture.OAUTH_CLIENT_SECRET, clock);

        for (int call = 0; call < 3; call++) {
            oauth.apply(given().spec(spec)).when().get("/secure/oauth").then().statusCode(200);
        }
        assertEquals(oauth.tokenRequests(), 1, "three calls, one token request");

        clock.advance(Duration.ofSeconds(3_590)); // fixture tokens live 3600 s; refresh margin is 30 s
        oauth.apply(given().spec(spec)).when().get("/secure/oauth").then().statusCode(200);
        assertEquals(oauth.tokenRequests(), 2, "token refreshed near expiry");
    }

    @Test(description = "Strategy names are safe to log: no secrets in them")
    public void namesHideSecrets() {
        ConfigManager basic = ConfigManager.forEnvironment(Environment.LOCAL, Map.of("auth.type", "basic"));
        String name = AuthStrategyFactory.fromConfig(basic, baseUrl).name();
        assertTrue(name.contains("learner") && !name.contains("password"), name);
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
