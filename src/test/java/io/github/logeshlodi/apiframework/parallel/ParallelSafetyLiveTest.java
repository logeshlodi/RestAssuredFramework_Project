package io.github.logeshlodi.apiframework.parallel;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.assertEquals;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.testng.annotations.AfterMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.framework.context.TestContext;
import io.github.logeshlodi.apiframework.live.PublicApis;
import io.restassured.http.ContentType;

/**
 * Live twin of {@link ParallelSafetyTest}: the same thread-safety checks over the internet.
 * Postman Echo returns the headers it received, so each thread can prove the server saw
 * <em>its</em> correlation id; JSONPlaceholder echoes each parallel data row's body.
 *
 * <p>Added December 2026. Twelve small calls only: this is a correctness check, never a load test
 * against a free public service. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class ParallelSafetyLiveTest {

    private final Set<String> idsSeenByServer = ConcurrentHashMap.newKeySet();

    @AfterMethod(alwaysRun = true)
    public void clearThreadState() {
        TestContext.clear();
    }

    @Test(groups = "live", threadPoolSize = 4, invocationCount = 12,
            description = "Twelve calls on four threads: each thread's correlation id comes back to that thread")
    public void eachThreadKeepsItsOwnCorrelationId() {
        String mine = TestContext.correlationId();
        TestContext.put("thread", Thread.currentThread().getName());
        String echoed = given().baseUri(PublicApis.POSTMAN_ECHO).header("X-Correlation-Id", mine)
                .get("/headers").then().statusCode(200).extract().path("headers.'x-correlation-id'");
        assertEquals(echoed, mine);
        assertEquals(TestContext.<String>get("thread"), Thread.currentThread().getName());
        idsSeenByServer.add(echoed);
    }

    @Test(groups = "live", dependsOnMethods = "eachThreadKeepsItsOwnCorrelationId",
            description = "No two invocations shared an id, so no state leaked between threads")
    public void everyInvocationUsedAUniqueId() {
        assertEquals(idsSeenByServer.size(), 12);
    }

    @DataProvider(name = "friends", parallel = true)
    public Object[][] friends() {
        return new Object[][] {
                {"601", "Asha"}, {"602", "Bilal"}, {"603", "Chen"}, {"604", "Divya"}
        };
    }

    @Test(groups = "live", dataProvider = "friends", description = "Data rows run in parallel; each builds and checks its own body")
    public void dataRowsRunInParallel(String ref, String firstName) {
        String body = """
                {"ref":"%s","firstName":"%s"}""".formatted(ref, firstName);
        given().baseUri(PublicApis.JSON_PLACEHOLDER).contentType(ContentType.JSON).body(body)
        .when().post("/posts")
        .then().statusCode(201)
                .body("ref", equalTo(ref))
                .body("firstName", equalTo(firstName));
    }
}
