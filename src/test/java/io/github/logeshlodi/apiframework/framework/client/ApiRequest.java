package io.github.logeshlodi.apiframework.framework.client;

import static io.restassured.RestAssured.given;

import java.util.LinkedHashMap;
import java.util.Map;

import io.github.logeshlodi.apiframework.framework.auth.AuthStrategy;
import io.github.logeshlodi.apiframework.framework.auth.NoAuth;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/**
 * <b>Builder</b> with a <b>fluent interface</b> for one-off requests: each method returns
 * {@code this}, so a request reads like a sentence and optional parts are simply left out.
 *
 * <pre>{@code
 * Response response = ApiRequest.on(spec)
 *         .path("/users/{id}").pathParam("id", "42")
 *         .query("include", "roles")
 *         .expectStatus(200)
 *         .get();
 * }</pre>
 *
 * Rest Assured's own {@code given()} is itself a fluent builder; this class shows how one
 * is written, and adds a mandatory expected status so no call goes unchecked.
 */
public final class ApiRequest {

    private final RequestSpecification spec;
    private final Map<String, Object> pathParams = new LinkedHashMap<>();
    private final Map<String, Object> queryParams = new LinkedHashMap<>();
    private final Map<String, String> headers = new LinkedHashMap<>();
    private String path = "/";
    private Object body;
    private AuthStrategy auth = new NoAuth();
    private int expectedStatus = 200;

    private ApiRequest(RequestSpecification spec) {
        this.spec = spec;
    }

    public static ApiRequest on(RequestSpecification spec) {
        return new ApiRequest(spec);
    }

    public ApiRequest path(String path) {
        this.path = path;
        return this;
    }

    public ApiRequest pathParam(String name, Object value) {
        pathParams.put(name, value);
        return this;
    }

    public ApiRequest query(String name, Object value) {
        queryParams.put(name, value);
        return this;
    }

    public ApiRequest header(String name, String value) {
        headers.put(name, value);
        return this;
    }

    public ApiRequest body(Object body) {
        this.body = body;
        return this;
    }

    public ApiRequest auth(AuthStrategy auth) {
        this.auth = auth;
        return this;
    }

    public ApiRequest expectStatus(int expectedStatus) {
        this.expectedStatus = expectedStatus;
        return this;
    }

    public Response get() {
        return send("GET");
    }

    public Response post() {
        return send("POST");
    }

    public Response put() {
        return send("PUT");
    }

    public Response delete() {
        return send("DELETE");
    }

    private Response send(String method) {
        RequestSpecification request = auth.apply(given().spec(spec))
                .pathParams(pathParams)
                .queryParams(queryParams)
                .headers(headers);
        if (body != null) {
            request.body(body);
        }
        Response response = request.request(method, path);
        response.then().statusCode(expectedStatus);
        return response;
    }
}
