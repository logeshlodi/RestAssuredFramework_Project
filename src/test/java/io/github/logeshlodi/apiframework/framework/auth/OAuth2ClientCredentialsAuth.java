package io.github.logeshlodi.apiframework.framework.auth;

import static io.restassured.RestAssured.given;

import java.time.Clock;
import java.time.Instant;

import io.restassured.path.json.JsonPath;
import io.restassured.specification.RequestSpecification;

/**
 * OAuth 2.0 client credentials with a <b>cached</b> token.
 *
 * <p>The token is fetched on first use and reused until 30 seconds before it expires,
 * so a suite of 500 tests makes one token call, not 500. {@code synchronized} keeps the
 * cache correct when tests run in parallel. The {@link Clock} parameter lets a test
 * move time forward to check the refresh (dependency injection of time).
 */
public final class OAuth2ClientCredentialsAuth implements AuthStrategy {

    private static final long REFRESH_MARGIN_SECONDS = 30;

    private final String tokenUrl;
    private final String clientId;
    private final String clientSecret;
    private final Clock clock;

    private String accessToken;
    private Instant expiresAt = Instant.MIN;
    private int tokenRequests;

    public OAuth2ClientCredentialsAuth(String tokenUrl, String clientId, String clientSecret) {
        this(tokenUrl, clientId, clientSecret, Clock.systemUTC());
    }

    public OAuth2ClientCredentialsAuth(String tokenUrl, String clientId, String clientSecret, Clock clock) {
        this.tokenUrl = tokenUrl;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.clock = clock;
    }

    @Override
    public RequestSpecification apply(RequestSpecification request) {
        return request.auth().oauth2(token());
    }

    synchronized String token() {
        if (accessToken == null || clock.instant().isAfter(expiresAt.minusSeconds(REFRESH_MARGIN_SECONDS))) {
            JsonPath response = given()
                    .formParam("grant_type", "client_credentials")
                    .formParam("client_id", clientId)
                    .formParam("client_secret", clientSecret)
            .when()
                    .post(tokenUrl)
            .then()
                    .statusCode(200)
                    .extract().jsonPath();
            accessToken = response.getString("access_token");
            expiresAt = clock.instant().plusSeconds(response.getLong("expires_in"));
            tokenRequests++;
        }
        return accessToken;
    }

    /** How many times a token was fetched; lets tests prove the cache works. */
    public synchronized int tokenRequests() {
        return tokenRequests;
    }

    @Override
    public String name() {
        return "OAuth2(" + clientId + ")";
    }
}
