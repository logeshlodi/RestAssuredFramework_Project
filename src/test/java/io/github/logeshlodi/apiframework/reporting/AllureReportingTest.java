package io.github.logeshlodi.apiframework.reporting;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import java.io.IOException;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.support.LearningApiFixture;
import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Owner;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.http.ContentType;

/**
 * Module 13a: what a good Allure report shows, and how to get it.
 *
 * <ul>
 *   <li>Labels ({@code @Epic}, {@code @Feature}, {@code @Story}, {@code @Severity}, {@code @Owner})
 *       group tests in the report's Behaviors tab and let you filter by severity.</li>
 *   <li>{@link Allure#step(String, io.qameta.allure.Allure.ThrowableRunnableVoid)} breaks a test into
 *       readable steps. The lambda form needs no AspectJ agent, unlike {@code @Step}.</li>
 *   <li>Every Rest Assured call is attached automatically (request and response) by the global
 *       filter in {@code Framework/reporting/AllureRestAssuredSetup}.</li>
 *   <li>{@link Allure#attachment(String, String, String)} adds anything else: test data, a log, a screenshot.</li>
 * </ul>
 *
 * <p>Run {@code ./mvnw verify allure:report} and open
 * {@code target/site/allure-maven-plugin/index.html}, or {@code ./mvnw allure:serve}.
 */
@Epic("Learning API")
@Feature("Friends")
public class AllureReportingTest {

    private final LearningApiFixture api = new LearningApiFixture();

    @BeforeClass
    public void start() throws IOException {
        api.start();
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        api.close();
    }

    @Test
    @Story("Read a friend")
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Logesh")
    @Description("Reads friend 999 and checks the name, with each part shown as a step in the report.")
    public void readFriendInSteps() {
        String friendId = "999";
        Allure.parameter("friendId", friendId);

        var response = Allure.step("Request friend " + friendId, () ->
                given().baseUri(api.baseUrl()).accept(ContentType.JSON).get("/friends/{id}", friendId));

        Allure.step("Status is 200", () -> response.then().statusCode(200));
        Allure.step("First name is Arshbir", () -> response.then().body("firstName", equalTo("Arshbir")));
    }

    @Test
    @Story("Create a friend")
    @Severity(SeverityLevel.NORMAL)
    public void attachTestDataToTheReport() {
        String payload = """
                {"id":"501","firstName":"Report","lastName":"Example","age":30,"profession":"QA"}""";
        Allure.attachment("Test data: new friend", "application/json", payload);

        given().baseUri(api.baseUrl()).contentType(ContentType.JSON).body(payload)
        .when().post("/friends")
        .then().statusCode(201);
    }
}
