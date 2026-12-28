package io.github.logeshlodi.apiframework.framework.auth;

import io.restassured.specification.RequestSpecification;

/**
 * HTTP Digest (RFC 7616): the server answers the first request with a 401 and a nonce, and the
 * client repeats it with a hash of the user, password, nonce, method and path, so the password
 * itself never crosses the wire. Unlike {@link BasicAuth} it cannot be preemptive: the client
 * needs the server's nonce first, so every call costs two round trips.
 *
 * <p>Added in December 2026 as the fifth strategy ({@code auth.type=digest}); no existing class
 * changed except the factory's switch, which is the Open/Closed point of the Strategy pattern.
 */
public final class DigestAuth implements AuthStrategy {

    private final String username;
    private final String password;

    public DigestAuth(String username, String password) {
        this.username = username;
        this.password = password;
    }

    @Override
    public RequestSpecification apply(RequestSpecification request) {
        return request.auth().digest(username, password);
    }

    @Override
    public String name() {
        return "Digest(" + username + ")";
    }
}
