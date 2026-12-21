package Org.Testing.Security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import io.restassured.path.json.JsonPath;

/**
 * A minimal HS256 JSON Web Token helper using only the JDK, to show what a JWT is:
 * {@code base64url(header).base64url(payload).base64url(HMAC-SHA256 signature)}.
 *
 * <p>Real projects use a maintained library (jjwt, Nimbus JOSE) and usually RS256 with
 * public keys; never hand-roll token validation in production code.
 */
public final class Jwt {

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private Jwt() {
    }

    public static String createHs256(String payloadJson, String secret) {
        String header = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = encode(payloadJson);
        return header + "." + payload + "." + sign(header + "." + payload, secret);
    }

    /** Decodes the payload; this does NOT check the signature. Anyone can read a JWT. */
    public static JsonPath claims(String token) {
        String[] parts = split(token);
        return JsonPath.from(new String(DECODER.decode(parts[1]), StandardCharsets.UTF_8));
    }

    /** Recomputes the signature and compares in constant time. */
    public static boolean hasValidSignature(String token, String secret) {
        String[] parts = split(token);
        byte[] expected = sign(parts[0] + "." + parts[1], secret).getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, parts[2].getBytes(StandardCharsets.US_ASCII));
    }

    private static String[] split(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new IllegalArgumentException("A JWT has three dot-separated parts");
        }
        return parts;
    }

    private static String encode(String json) {
        return ENCODER.encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private static String sign(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return ENCODER.encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
