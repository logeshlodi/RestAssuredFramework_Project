package io.github.logeshlodi.apiframework.advanced;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.startsWith;
import static org.testng.Assert.assertEquals;

import java.io.IOException;
import java.util.Properties;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.github.logeshlodi.apiframework.support.EnvironmentConfig;
import io.restassured.http.ContentType;

/**
 * Live twin of {@link OAuthAndProfilesTest}: an environment profile that points at a real API,
 * OAuth 2.0 client credentials against Duende's public demo server, and a versioned public API.
 *
 * <p>Added December 2026. The {@code live} profile is
 * {@code src/test/resources/environments/live.properties} (JSONPlaceholder). API versioning is
 * shown with the Pokemon API, whose routes carry the version ({@code /api/v2}) and whose links
 * all point back into the same version. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class OAuthAndProfilesLiveTest {

    @Test(groups = "live", description = "The live profile names a real API, and an override still wins")
    public void loadsLiveEnvironmentProfile() throws IOException {
        Properties liveProfile = EnvironmentConfig.load("live");
        assertEquals(liveProfile.getProperty("environment"), "live");
        String baseUrl = EnvironmentConfig.baseUrl(liveProfile, new Properties());
        assertEquals(baseUrl, PublicApis.JSON_PLACEHOLDER);

        given().baseUri(baseUrl).accept(ContentType.JSON).when().get("/users/1").then().statusCode(200).body("id", equalTo(1));

        Properties overrides = new Properties();
        overrides.setProperty("api.base.url", "https://api.qa.example.invalid");
        assertEquals(EnvironmentConfig.baseUrl(liveProfile, overrides), "https://api.qa.example.invalid");
    }

    @Test(groups = "live", description = "OAuth 2.0 client credentials: obtain a token and call a protected API")
    public void obtainsAndUsesClientCredentialsToken() {
        String accessToken = given().baseUri(PublicApis.DUENDE_DEMO)
                .contentType(ContentType.URLENC)
                .formParam("grant_type", "client_credentials")
                // Demo client printed on demo.duendesoftware.com.
                .formParam("client_id", PublicApis.DUENDE_CLIENT_ID)
                .formParam("client_secret", PublicApis.duendeClientSecret())
        .when()
                .post("/connect/token")
        .then()
                .statusCode(200)
                .body("token_type", equalTo("Bearer"))
                .body("expires_in", equalTo(3600))
                .extract().path("access_token");

        given().baseUri(PublicApis.DUENDE_DEMO).auth().oauth2(accessToken)
        .when()
                .get("/api/test")
        .then()
                .statusCode(200)
                .body("find { it.type == 'client_id' }.value", equalTo(PublicApis.DUENDE_CLIENT_ID));
    }

    @Test(groups = "live", description = "API versioning through a versioned route; links stay in the same version")
    public void validatesApiVersionContract() {
        String v2 = PublicApis.POKEAPI + "/api/v2/";
        given().baseUri(PublicApis.POKEAPI).accept(ContentType.JSON)
        .when()
                .get("/api/v2/pokemon/{id}", 1)
        .then()
                .statusCode(200)
                .body("id", equalTo(1))
                .body("name", equalTo("bulbasaur"))
                .body("species.url", startsWith(v2))
                .body("types.type.url", everyItem(startsWith(v2)));
    }
}
