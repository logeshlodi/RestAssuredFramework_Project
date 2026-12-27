package io.github.logeshlodi.apiframework.framework.auth;

import io.restassured.specification.RequestSpecification;

/**
 * <b>Strategy</b> pattern: one interface, several interchangeable ways to authenticate.
 *
 * <p>Callers (API clients, specs) depend only on this interface, so switching an
 * environment from Basic to OAuth 2.0 is a config change, not a code change
 * (Open/Closed principle: add a new strategy class, change no existing code).
 *
 * <p>When not to use it: if a system has exactly one auth scheme that will never change,
 * a single helper method is simpler.
 */
@FunctionalInterface
public interface AuthStrategy {

    /** Adds whatever this scheme needs (header, credentials, token) to the request. */
    RequestSpecification apply(RequestSpecification request);

    /** A short name for logs and reports. Never include the secret itself. */
    default String name() {
        return getClass().getSimpleName();
    }
}
