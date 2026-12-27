package io.github.logeshlodi.apiframework.security;

import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import java.time.Instant;
import java.util.List;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;

import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;

/**
 * Module 11d: testing JWT access tokens: read the claims, check expiry and roles,
 * verify the signature, and prove a tampered token is detected.
 */
public class JwtTokenTest {

    private static final String SECRET = "learning-only-hmac-secret-change-me";
    private WireMockServer wireMock;
    private long expiresAt;

    @BeforeClass
    public void start() {
        expiresAt = Instant.now().plusSeconds(900).getEpochSecond();
        String token = Jwt.createHs256("{\"sub\":\"logesh\",\"roles\":[\"tester\",\"payments-read\"],\"exp\":" + expiresAt + "}", SECRET);

        wireMock = new WireMockServer(options().dynamicPort());
        wireMock.start();
        wireMock.stubFor(WireMock.post(urlEqualTo("/login"))
                .willReturn(okJson("{\"access_token\":\"" + token + "\",\"token_type\":\"Bearer\"}")));
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        wireMock.stop();
    }

    private String login() {
        return given().baseUri(wireMock.baseUrl()).contentType(ContentType.JSON)
                .body("{\"username\":\"logesh\",\"password\":\"not-real\"}")
                .post("/login").then().statusCode(200).extract().path("access_token");
    }

    @Test(description = "Decode the claims: subject, roles, expiry in the future")
    public void tokenCarriesExpectedClaims() {
        JsonPath claims = Jwt.claims(login());

        assertEquals(claims.getString("sub"), "logesh");
        assertEquals(claims.getList("roles"), List.of("tester", "payments-read"));
        assertEquals(claims.getLong("exp"), expiresAt);
        assertTrue(claims.getLong("exp") > Instant.now().getEpochSecond(), "token must not be expired");
    }

    @Test(description = "The signature matches the shared secret")
    public void signatureIsValid() {
        assertTrue(Jwt.hasValidSignature(login(), SECRET));
    }

    @Test(description = "Changing the payload breaks the signature: a tampered token is detected")
    public void tamperedTokenIsDetected() {
        String[] parts = login().split("\\.");
        String forgedPayload = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"logesh\",\"roles\":[\"admin\"],\"exp\":9999999999}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String forged = parts[0] + "." + forgedPayload + "." + parts[2];

        assertEquals(Jwt.claims(forged).getList("roles"), List.of("admin"), "anyone can READ and EDIT the payload...");
        assertFalse(Jwt.hasValidSignature(forged, SECRET), "...but the signature no longer matches");
    }
}
