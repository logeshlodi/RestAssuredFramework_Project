package io.github.logeshlodi.apiframework.advanced;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.json.JSONArray;
import org.json.JSONObject;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.support.LearningApiFixture;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/**
 * Data-driven API tests using CSV, JSON and an in-memory Excel workbook.
 *
 * <p>Second approach (from Logesh's laptop work). {@code DataDriven.DataDrivenTest} covers the
 * same topic with a shared {@code TestDataReaders} helper, Jackson and a committed
 * {@code testdata/users.xlsx}. This class keeps each reader next to its data provider, reads JSON
 * with {@code org.json}, and builds the Excel workbook in memory, so no binary file is committed.
 * Its data lives in {@code src/test/resources/data/}.
 */
public class ExternalDataApiTest {

    private final LearningApiFixture apiFixture = new LearningApiFixture();
    private RequestSpecification requestSpec;

    @BeforeClass
    public void startFixture() throws IOException {
        apiFixture.start();
        requestSpec = new RequestSpecBuilder().setBaseUri(apiFixture.baseUrl()).setAccept(ContentType.JSON).build();
    }

    @AfterClass(alwaysRun = true)
    public void stopFixture() {
        apiFixture.close();
    }

    @DataProvider(name = "csvUsers")
    public Object[][] csvUsers() throws IOException {
        List<Object[]> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource("data/users.csv"), StandardCharsets.UTF_8))) {
            reader.readLine(); // header
            String line;
            while ((line = reader.readLine()) != null) {
                String[] values = line.split(",", -1);
                rows.add(new Object[] { values[0], values[1] });
            }
        }
        return rows.toArray(Object[][]::new);
    }

    @Test(dataProvider = "csvUsers", description = "CSV-driven API assertions")
    public void validatesUsersFromCsv(String id, String expectedName) {
        assertUser(id, expectedName);
    }

    @DataProvider(name = "jsonUsers")
    public Object[][] jsonUsers() throws IOException {
        String content;
        try (InputStream input = resource("data/users.json")) {
            content = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        JSONArray users = new JSONArray(content);
        Object[][] rows = new Object[users.length()][2];
        for (int index = 0; index < users.length(); index++) {
            JSONObject user = users.getJSONObject(index);
            rows[index] = new Object[] { user.getString("id"), user.getString("expectedName") };
        }
        return rows;
    }

    @Test(dataProvider = "jsonUsers", description = "JSON-driven API assertions")
    public void validatesUsersFromJson(String id, String expectedName) {
        assertUser(id, expectedName);
    }

    @Test(description = "Creates and reads a minimal Excel data source with Apache POI")
    public void createsAndReadsExcelData() throws IOException {
        byte[] workbookBytes;
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Users");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("id");
            header.createCell(1).setCellValue("expectedName");
            Row user = sheet.createRow(1);
            user.createCell(0).setCellValue("77");
            user.createCell(1).setCellValue("Interview User");
            workbook.write(output);
            workbookBytes = output.toByteArray();
        }

        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(workbookBytes))) {
            Row user = workbook.getSheet("Users").getRow(1);
            assertUser(user.getCell(0).getStringCellValue(), user.getCell(1).getStringCellValue());
        }
    }

    private void assertUser(String id, String expectedName) {
        given().spec(requestSpec)
        .when()
                .get("/users/{id}", id)
        .then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("name", equalTo(expectedName));
    }

    private static InputStream resource(String name) {
        InputStream input = ExternalDataApiTest.class.getClassLoader().getResourceAsStream(name);
        if (input == null) {
            throw new IllegalStateException("Missing test resource: " + name);
        }
        return input;
    }
}
