package io.github.logeshlodi.apiframework.live;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import io.restassured.http.ContentType;

/**
 * The free public practice APIs that the {@code *LiveTest} classes call, in one place.
 *
 * <p>Every lesson that runs against the in-process {@code LearningApiFixture} or WireMock has a
 * live twin next to it (for example {@code Basics.HttpVerbsTest} and {@code Basics.HttpVerbsLiveTest}).
 * The twins are in the TestNG group / Cucumber tag {@code live}: {@code ./mvnw verify} leaves them
 * out, {@code ./mvnw verify -Plive} runs only them. See docs/live-api-examples.md.
 *
 * <p>None of these services needs an account or an API key. The logins below are demo logins
 * that each service prints in its own public documentation; a real project reads credentials
 * from environment variables or CI secrets, which is why each one can be overridden that way.
 */
public final class PublicApis {

    /** Fake REST data (posts, users, todos). Writes are simulated: nothing is stored. */
    public static final String JSON_PLACEHOLDER = "https://jsonplaceholder.typicode.com";
    /** A practice booking API with token and Basic auth. Bookings really are created and deleted. */
    public static final String RESTFUL_BOOKER = "https://restful-booker.herokuapp.com";
    /** Echoes requests back (headers, query, form, multipart, cookies) and has a Basic-auth endpoint. */
    public static final String POSTMAN_ECHO = "https://postman-echo.com";
    /** HTTP request and response service: bearer check, XML, PNG, status codes. */
    public static final String HTTPBIN = "https://httpbin.org";
    /** Duende IdentityServer's public demo: a real OAuth 2.0 / OpenID Connect server issuing RS256 JWTs. */
    public static final String DUENDE_DEMO = "https://demo.duendesoftware.com";
    /** A public GraphQL API of countries, continents and languages. */
    public static final String COUNTRIES_GRAPHQL = "https://countries.trevorblades.com";
    /** W3Schools' public SOAP 1.1 temperature converter (an ASP.NET .asmx service). */
    public static final String SOAP_TEMPCONVERT = "https://www.w3schools.com";
    /** The Pokemon API: versioned routes (/api/v2) and "next" links for pagination. */
    public static final String POKEAPI = "https://pokeapi.co";
    /** badssl.com: hosts with deliberately broken TLS certificates, for HTTPS tests. */
    public static final String SELF_SIGNED_TLS = "https://self-signed.badssl.com";
    /** Signed by "BadSSL Untrusted Root Certificate Authority", which no JDK trusts. */
    public static final String UNTRUSTED_ROOT_TLS = "https://untrusted-root.badssl.com";
    public static final String EXPIRED_TLS = "https://expired.badssl.com";

    /**
     * Restful-Booker answers 418 unless Accept is exactly "application/json".
     * {@code accept(ContentType.JSON)} is not enough: Rest Assured expands it to
     * "application/json, application/javascript, text/javascript, text/json".
     */
    public static final String RESTFUL_BOOKER_ACCEPT = "application/json";

    /** Postman Echo's /basic-auth login, printed in its docs. */
    public static final String POSTMAN_ECHO_USER = "postman";
    public static final String POSTMAN_ECHO_PASSWORD = "password";

    /** Duende demo machine-to-machine client, printed on demo.duendesoftware.com. */
    public static final String DUENDE_CLIENT_ID = "m2m";

    private PublicApis() {
    }

    public static String restfulBookerUsername() {
        return System.getenv().getOrDefault("RESTFUL_BOOKER_USERNAME", "admin");
    }

    public static String restfulBookerPassword() {
        return System.getenv().getOrDefault("RESTFUL_BOOKER_PASSWORD", "password123");
    }

    public static String duendeClientSecret() {
        return System.getenv().getOrDefault("DUENDE_CLIENT_SECRET", "secret");
    }

    /** POST /auth on Restful-Booker; the token goes in a cookie named "token". */
    public static String restfulBookerToken() {
        return given().baseUri(RESTFUL_BOOKER).contentType(ContentType.JSON).accept(RESTFUL_BOOKER_ACCEPT)
                .body("{\"username\":\"" + restfulBookerUsername() + "\",\"password\":\"" + restfulBookerPassword() + "\"}")
        .when()
                .post("/auth")
        .then()
                .statusCode(200)
                .body("token", notNullValue())
                .extract().path("token");
    }

    /** OAuth 2.0 client credentials against the Duende demo server. */
    public static String duendeAccessToken() {
        return given().baseUri(DUENDE_DEMO)
                .formParam("grant_type", "client_credentials")
                .formParam("client_id", DUENDE_CLIENT_ID)
                .formParam("client_secret", duendeClientSecret())
        .when()
                .post("/connect/token")
        .then()
                .statusCode(200)
                .body("token_type", equalTo("Bearer"))
                .extract().path("access_token");
    }
}
