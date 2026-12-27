package io.github.logeshlodi.apiframework.framework.auth;

import io.restassured.specification.RequestSpecification;

/** Null Object: a strategy that does nothing, so callers never need an "if (auth != null)" check. */
public final class NoAuth implements AuthStrategy {

    @Override
    public RequestSpecification apply(RequestSpecification request) {
        return request;
    }
}
