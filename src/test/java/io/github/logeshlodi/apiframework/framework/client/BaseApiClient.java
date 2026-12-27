package io.github.logeshlodi.apiframework.framework.client;

import static io.restassured.RestAssured.given;

import io.restassured.specification.RequestSpecification;

/**
 * Base class for <b>API client (Service Object)</b> classes: one class per API resource,
 * one method per operation, the same way Page Objects wrap web pages.
 *
 * <p>Tests then read as business steps ({@code friends.create(friend)}) and when an
 * endpoint changes, only its client changes, not every test (Single Responsibility, DRY).
 * The specification is injected through the constructor (dependency injection), so the
 * same client works against the local fixture, QA or stage.
 */
public abstract class BaseApiClient {

    private final RequestSpecification spec;

    protected BaseApiClient(RequestSpecification spec) {
        this.spec = spec;
    }

    /** A fresh request built on the shared spec. Never reuse a RequestSpecification across calls. */
    protected RequestSpecification request() {
        return given().spec(spec);
    }
}
