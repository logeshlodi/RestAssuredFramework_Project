package io.github.logeshlodi.apiframework.httpconfig;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

import java.util.Locale;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;

/**
 * Live twin of {@link RedirectsAndCompressionTest} on httpbin.org: {@code /redirect/n} sends n 302s
 * and ends at {@code /get}, {@code /redirect-to} sends one with any status, {@code /gzip} answers
 * compressed, and {@code /get} echoes the query. Added December 2026; run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class RedirectsAndCompressionLiveTest {

    @Test(groups = "live", description = "Three 302s are followed by default")
    public void redirectIsFollowedByDefault() {
        given().baseUri(PublicApis.HTTPBIN)
                .when().get("/redirect/3")
                .then().statusCode(200).body("url", equalTo(PublicApis.HTTPBIN + "/get"));
    }

    @Test(groups = "live", description = "follow(false) stops at the 301 so Location can be checked")
    public void stopAtTheRedirect() {
        given().baseUri(PublicApis.HTTPBIN).redirects().follow(false)
                .queryParam("url", "/get").queryParam("status_code", 301)
        .when()
                .get("/redirect-to")
        .then()
                .statusCode(301)
                .header("Location", "/get");
    }

    @Test(groups = "live", description = "max(n) stops a chain that is longer than n")
    public void tooManyRedirectsFail() {
        Exception failure = expectThrows(Exception.class,
                () -> given().baseUri(PublicApis.HTTPBIN).redirects().max(2).get("/redirect/5"));
        boolean aboutRedirects = false;
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            aboutRedirects |= String.valueOf(cause.getMessage()).toLowerCase(Locale.ROOT).contains("redirect");
        }
        assertTrue(aboutRedirects, "expected a redirect limit error, got " + failure);
    }

    @Test(groups = "live", description = "A gzip answer is unpacked before the body checks")
    public void gzipIsUnpacked() {
        given().baseUri(PublicApis.HTTPBIN)
                .when().get("/gzip")
                .then().statusCode(200).body("gzipped", equalTo(true), "headers.Accept-Encoding", containsString("gzip"));
    }

    @Test(groups = "live", description = "A repeated query parameter and an encoded space reach the server as sent")
    public void queryStringEncoding() {
        given().baseUri(PublicApis.HTTPBIN)
                .queryParam("tag", "sale", "new")
                .queryParam("name", "Ada Lovelace")
        .when()
                .get("/get")
        .then()
                .statusCode(200)
                .body("args.tag", contains("sale", "new"))
                .body("args.name", equalTo("Ada Lovelace"));
    }
}
