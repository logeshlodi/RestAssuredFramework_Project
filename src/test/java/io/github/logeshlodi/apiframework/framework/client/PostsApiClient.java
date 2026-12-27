package io.github.logeshlodi.apiframework.framework.client;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.restassured.common.mapper.TypeRef;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/**
 * Client for JSONPlaceholder's /posts (https://jsonplaceholder.typicode.com), the live
 * counterpart of {@link FriendsApiClient}: the same Service Object pattern on a real public API.
 * Added December 2026 for {@code DesignPatterns.ApiClientPatternLiveTest}.
 */
public class PostsApiClient extends BaseApiClient {

    public PostsApiClient(RequestSpecification spec) {
        super(spec);
    }

    /** Raw method: the caller checks the status (used for negative cases). */
    public Response create(Post post) {
        // Send only the fields a client chooses; the server assigns the id.
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("userId", post.userId());
        body.put("title", post.title());
        body.put("body", post.body());
        return request().contentType(ContentType.JSON).body(body).post("/posts");
    }

    public Response getRaw(int id) {
        return request().get("/posts/{id}", id);
    }

    /** Typed method: asserts success and returns a record. */
    public Post getPost(int id) {
        return getRaw(id).then().statusCode(200).extract().as(Post.class);
    }

    public Response update(int id, Post post) {
        return request().contentType(ContentType.JSON).body(post).put("/posts/{id}", id);
    }

    public Response patch(int id, String jsonFields) {
        return request().contentType(ContentType.JSON).body(jsonFields).patch("/posts/{id}", id);
    }

    public Response delete(int id) {
        return request().delete("/posts/{id}", id);
    }

    public List<Post> postsByUser(int userId) {
        return request().queryParam("userId", userId).get("/posts").then().statusCode(200)
                .extract().as(new TypeRef<List<Post>>() { });
    }
}
