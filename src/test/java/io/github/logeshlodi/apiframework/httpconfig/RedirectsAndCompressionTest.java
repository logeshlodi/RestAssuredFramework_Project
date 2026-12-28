package io.github.logeshlodi.apiframework.httpconfig;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

import java.util.Locale;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.framework.base.BaseApiTest;
import io.restassured.config.DecoderConfig;
import io.restassured.config.RestAssuredConfig;

/**
 * Module 11c: redirects, compression and query-string encoding, the client settings the other
 * Module 11 lessons did not cover. Added December 2026.
 *
 * <ul>
 *   <li><b>Redirects</b>: Rest Assured follows them by default; {@code redirects().follow(false)}
 *       stops at the 3xx so a test can check {@code Location}; {@code redirects().max(n)} stops a
 *       chain that is too long.</li>
 *   <li><b>Compression</b>: a gzip answer is unpacked before the body checks run;
 *       {@code DecoderConfig.noContentDecoders()} stops asking for gzip.</li>
 *   <li><b>Query strings</b>: a repeated parameter and a value with a space, as they reach the server.</li>
 * </ul>
 *
 * <p>Runs against {@link io.github.logeshlodi.apiframework.support.LearningApiFixture} through
 * {@link BaseApiTest}. Live twin: {@link RedirectsAndCompressionLiveTest} on httpbin.org.
 */
public class RedirectsAndCompressionTest extends BaseApiTest {

    @Test(description = "A 301 is followed by default and the final answer is checked")
    public void redirectIsFollowedByDefault() {
        given().spec(spec)
        .when()
                .get("/redirects/old-users")
        .then()
                .statusCode(200)
                .body("data", hasSize(3));
    }

    @Test(description = "follow(false) stops at the 301 so Location can be checked")
    public void stopAtTheRedirect() {
        given().spec(spec).redirects().follow(false)
        .when()
                .get("/redirects/old-users")
        .then()
                .statusCode(301)
                .header("Location", "/users");
    }

    @Test(description = "A chain of 302s within the limit arrives")
    public void chainOfRedirects() {
        given().spec(spec).get("/redirects/hops/3").then().statusCode(200).body("arrived", equalTo(true));
    }

    @Test(description = "max(n) stops a chain that is longer than n")
    public void tooManyRedirectsFail() {
        Exception failure = expectThrows(Exception.class, () -> given().spec(spec).redirects().max(2).get("/redirects/hops/5"));
        boolean aboutRedirects = false;
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            aboutRedirects |= String.valueOf(cause.getMessage()).toLowerCase(Locale.ROOT).contains("redirect");
        }
        assertTrue(aboutRedirects, "expected a redirect limit error, got " + failure);
    }

    @Test(description = "A gzip answer is unpacked before the body checks")
    public void gzipIsUnpacked() {
        given().spec(spec).header("Accept-Encoding", "gzip")
        .when()
                .get("/compressed/users")
        .then()
                .statusCode(200)
                .header("X-Uncompressed-Length", notNullValue())
                .body("compressed", equalTo(true), "names", hasSize(3));
    }

    @Test(description = "With no content decoders the client asks for plain JSON")
    public void noDecodersMeansNoGzip() {
        given().spec(spec)
                .config(RestAssuredConfig.config().decoderConfig(DecoderConfig.decoderConfig().noContentDecoders()))
                .header("Accept-Encoding", "identity")
        .when()
                .get("/compressed/users")
        .then()
                .statusCode(200)
                .header("X-Uncompressed-Length", nullValue())
                .body("total", equalTo(3));
    }

    @Test(description = "A repeated query parameter and an encoded space reach the server as sent")
    public void queryStringEncoding() {
        // /users/{id} echoes the raw query string it received.
        given().spec(spec)
                .queryParam("tag", "sale", "new")
                .queryParam("name", "Ada Lovelace")
        .when()
                .get("/users/{id}", 1)
        .then()
                .statusCode(200)
                .body("query", equalTo("tag=sale&tag=new&name=Ada%20Lovelace"));
    }
}
