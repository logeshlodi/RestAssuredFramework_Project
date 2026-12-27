package io.github.logeshlodi.apiframework.datadriven;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import java.io.IOException;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.support.LearningApiFixture;

/**
 * Module 6: data-driven testing with TestNG {@code @DataProvider}.
 *
 * <p>The same test runs once per row. The three providers read the same data from
 * JSON, CSV and Excel files under src/test/resources/testdata, so you can compare
 * the formats. JSON suits nested data, CSV suits large flat lists and diffs well
 * in Git, Excel suits data maintained by non-developers.
 *
 * <p>{@code parallel = true} on a provider runs the rows concurrently; it is safe here
 * because each row only reads data.
 */
public class DataDrivenTest {

    private final LearningApiFixture api = new LearningApiFixture();

    @BeforeClass
    public void start() throws IOException {
        api.start();
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        api.close();
    }

    @DataProvider(name = "usersFromJson")
    public Object[][] usersFromJson() throws IOException {
        return TestDataReaders.fromJson("/testdata/users.json");
    }

    @DataProvider(name = "usersFromCsv", parallel = true)
    public Object[][] usersFromCsv() throws IOException {
        return TestDataReaders.fromCsv("/testdata/users.csv");
    }

    @DataProvider(name = "usersFromExcel")
    public Object[][] usersFromExcel() throws IOException {
        return TestDataReaders.fromExcel("/testdata/users.xlsx");
    }

    @Test(dataProvider = "usersFromJson", description = "Rows from a JSON file")
    public void userNameFromJson(String userId, String expectedName) {
        verifyUser(userId, expectedName);
    }

    @Test(dataProvider = "usersFromCsv", description = "Rows from a CSV file (run in parallel)")
    public void userNameFromCsv(String userId, String expectedName) {
        verifyUser(userId, expectedName);
    }

    @Test(dataProvider = "usersFromExcel", description = "Rows from an Excel workbook via Apache POI")
    public void userNameFromExcel(String userId, String expectedName) {
        verifyUser(userId, expectedName);
    }

    private void verifyUser(String userId, String expectedName) {
        given().baseUri(api.baseUrl())
        .when()
                .get("/users/{id}", userId)
        .then()
                .statusCode(200)
                .body("id", equalTo(userId))
                .body("name", equalTo(expectedName));
    }
}
