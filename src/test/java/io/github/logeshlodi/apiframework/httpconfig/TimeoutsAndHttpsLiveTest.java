package io.github.logeshlodi.apiframework.httpconfig;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.expectThrows;

import java.time.Duration;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;

/**
 * Live twin of {@link TimeoutsAndHttpsTest}: read timeouts against Postman Echo's
 * {@code /delay/{seconds}} and certificate checks against badssl.com, whose hosts have
 * deliberately broken certificates.
 *
 * <p>Added December 2026. {@code relaxedHTTPSValidation()} stays in the local twin only:
 * badssl.com often drops the connection of a client that skips the certificate check, which
 * made that one live example flaky. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class TimeoutsAndHttpsLiveTest {

    private static RestAssuredConfig readTimeout(Duration timeout) {
        return RestAssuredConfig.config().httpClient(HttpClientConfig.httpClientConfig()
                .connectTimeout(Duration.ofSeconds(10))
                .readTimeout(timeout));
    }

    @Test(groups = "live", description = "A read timeout shorter than the server delay fails fast instead of hanging")
    public void readTimeoutFailsFast() {
        Exception error = expectThrows(Exception.class, () -> given().baseUri(PublicApis.POSTMAN_ECHO)
                .config(readTimeout(Duration.ofSeconds(1)))
                .get("/delay/{seconds}", 3));
        org.testng.Assert.assertTrue(error.toString().toLowerCase().contains("timed out")
                || error.toString().toLowerCase().contains("timeout"), error.toString());
    }

    @Test(groups = "live", description = "A generous timeout lets the slow call finish")
    public void generousTimeoutSucceeds() {
        given().baseUri(PublicApis.POSTMAN_ECHO).config(readTimeout(Duration.ofSeconds(15)))
        .when()
                .get("/delay/{seconds}", 3)
        .then()
                .statusCode(200)
                .body("delay", equalTo("3"));
    }

    @Test(groups = "live", description = "HTTPS with an untrusted (self-signed) certificate is rejected by default")
    public void untrustedCertificateIsRejected() {
        Exception error = expectThrows(Exception.class, () -> given().baseUri(PublicApis.SELF_SIGNED_TLS).get("/"));
        org.testng.Assert.assertTrue(isCertificateError(error), error.toString());
    }

    @Test(groups = "live", description = "An expired certificate is rejected too")
    public void expiredCertificateIsRejected() {
        Exception error = expectThrows(Exception.class, () -> given().baseUri(PublicApis.EXPIRED_TLS).get("/"));
        org.testng.Assert.assertTrue(isCertificateError(error), error.toString());
    }

    private static boolean isCertificateError(Exception error) {
        String text = error.toString();
        return text.contains("PKIX") || text.contains("certificate");
    }
}
