package io.github.logeshlodi.apiframework.framework.spec;

import io.github.logeshlodi.apiframework.framework.auth.AuthStrategy;
import io.github.logeshlodi.apiframework.framework.filters.CorrelationIdFilter;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;

/**
 * <b>Factory</b> for request and response specifications, so every client shares one
 * definition of "a normal request to this API" (base URI, JSON, correlation id, auth,
 * logging on failure) instead of each test re-creating it.
 */
public final class SpecFactory {

    private SpecFactory() {
    }

    public static RequestSpecification requestSpec(String baseUrl, AuthStrategy auth) {
        RequestSpecification spec = new RequestSpecBuilder()
                .setBaseUri(baseUrl)
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilter(new CorrelationIdFilter())
                .build()
                .log().ifValidationFails();
        return auth.apply(spec);
    }

    public static ResponseSpecification status(int statusCode) {
        return new ResponseSpecBuilder().expectStatusCode(statusCode).build();
    }

    public static ResponseSpecification jsonOk() {
        return new ResponseSpecBuilder().expectStatusCode(200).expectContentType(ContentType.JSON).build();
    }
}
