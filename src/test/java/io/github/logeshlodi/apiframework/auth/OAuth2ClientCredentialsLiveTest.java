package io.github.logeshlodi.apiframework.auth;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;

/**
 * Live twin of {@link OAuth2ClientCredentialsTest}: the client-credentials flow against a real
 * OAuth 2.0 server, Duende IdentityServer's public demo (https://demo.duendesoftware.com).
 *
 * <p>Added December 2026. The demo prints its machine-to-machine client ({@code m2m}) and
 * secret on its home page; the secret is still read from {@code DUENDE_CLIENT_SECRET} first,
 * the way a real suite reads it from a CI secret. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class OAuth2ClientCredentialsLiveTest {

    private String accessToken;

    @BeforeClass(alwaysRun = true)
    public void fetchToken() {
        accessToken = given().baseUri(PublicApis.DUENDE_DEMO)
                .formParam("grant_type", "client_credentials")
                .formParam("client_id", PublicApis.DUENDE_CLIENT_ID)
                .formParam("client_secret", PublicApis.duendeClientSecret())
        .when()
                .post("/connect/token")
        .then()
                .statusCode(200)
                .body("token_type", equalTo("Bearer"))
                .extract().path("access_token");
    }

    @Test(groups = "live", description = "Rest Assured's oauth2() helper adds the Bearer header")
    public void callsProtectedResourceWithToken() {
        // The demo API answers with the token's claims as [{"type":..., "value":...}, ...].
        given().baseUri(PublicApis.DUENDE_DEMO).auth().oauth2(accessToken)
        .when()
                .get("/api/test")
        .then()
                .statusCode(200)
                .body("find { it.type == 'client_id' }.value", equalTo(PublicApis.DUENDE_CLIENT_ID))
                .body("findAll { it.type == 'scope' }.value", hasItem("api"));
    }

    @Test(groups = "live", description = "Negative test: no token means 401 Unauthorized")
    public void rejectsMissingToken() {
        given().baseUri(PublicApis.DUENDE_DEMO)
        .when()
                .get("/api/test")
        .then()
                .statusCode(401)
                .header("WWW-Authenticate", equalTo("Bearer"));
    }

    @Test(groups = "live", description = "Negative test: a wrong client secret gets no token")
    public void rejectsWrongClientSecret() {
        // RFC 6749 section 5.2 allows 400 or 401 for invalid_client; this server uses 400.
        given().baseUri(PublicApis.DUENDE_DEMO)
                .formParam("grant_type", "client_credentials")
                .formParam("client_id", PublicApis.DUENDE_CLIENT_ID)
                .formParam("client_secret", "wrong-secret")
        .when()
                .post("/connect/token")
        .then()
                .statusCode(400)
                .body("error", equalTo("invalid_client"));
    }
}
