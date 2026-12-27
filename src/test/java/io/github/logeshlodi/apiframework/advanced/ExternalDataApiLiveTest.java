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
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;

/**
 * Live twin of {@link ExternalDataApiTest}: CSV, JSON and an in-memory Excel workbook drive
 * calls to JSONPlaceholder's {@code GET /users/{id}}.
 *
 * <p>Added December 2026. The rows are in {@code data/live-users.csv} and
 * {@code data/live-users.json}, with JSONPlaceholder's real user names. Run with
 * {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class ExternalDataApiLiveTest {

    @DataProvider(name = "csvUsers")
    public Object[][] csvUsers() throws IOException {
        List<Object[]> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource("data/live-users.csv"), StandardCharsets.UTF_8))) {
            reader.readLine(); // header
            String line;
            while ((line = reader.readLine()) != null) {
                String[] values = line.split(",", -1);
                rows.add(new Object[] { values[0], values[1] });
            }
        }
        return rows.toArray(Object[][]::new);
    }

    @Test(groups = "live", dataProvider = "csvUsers", description = "CSV-driven API assertions")
    public void validatesUsersFromCsv(String id, String expectedName) {
        assertUser(id, expectedName);
    }

    @DataProvider(name = "jsonUsers")
    public Object[][] jsonUsers() throws IOException {
        String content;
        try (InputStream input = resource("data/live-users.json")) {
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

    @Test(groups = "live", dataProvider = "jsonUsers", description = "JSON-driven API assertions")
    public void validatesUsersFromJson(String id, String expectedName) {
        assertUser(id, expectedName);
    }

    @Test(groups = "live", description = "Creates and reads a minimal Excel data source with Apache POI")
    public void createsAndReadsExcelData() throws IOException {
        byte[] workbookBytes;
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Users");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("id");
            header.createCell(1).setCellValue("expectedName");
            Row user = sheet.createRow(1);
            user.createCell(0).setCellValue("7");
            user.createCell(1).setCellValue("Kurtis Weissnat");
            workbook.write(output);
            workbookBytes = output.toByteArray();
        }

        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(workbookBytes))) {
            Row user = workbook.getSheet("Users").getRow(1);
            assertUser(user.getCell(0).getStringCellValue(), user.getCell(1).getStringCellValue());
        }
    }

    private void assertUser(String id, String expectedName) {
        given().baseUri(PublicApis.JSON_PLACEHOLDER)
        .when()
                .get("/users/{id}", id)
        .then()
                .statusCode(200)
                .body("id", equalTo(Integer.parseInt(id)))
                .body("name", equalTo(expectedName));
    }

    private static InputStream resource(String name) {
        InputStream input = ExternalDataApiLiveTest.class.getClassLoader().getResourceAsStream(name);
        if (input == null) {
            throw new IllegalStateException("Missing test resource: " + name);
        }
        return input;
    }
}
