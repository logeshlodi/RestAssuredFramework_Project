package io.github.logeshlodi.apiframework.framework.client;

import java.util.List;

import io.restassured.common.mapper.TypeRef;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/** Client for /users, showing a generic list mapped with {@link TypeRef}. */
public class UsersApiClient extends BaseApiClient {

    public UsersApiClient(RequestSpecification spec) {
        super(spec);
    }

    public Response getUser(String id) {
        return request().get("/users/{id}", id);
    }

    public List<UserSummary> listUsers() {
        return usersPage().data();
    }

    public Page<UserSummary> usersPage() {
        // Java erases generics at runtime, so ".as(Page.class)" would give Page<LinkedHashMap>.
        // The anonymous TypeRef subclass keeps the full type Page<UserSummary> for the JSON mapper.
        return request().get("/users").then().statusCode(200)
                .extract().as(new TypeRef<Page<UserSummary>>() { });
    }
}
