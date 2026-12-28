package io.github.logeshlodi.apiframework.framework.auth;

import java.util.Locale;

import io.github.logeshlodi.apiframework.framework.config.ConfigManager;

/**
 * <b>Factory</b>: turns the {@code auth.type} setting into the right {@link AuthStrategy}.
 *
 * <p>Callers ask for "the auth for this environment" and never call a constructor
 * themselves, so all the knowledge about which settings each scheme needs lives here.
 * A Java 21 switch expression makes a missing case a compile-time decision.
 */
public final class AuthStrategyFactory {

    private AuthStrategyFactory() {
    }

    public static AuthStrategy fromConfig(ConfigManager config, String baseUrl) {
        String type = config.get("auth.type", "none").toLowerCase(Locale.ROOT);
        return switch (type) {
            case "none" -> new NoAuth();
            case "basic" -> new BasicAuth(config.get("auth.basic.username"), config.get("auth.basic.password"));
            case "digest" -> new DigestAuth(config.get("auth.digest.username"), config.get("auth.digest.password"));
            case "bearer" -> new BearerTokenAuth(config.get("auth.bearer.token"));
            case "api-key" -> new ApiKeyAuth(config.get("auth.api-key.header", "X-API-Key"), config.get("auth.api-key"));
            case "oauth2" -> new OAuth2ClientCredentialsAuth(
                    baseUrl + config.get("auth.oauth.token-path"),
                    config.get("auth.oauth.client-id"),
                    config.get("auth.oauth.client-secret"));
            default -> throw new IllegalArgumentException(
                    "Unsupported auth.type '" + type + "'. Use none, basic, digest, bearer, api-key or oauth2.");
        };
    }
}
