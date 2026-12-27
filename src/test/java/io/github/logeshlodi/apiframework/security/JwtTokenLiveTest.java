package io.github.logeshlodi.apiframework.security;

import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.PublicKey;
import java.time.Instant;
import java.util.Base64;

import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.restassured.path.json.JsonPath;

/**
 * Live twin of {@link JwtTokenTest}: a real access token from Duende's public demo identity
 * server. Real servers sign with RS256 (a private key) rather than a shared HS256 secret, so
 * the signature is checked with the public key the server publishes in its JWKS document.
 *
 * <p>Added December 2026. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class JwtTokenLiveTest {

    private String token;
    private PublicKey signingKey;

    @BeforeClass(alwaysRun = true)
    public void fetchTokenAndKey() {
        token = PublicApis.duendeAccessToken();
        String kid = Jwt.header(token).getString("kid");

        // OpenID Connect discovery -> jwks_uri -> the key whose "kid" matches the token header.
        String jwksUri = given().get(PublicApis.DUENDE_DEMO + "/.well-known/openid-configuration")
                .then().statusCode(200).extract().path("jwks_uri");
        JsonPath jwks = given().get(jwksUri).then().statusCode(200).extract().jsonPath();
        String key = "keys.find { it.kid == '" + kid + "' }";
        signingKey = Jwt.rsaPublicKey(jwks.getString(key + ".n"), jwks.getString(key + ".e"));
    }

    @Test(groups = "live", description = "Decode the header and claims: algorithm, issuer, client, scope, expiry in the future")
    public void tokenCarriesExpectedClaims() {
        assertEquals(Jwt.header(token).getString("alg"), "RS256");

        JsonPath claims = Jwt.claims(token);
        assertEquals(claims.getString("iss"), PublicApis.DUENDE_DEMO);
        assertEquals(claims.getString("client_id"), PublicApis.DUENDE_CLIENT_ID);
        assertTrue(claims.getList("scope").contains("api"), claims.getList("scope").toString());
        assertTrue(claims.getLong("exp") > Instant.now().getEpochSecond(), "token must not be expired");
    }

    @Test(groups = "live", description = "The RS256 signature matches the server's published public key")
    public void signatureIsValid() {
        assertTrue(Jwt.hasValidRs256Signature(token, signingKey));
    }

    @Test(groups = "live", description = "Changing the payload breaks the signature: a tampered token is detected")
    public void tamperedTokenIsDetected() {
        String[] parts = token.split("\\.");
        String forgedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"client_id\":\"m2m\",\"scope\":[\"admin\"],\"exp\":9999999999}".getBytes(StandardCharsets.UTF_8));
        String forged = parts[0] + "." + forgedPayload + "." + parts[2];

        assertEquals(Jwt.claims(forged).getList("scope"), java.util.List.of("admin"), "anyone can READ and EDIT the payload...");
        assertFalse(Jwt.hasValidRs256Signature(forged, signingKey), "...but the signature no longer matches");
    }
}
