package io.github.logeshlodi.apiframework.reporting;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;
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
 * Live twin of {@link AllureReportingTest}: the same labels, steps and attachments on calls to
 * JSONPlaceholder, so the Allure report of a live run shows real request/response pairs.
 *
 * <p>Added December 2026. Run with {@code ./mvnw verify -Plive}, then {@code ./mvnw allure:report}.
 */
@Epic("Public practice APIs")
@Feature("Posts")
@Test(groups = "live")
public class AllureReportingLiveTest {

    @Test(groups = "live")
    @Story("Read a post")
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Logesh")
    @Description("Reads post 1 from JSONPlaceholder and checks its author, with each part shown as a step in the report.")
    public void readPostInSteps() {
        int postId = 1;
        Allure.parameter("postId", postId);
        var response = Allure.step("Request post " + postId, () ->
                given().baseUri(PublicApis.JSON_PLACEHOLDER).accept(ContentType.JSON).get("/posts/{id}", postId));
        Allure.step("Status is 200", () -> response.then().statusCode(200));
        Allure.step("Written by user 1", () -> response.then().body("userId", equalTo(1)));
    }

    @Test(groups = "live")
    @Story("Create a post")
    @Severity(SeverityLevel.NORMAL)
    public void attachTestDataToTheReport() {
        String payload = """
                {"userId":1,"title":"Report example","body":"Attached to the Allure report"}""";
        Allure.attachment("Test data: new post", "application/json", payload);
        given().baseUri(PublicApis.JSON_PLACEHOLDER).contentType(ContentType.JSON).body(payload)
        .when().post("/posts")
        .then().statusCode(201).body("id", equalTo(101));
    }
}
