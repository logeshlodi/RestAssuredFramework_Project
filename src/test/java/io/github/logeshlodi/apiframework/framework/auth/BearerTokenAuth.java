package io.github.logeshlodi.apiframework.framework.auth;

import io.restassured.specification.RequestSpecification;

/** A static bearer token, for example a personal access token supplied by CI. */
public final class BearerTokenAuth implements AuthStrategy {

    private final String token;

    public BearerTokenAuth(String token) {
        this.token = token;
    }

    @Override
    public RequestSpecification apply(RequestSpecification request) {
        return request.header("Authorization", "Bearer " + token);
    }

    @Override
    public String name() {
        return "Bearer";
    }
}
