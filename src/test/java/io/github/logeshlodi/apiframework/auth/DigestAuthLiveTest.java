package io.github.logeshlodi.apiframework.auth;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.framework.auth.DigestAuth;
import io.github.logeshlodi.apiframework.framework.auth.NoAuth;
import io.github.logeshlodi.apiframework.live.PublicApis;

/**
 * Live twin of {@link DigestAuthTest}: the same {@link DigestAuth} strategy against httpbin.org,
 * whose Digest endpoint takes its demo user and password from the address
 * ({@code /digest-auth/auth/user/passwd}), so nothing here is secret. Added December 2026 and
 * checked from GitHub Actions; run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class DigestAuthLiveTest {

    private static final String USER = "user";
    private static final String PASSWORD = "passwd";
    private static final String PATH = "/digest-auth/auth/{user}/{password}";

    @Test(groups = "live", description = "DigestAuth answers httpbin's challenge")
    public void digestStrategyLogsIn() {
        new DigestAuth(USER, PASSWORD).apply(given().baseUri(PublicApis.HTTPBIN))
        .when()
                .get(PATH, USER, PASSWORD)
        .then()
                .statusCode(200)
                .body("authenticated", equalTo(true), "user", equalTo(USER));
    }

    @Test(groups = "live", description = "Without credentials httpbin sends a Digest challenge with a nonce")
    public void challengeCarriesANonce() {
        new NoAuth().apply(given().baseUri(PublicApis.HTTPBIN))
        .when()
                .get(PATH, USER, PASSWORD)
        .then()
                .statusCode(401)
                .header("WWW-Authenticate", startsWith("Digest"))
                .header("WWW-Authenticate", containsString("nonce="));
    }

    @Test(groups = "live", description = "A wrong password is refused")
    public void wrongPasswordIsRefused() {
        new DigestAuth(USER, "wrong").apply(given().baseUri(PublicApis.HTTPBIN))
                .when().get(PATH, USER, PASSWORD)
                .then().statusCode(401);
    }
}
