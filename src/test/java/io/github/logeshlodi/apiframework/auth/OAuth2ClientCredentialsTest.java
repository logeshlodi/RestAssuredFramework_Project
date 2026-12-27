package io.github.logeshlodi.apiframework.auth;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import java.io.IOException;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.support.LearningApiFixture;

/**
 * Module 5 (continued): OAuth 2.0 client-credentials flow, the usual way one
 * service calls another.
 *
 * <ol>
 *   <li>POST client id + secret as form parameters to the token endpoint.</li>
 *   <li>Read {@code access_token} from the JSON response.</li>
 *   <li>Send it as {@code Authorization: Bearer <token>} on API calls.</li>
 * </ol>
 *
 * <p>Enterprise practice: fetch the token once per run (or until {@code expires_in}),
 * cache it, and read the client secret from an environment variable or a CI secret,
 * never from source code. The fixture's credentials are fake on purpose.
 * Basic, Bearer and API-key auth are in {@code AdvancedApiTest}.
 */
public class OAuth2ClientCredentialsTest {

    private final LearningApiFixture api = new LearningApiFixture();
    private String accessToken;

    @BeforeClass
    public void startAndFetchToken() throws IOException {
        api.start();
        String clientSecret = System.getenv().getOrDefault("LEARNING_CLIENT_SECRET", LearningApiFixture.OAUTH_CLIENT_SECRET);

        accessToken = given().baseUri(api.baseUrl())
                .formParam("grant_type", "client_credentials")
                .formParam("client_id", LearningApiFixture.OAUTH_CLIENT_ID)
                .formParam("client_secret", clientSecret)
        .when()
                .post("/oauth/token")
        .then()
                .statusCode(200)
                .body("token_type", equalTo("Bearer"))
                .extract().path("access_token");
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        api.close();
    }

    @Test(description = "Rest Assured's oauth2() helper adds the Bearer header")
    public void callsProtectedResourceWithToken() {
        given().baseUri(api.baseUrl()).auth().oauth2(accessToken)
        .when()
                .get("/secure/oauth")
        .then()
                .statusCode(200)
                .body("authenticated", equalTo(true));
    }

    @Test(description = "Negative test: no token means 401 Unauthorized")
    public void rejectsMissingToken() {
        given().baseUri(api.baseUrl())
        .when()
                .get("/secure/oauth")
        .then()
                .statusCode(401);
    }

    @Test(description = "Negative test: a wrong client secret gets no token")
    public void rejectsWrongClientSecret() {
        given().baseUri(api.baseUrl())
                .formParam("grant_type", "client_credentials")
                .formParam("client_id", LearningApiFixture.OAUTH_CLIENT_ID)
                .formParam("client_secret", "wrong-secret")
        .when()
                .post("/oauth/token")
        .then()
                .statusCode(401)
                .body("error", equalTo("invalid_client"));
    }
}
