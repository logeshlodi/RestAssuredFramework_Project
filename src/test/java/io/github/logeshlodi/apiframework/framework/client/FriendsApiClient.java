package io.github.logeshlodi.apiframework.framework.client;

import io.github.logeshlodi.apiframework.payloads.PojoBodyData;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/**
 * Client for /friends. Two kinds of method:
 * <ul>
 *   <li>raw ({@code create}, {@code delete}) return the {@link Response}, so tests can assert
 *       on status codes and error bodies, including negative cases;</li>
 *   <li>typed ({@code getFriend}) check the happy-path status and return a model, so
 *       tests that only need the data stay short.</li>
 * </ul>
 */
public class FriendsApiClient extends BaseApiClient {

    private static final String FRIENDS = "/friends";
    private static final String FRIEND = "/friends/{id}";

    public FriendsApiClient(RequestSpecification spec) {
        super(spec);
    }

    public Response create(PojoBodyData friend) {
        return request().body(friend).post(FRIENDS);
    }

    public Response update(String id, PojoBodyData friend) {
        return request().body(friend).put(FRIEND, id);
    }

    public Response patch(String id, String partialJson) {
        return request().body(partialJson).patch(FRIEND, id);
    }

    public Response delete(String id) {
        return request().delete(FRIEND, id);
    }

    public Friend getFriend(String id) {
        return request().get(FRIEND, id).then().statusCode(200).extract().as(Friend.class);
    }
}
