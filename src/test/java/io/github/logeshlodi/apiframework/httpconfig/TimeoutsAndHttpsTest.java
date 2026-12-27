package io.github.logeshlodi.apiframework.httpconfig;

import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.expectThrows;

import java.time.Duration;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;

import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;

/**
 * Module 11c: client configuration: timeouts and HTTPS certificates.
 *
 * <p>Rest Assured 7 runs on the JDK's own HTTP client by default and exposes
 * {@code connectTimeout} and {@code readTimeout} as {@link Duration}s on {@link HttpClientConfig}.
 * Without a read timeout, a hung server can block a CI job until the job itself times out.
 */
public class TimeoutsAndHttpsTest {

    private WireMockServer wireMock;

    @BeforeClass
    public void start() {
        // dynamicHttpsPort(): WireMock also serves HTTPS with its own self-signed certificate.
        wireMock = new WireMockServer(options().dynamicPort().dynamicHttpsPort());
        wireMock.start();
        wireMock.stubFor(WireMock.get(urlEqualTo("/slow")).willReturn(okJson("{\"ok\":true}").withFixedDelay(1_500)));
        wireMock.stubFor(WireMock.get(urlEqualTo("/secure")).willReturn(okJson("{\"tls\":true}")));
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        wireMock.stop();
    }

    /** With HTTPS enabled, WireMock's baseUrl() is the https one, so plain-HTTP tests build their own. */
    private String httpUrl() {
        return "http://localhost:" + wireMock.port();
    }

    private static RestAssuredConfig readTimeout(Duration timeout) {
        return RestAssuredConfig.config().httpClient(HttpClientConfig.httpClientConfig()
                .connectTimeout(Duration.ofSeconds(2))
                .readTimeout(timeout));
    }

    @Test(description = "A read timeout shorter than the server delay fails fast instead of hanging")
    public void readTimeoutFailsFast() {
        Exception error = expectThrows(Exception.class, () -> given().baseUri(httpUrl())
                .config(readTimeout(Duration.ofMillis(300)))
                .get("/slow"));
        org.testng.Assert.assertTrue(error.toString().toLowerCase().contains("timed out")
                || error.toString().toLowerCase().contains("timeout"), error.toString());
    }

    @Test(description = "A generous timeout lets the slow call finish")
    public void generousTimeoutSucceeds() {
        given().baseUri(httpUrl()).config(readTimeout(Duration.ofSeconds(5)))
        .when()
                .get("/slow")
        .then()
                .statusCode(200);
    }

    @Test(description = "HTTPS with an untrusted (self-signed) certificate is rejected by default")
    public void untrustedCertificateIsRejected() {
        String httpsUrl = "https://localhost:" + wireMock.httpsPort();
        Exception error = expectThrows(Exception.class, () -> given().baseUri(httpsUrl).get("/secure"));
        org.testng.Assert.assertTrue(error.toString().contains("SSL") || error.toString().contains("PKIX"), error.toString());
    }

    @Test(description = "relaxedHTTPSValidation() trusts any certificate: test environments only, never production")
    public void relaxedValidationForTestEnvironments() {
        given().baseUri("https://localhost:" + wireMock.httpsPort())
                .relaxedHTTPSValidation()
        .when()
                .get("/secure")
        .then()
                .statusCode(200)
                .body("tls", equalTo(true));
    }
}
