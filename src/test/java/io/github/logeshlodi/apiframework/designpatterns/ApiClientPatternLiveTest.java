package io.github.logeshlodi.apiframework.designpatterns;

import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.util.List;

import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.framework.auth.NoAuth;
import io.github.logeshlodi.apiframework.framework.client.Post;
import io.github.logeshlodi.apiframework.framework.client.PostsApiClient;
import io.github.logeshlodi.apiframework.framework.spec.SpecFactory;
import io.github.logeshlodi.apiframework.live.PublicApis;

/**
 * Live twin of {@link ApiClientPatternTest}: the API client (Service Object) pattern on
 * JSONPlaceholder's /posts, through {@link PostsApiClient} and the same {@link SpecFactory}.
 *
 * <p>Added December 2026. JSONPlaceholder simulates writes (nothing is stored), so a created
 * post answers with id 101 but cannot be read back; the read uses an existing post instead.
 * Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class ApiClientPatternLiveTest {

    private PostsApiClient posts;

    @BeforeClass(alwaysRun = true)
    public void createClient() {
        posts = new PostsApiClient(SpecFactory.requestSpec(PublicApis.JSON_PLACEHOLDER, new NoAuth()));
    }

    @Test(groups = "live", description = "Create through the client, read back as a typed record")
    public void createAndReadPost() {
        int id = posts.create(new Post(1, null, "Service Objects", "One class per resource"))
                .then().statusCode(201).body("title", equalTo("Service Objects")).extract().path("id");
        assertEquals(id, 101, "JSONPlaceholder's simulated new id");

        Post existing = posts.getPost(1);
        assertEquals(existing.userId(), Integer.valueOf(1));
        assertTrue(existing.title().startsWith("sunt aut facere"), existing.title());
    }

    @Test(groups = "live", description = "PUT and PATCH through the client")
    public void updatePost() {
        posts.update(1, new Post(1, 1, "Updated title", "Updated body"))
                .then().statusCode(200).body("title", equalTo("Updated title"));
        posts.patch(1, "{\"title\":\"Patched title\"}")
                .then().statusCode(200).body("title", equalTo("Patched title")).body("userId", equalTo(1));
    }

    @Test(groups = "live", description = "Negative case: the raw method exposes the error response")
    public void unknownPostIsNotFound() {
        posts.getRaw(0).then().statusCode(404);
    }

    @Test(groups = "live", description = "Delete through the client")
    public void deletePost() {
        posts.delete(1).then().statusCode(200);
    }

    @Test(groups = "live", description = "Generic List<Post> mapped with TypeRef")
    public void listPostsAsTypedRecords() {
        List<Post> mine = posts.postsByUser(1);
        assertEquals(mine.size(), 10);
        assertTrue(mine.stream().allMatch(post -> post.userId() == 1));
    }
}
