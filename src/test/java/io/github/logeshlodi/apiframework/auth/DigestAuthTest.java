package io.github.logeshlodi.apiframework.auth;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.util.Map;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.framework.auth.AuthStrategy;
import io.github.logeshlodi.apiframework.framework.auth.AuthStrategyFactory;
import io.github.logeshlodi.apiframework.framework.auth.DigestAuth;
import io.github.logeshlodi.apiframework.framework.auth.NoAuth;
import io.github.logeshlodi.apiframework.framework.base.BaseApiTest;
import io.github.logeshlodi.apiframework.framework.config.ConfigManager;
import io.github.logeshlodi.apiframework.framework.config.Environment;
import io.github.logeshlodi.apiframework.support.LearningApiFixture;

/**
 * Module 5: HTTP Digest authentication, the scheme the other auth lessons did not cover.
 *
 * <p>Added December 2026. The framework gets a fifth {@link AuthStrategy}, {@link DigestAuth},
 * picked with {@code auth.type=digest} like the others. The local fixture's
 * {@code /secure/digest} answers the first request with a 401 and a nonce and checks the hash on
 * the retry, as a real server does. Live twin: {@link DigestAuthLiveTest} on httpbin.org.
 */
public class DigestAuthTest extends BaseApiTest {

    @Test(description = "auth.type=digest: the factory builds DigestAuth and the call succeeds")
    public void factoryPicksDigestFromConfig() {
        ConfigManager digestConfig = ConfigManager.forEnvironment(Environment.LOCAL, Map.of("auth.type", "digest"));
        AuthStrategy auth = AuthStrategyFactory.fromConfig(digestConfig, baseUrl);

        assertTrue(auth instanceof DigestAuth, auth.name());
        auth.apply(given().spec(spec))
        .when()
                .get("/secure/digest")
        .then()
                .statusCode(200)
                .body("scheme", equalTo("digest"));
    }

    @Test(description = "Without credentials the server sends a Digest challenge with a nonce")
    public void challengeCarriesANonce() {
        new NoAuth().apply(given().spec(spec))
        .when()
                .get("/secure/digest")
        .then()
                .statusCode(401)
                .header("WWW-Authenticate", startsWith("Digest"))
                .header("WWW-Authenticate", containsString("nonce="))
                .header("WWW-Authenticate", containsString("realm=\"" + LearningApiFixture.DIGEST_REALM + "\""));
    }

    @Test(description = "A wrong password gives a wrong hash, so the retry is refused too")
    public void wrongPasswordIsRefused() {
        new DigestAuth(LearningApiFixture.DIGEST_USER, "wrong").apply(given().spec(spec))
                .when().get("/secure/digest")
                .then().statusCode(401);
    }

    @Test(description = "Digest is not preemptive: Basic credentials do not open a Digest endpoint")
    public void basicCredentialsDoNotOpenDigest() {
        given().spec(spec).auth().preemptive().basic(LearningApiFixture.DIGEST_USER, LearningApiFixture.DIGEST_PASSWORD)
                .when().get("/secure/digest")
                .then().statusCode(401);
    }

    @Test(description = "The strategy name is safe to log")
    public void nameHidesThePassword() {
        String name = new DigestAuth(LearningApiFixture.DIGEST_USER, LearningApiFixture.DIGEST_PASSWORD).name();
        assertEquals(name, "Digest(learner)");
    }
}
