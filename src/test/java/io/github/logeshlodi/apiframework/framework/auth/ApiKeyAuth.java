package io.github.logeshlodi.apiframework.framework.auth;

import io.restassured.specification.RequestSpecification;

/** An API key in a header; the header name differs between APIs, so it is a parameter. */
public final class ApiKeyAuth implements AuthStrategy {

    private final String headerName;
    private final String apiKey;

    public ApiKeyAuth(String headerName, String apiKey) {
        this.headerName = headerName;
        this.apiKey = apiKey;
    }

    @Override
    public RequestSpecification apply(RequestSpecification request) {
        return request.header(headerName, apiKey);
    }

    @Override
    public String name() {
        return "ApiKey(" + headerName + ")";
    }
}
