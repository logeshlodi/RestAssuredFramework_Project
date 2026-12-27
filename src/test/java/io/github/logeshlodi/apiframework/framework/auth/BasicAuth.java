package io.github.logeshlodi.apiframework.framework.auth;

import io.restassured.specification.RequestSpecification;

/** HTTP Basic: base64(username:password) in the Authorization header, sent up front (preemptive). */
public final class BasicAuth implements AuthStrategy {

    private final String username;
    private final String password;

    public BasicAuth(String username, String password) {
        this.username = username;
        this.password = password;
    }

    @Override
    public RequestSpecification apply(RequestSpecification request) {
        return request.auth().preemptive().basic(username, password);
    }

    @Override
    public String name() {
        return "Basic(" + username + ")";
    }
}
