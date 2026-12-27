package io.github.logeshlodi.apiframework.datadriven;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import java.io.IOException;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;

/**
 * Live twin of {@link DataDrivenTest}: the same three readers (JSON, CSV, Excel) feed rows
 * to JSONPlaceholder's {@code GET /users/{id}}.
 *
 * <p>Added December 2026. The rows live in {@code testdata/live-users.*}: JSONPlaceholder's
 * own users, so the expected names are the real API's data. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class DataDrivenLiveTest {

    @DataProvider(name = "usersFromJson")
    public Object[][] usersFromJson() throws IOException {
        return TestDataReaders.fromJson("/testdata/live-users.json");
    }

    @DataProvider(name = "usersFromCsv", parallel = true)
    public Object[][] usersFromCsv() throws IOException {
        return TestDataReaders.fromCsv("/testdata/live-users.csv");
    }

    @DataProvider(name = "usersFromExcel")
    public Object[][] usersFromExcel() throws IOException {
        return TestDataReaders.fromExcel("/testdata/live-users.xlsx");
    }

    @Test(groups = "live", dataProvider = "usersFromJson", description = "Rows from a JSON file")
    public void userNameFromJson(String userId, String expectedName) {
        verifyUser(userId, expectedName);
    }

    @Test(groups = "live", dataProvider = "usersFromCsv", description = "Rows from a CSV file (run in parallel)")
    public void userNameFromCsv(String userId, String expectedName) {
        verifyUser(userId, expectedName);
    }

    @Test(groups = "live", dataProvider = "usersFromExcel", description = "Rows from an Excel workbook via Apache POI")
    public void userNameFromExcel(String userId, String expectedName) {
        verifyUser(userId, expectedName);
    }

    private void verifyUser(String userId, String expectedName) {
        given().baseUri(PublicApis.JSON_PLACEHOLDER)
        .when()
                .get("/users/{id}", userId)
        .then()
                .statusCode(200)
                .body("id", equalTo(Integer.parseInt(userId))) // the real API returns a number, the fixture a string
                .body("name", equalTo(expectedName));
    }
}
