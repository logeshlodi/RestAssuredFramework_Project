package io.github.logeshlodi.apiframework.advanced;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.assertEquals;

import java.io.IOException;
import java.util.Properties;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.support.EnvironmentConfig;
import io.github.logeshlodi.apiframework.support.LearningApiFixture;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/**
 * Environment profiles, OAuth 2.0 client credentials and API-version assertions in one class.
 *
 * <p>Second approach (from Logesh's laptop work). The same topics are also covered by:
 * <ul>
 *   <li>{@code Auth.OAuth2ClientCredentialsTest}: fetches the token once in {@code @BeforeClass},
 *       reads the secret from an environment variable and adds negative cases. Here the token is
 *       fetched inside the test, so the whole flow reads top to bottom in one method.</li>
 *   <li>{@code DesignPatterns.ConfigManagerTest}: a Singleton config manager over
 *       {@code config/*.properties}. Here {@code Support.EnvironmentConfig} is a plain static
 *       helper over {@code environments/*.properties}.</li>
 * </ul>
 * API versioning (a {@code /versioned/v1} route plus an {@code X-API-Version} header) is only here.
 * Everything runs against the in-process {@link LearningApiFixture}; no network is needed.
 */
public class OAuthAndProfilesTest {

    private final LearningApiFixture apiFixture = new LearningApiFixture();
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
        Properties localProfile = EnvironmentConfig.load("local");
        assertEquals(localProfile.getProperty("environment"), "local");
        assertEquals(EnvironmentConfig.load("qa").getProperty("environment"), "qa");

        // No override: the profile's URL is used.
        assertEquals(EnvironmentConfig.baseUrl(localProfile, new Properties()), "http://localhost:3000");

        // An override (what -Dapi.base.url=... does) wins. Passed in as Properties so the test
        // does not change JVM-wide system properties while other classes run in parallel.
        Properties overrides = new Properties();
        overrides.setProperty("api.base.url", apiFixture.baseUrl());
        assertEquals(EnvironmentConfig.baseUrl(localProfile, overrides), apiFixture.baseUrl());
    }

    @Test(description = "OAuth 2.0 client credentials: obtain a token and call a protected API")
    public void obtainsAndUsesClientCredentialsToken() {
        String accessToken = given().spec(requestSpec)
                .contentType(ContentType.URLENC)
                .formParam("grant_type", "client_credentials")
                // Fake credentials that only the local fixture accepts.
                .formParam("client_id", LearningApiFixture.OAUTH_CLIENT_ID)
                .formParam("client_secret", LearningApiFixture.OAUTH_CLIENT_SECRET)
        .when()
                .post("/oauth/token")
        .then()
                .statusCode(200)
                .body("token_type", equalTo("Bearer"))
                .body("expires_in", equalTo(3600))
                .extract().path("access_token");

        assertEquals(accessToken, LearningApiFixture.OAUTH_ACCESS_TOKEN);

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
