package Org.Testing.Advanced;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.io.IOException;
import java.util.Properties;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import Org.Testing.Support.EnvironmentConfig;
import Org.Testing.Support.LegacyApiFixture;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/** Examples for environment selection, OAuth client credentials and API-version assertions. */
public class OAuthAndProfilesTest {

    private final LegacyApiFixture apiFixture = new LegacyApiFixture();
    private RequestSpecification requestSpec;

    @BeforeClass
    public void startFixture() throws IOException {
        apiFixture.start();
        requestSpec = new RequestSpecBuilder().setBaseUri(apiFixture.baseUrl()).setAccept(ContentType.JSON).build();
    }

    @AfterClass(alwaysRun = true)
    public void stopFixture() {
        apiFixture.close();
    }

    @Test(description = "Loads the local profile by default and supports safe URL overrides")
    public void loadsEnvironmentProfiles() throws IOException {
        Properties localProfile = EnvironmentConfig.load();
        assertEquals(localProfile.getProperty("environment"), "local");

        String originalBaseUrl = System.getProperty("api.base.url");
        try {
            System.clearProperty("api.base.url");
            assertEquals(EnvironmentConfig.baseUrl(localProfile), "http://localhost:3000");

            System.setProperty("api.base.url", apiFixture.baseUrl());
            assertEquals(EnvironmentConfig.baseUrl(localProfile), apiFixture.baseUrl());
        } finally {
            if (originalBaseUrl == null) {
                System.clearProperty("api.base.url");
            } else {
                System.setProperty("api.base.url", originalBaseUrl);
            }
        }
    }

    @Test(description = "OAuth 2.0 client credentials: obtain a token and call a protected API")
    public void obtainsAndUsesClientCredentialsToken() {
        String accessToken = given().spec(requestSpec)
                .contentType(ContentType.URLENC)
                .formParam("grant_type", "client_credentials")
                .formParam("client_id", "learning-client")
                .formParam("client_secret", "learning-secret")
        .when()
                .post("/oauth/token")
        .then()
                .statusCode(200)
                .body("token_type", equalTo("Bearer"))
                .body("expires_in", equalTo(3600))
                .extract().path("access_token");

        assertTrue(accessToken.startsWith("fixture-"));

        given().spec(requestSpec).auth().oauth2(accessToken)
        .when()
                .get("/secure/oauth")
        .then()
                .statusCode(200)
                .body("authenticated", equalTo(true));
    }

    @Test(description = "API versioning through a versioned route and response header")
    public void validatesApiVersionContract() {
        given().spec(requestSpec)
        .when()
                .get("/versioned/v1/users/42")
        .then()
                .statusCode(200)
                .header("X-API-Version", equalTo("1"))
                .body("version", equalTo(1))
                .body("id", equalTo("42"));
    }
}
