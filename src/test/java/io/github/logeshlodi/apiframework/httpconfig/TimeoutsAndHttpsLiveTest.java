package io.github.logeshlodi.apiframework.httpconfig;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.expectThrows;

import java.io.EOFException;
import java.net.SocketException;
import java.net.http.HttpTimeoutException;
import java.security.cert.CertPathBuilderException;
import java.security.cert.CertPathValidatorException;
import java.security.cert.CertificateException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import javax.net.ssl.SSLHandshakeException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
 *
 * <p>badssl.com also drops some strict clients mid-handshake, before any certificate is sent; see
 * {@link #certificateFailureFrom(String...)} for how the certificate tests tell that apart from a
 * real rejection.
 */
@Test(groups = "live")
public class TimeoutsAndHttpsLiveTest {

    private static final Logger LOG = LoggerFactory.getLogger(TimeoutsAndHttpsLiveTest.class);
    /** Tries per host when badssl.com drops the connection before its certificate arrives. */
    private static final int ATTEMPTS_PER_HOST = 3;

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
        Throwable error = certificateFailureFrom(PublicApis.SELF_SIGNED_TLS, PublicApis.UNTRUSTED_ROOT_TLS);
        org.testng.Assert.assertTrue(isCertificatePathFailure(error), describe(error));
    }

    @Test(groups = "live", description = "An expired certificate is rejected too")
    public void expiredCertificateIsRejected() {
        Throwable error = certificateFailureFrom(PublicApis.EXPIRED_TLS);
        org.testng.Assert.assertTrue(isCertificatePathFailure(error), describe(error));
    }

    /*
     * Changed December 2026: badssl.com sometimes closes the connection in the middle of the TLS
     * handshake ("Remote host terminated the handshake"), before it has sent its certificate. The
     * client never saw a certificate, so that error says nothing about validation either way; it
     * happened with relaxed validation too. Such a dropped connection is retried (a few times per
     * host, then the next badssl.com host with the same kind of bad certificate). The test still
     * passes only on a certificate-path failure (PKIX, CertificateException); a successful call, or
     * any other error, fails it at once.
     */

    /** Calls each host up to {@value #ATTEMPTS_PER_HOST} times; returns the first certificate failure. */
    private static Throwable certificateFailureFrom(String... hosts) {
        List<String> dropped = new ArrayList<>();
        for (String host : hosts) {
            for (int attempt = 1; attempt <= ATTEMPTS_PER_HOST; attempt++) {
                Exception error = expectThrows(Exception.class, () -> given().baseUri(host)
                        .config(readTimeout(Duration.ofSeconds(15))).get("/"));
                if (isCertificatePathFailure(error)) {
                    LOG.info("{} rejected on attempt {}: {}", host, attempt, error.toString());
                    return error;
                }
                if (!isDroppedConnection(error)) {
                    throw new AssertionError(host + " failed, but not with a certificate error: " + describe(error), error);
                }
                LOG.warn("{} dropped the connection before sending a certificate (attempt {} of {}): {}",
                        host, attempt, ATTEMPTS_PER_HOST, error.toString());
                dropped.add(host + " attempt " + attempt + ": " + error);
                pause(Duration.ofSeconds(2L * attempt));
            }
        }
        throw new AssertionError("Every call was dropped before a certificate arrived, so nothing was validated: " + dropped);
    }

    /** True when the trust check itself said no: an untrusted, self-signed or expired certificate. */
    private static boolean isCertificatePathFailure(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof CertificateException || t instanceof CertPathValidatorException
                    || t instanceof CertPathBuilderException) {
                return true;
            }
            if (t.getMessage() != null && t.getMessage().contains("PKIX path")) {
                return true;
            }
        }
        return false;
    }

    /** True when the server hung up mid-handshake (or the network did), before any certificate was checked. */
    private static boolean isDroppedConnection(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            String message = t.getMessage() == null ? "" : t.getMessage();
            if (t instanceof EOFException || t instanceof SocketException || t instanceof HttpTimeoutException) {
                return true;
            }
            if (t instanceof SSLHandshakeException
                    && (message.contains("terminated the handshake") || message.contains("closed connection"))) {
                return true;
            }
        }
        return false;
    }

    private static String describe(Throwable error) {
        StringBuilder chain = new StringBuilder(error.toString());
        for (Throwable t = error.getCause(); t != null; t = t.getCause()) {
            chain.append(" <- ").append(t);
        }
        return chain.toString();
    }

    private static void pause(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Interrupted while waiting to retry", e);
        }
    }
}
