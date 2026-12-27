package io.github.logeshlodi.apiframework.parallel;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotEquals;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.framework.context.TestContext;
import io.github.logeshlodi.apiframework.support.LearningApiFixture;
import io.restassured.http.ContentType;

/**
 * Module 13b: tests that stay correct when TestNG runs them on several threads.
 *
 * <ul>
 *   <li>{@code threadPoolSize} + {@code invocationCount} runs one method many times at once,
 *       a quick way to find shared state.</li>
 *   <li>{@code @DataProvider(parallel = true)} runs each data row on its own thread.</li>
 *   <li>Each thread keeps its correlation id in {@link TestContext} (a {@code ThreadLocal}) and
 *       checks the server saw <em>its</em> id, not a neighbour's.</li>
 *   <li>Results from all threads go into a thread-safe {@link ConcurrentHashMap#newKeySet()}.</li>
 * </ul>
 *
 * <p>The whole suite can also run classes in parallel: {@code ./mvnw verify -Pparallel}.
 */
public class ParallelSafetyTest {

    private final LearningApiFixture api = new LearningApiFixture();
    private final Set<String> idsSeenByServer = ConcurrentHashMap.newKeySet();

    @BeforeClass
    public void start() throws IOException {
        api.start();
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        api.close();
    }

    @AfterMethod(alwaysRun = true)
    public void clearThreadState() {
        TestContext.clear();
    }

    @Test(threadPoolSize = 4, invocationCount = 12,
            description = "Twelve calls on four threads: each thread's correlation id comes back to that thread")
    public void eachThreadKeepsItsOwnCorrelationId() {
        String mine = TestContext.correlationId();
        TestContext.put("thread", Thread.currentThread().getName());

        String echoed = given().baseUri(api.baseUrl()).header("X-Correlation-Id", mine)
                .get("/debug/headers").then().statusCode(200).extract().path("correlationId");

        assertEquals(echoed, mine);
        assertEquals(TestContext.<String>get("thread"), Thread.currentThread().getName());
        idsSeenByServer.add(echoed);
    }

    @Test(dependsOnMethods = "eachThreadKeepsItsOwnCorrelationId",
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

    @Test(dataProvider = "friends", description = "Data rows run in parallel; each builds and checks its own body")
    public void dataRowsRunInParallel(String id, String firstName) {
        String body = """
                {"id":"%s","firstName":"%s"}""".formatted(id, firstName);

        given().baseUri(api.baseUrl()).contentType(ContentType.JSON).body(body)
        .when().post("/echo")
        .then().statusCode(200)
                .body("id", equalTo(id))
                .body("firstName", equalTo(firstName));
    }

    @Test(description = "After clear(), the next test on this thread starts with fresh state")
    public void clearGivesTheNextTestFreshState() {
        String first = TestContext.correlationId();
        TestContext.clear();
        assertNotEquals(TestContext.correlationId(), first);
    }
}
