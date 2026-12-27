package io.github.logeshlodi.apiframework.files;

import static com.github.tomakehurst.wiremock.client.WireMock.aMultipart;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.binaryEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;

/**
 * Module 11e: downloading files (check type, file name and checksum, not just "200")
 * and multipart uploads with several parts (a JSON part plus a file).
 */
public class FileTransferTest {

    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private WireMockServer wireMock;
    private byte[] workbook;

    @BeforeClass
    public void start() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/testdata/users.xlsx")) {
            workbook = in.readAllBytes();
        }
        wireMock = new WireMockServer(options().dynamicPort());
        wireMock.start();

        wireMock.stubFor(WireMock.get(urlEqualTo("/reports/users.xlsx"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", XLSX)
                        .withHeader("Content-Disposition", "attachment; filename=\"users.xlsx\"")
                        .withBody(workbook)));
        wireMock.stubFor(WireMock.get(urlEqualTo("/reports/statement.csv"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "text/csv; charset=UTF-8")
                        .withBody("date,amount\n2026-12-01,1200.50\n2026-12-02,-300.00\n")));

        // Only a request with BOTH parts, each with the expected content, gets 201.
        wireMock.stubFor(WireMock.post(urlEqualTo("/documents"))
                .withMultipartRequestBody(aMultipart().withName("metadata")
                        .withBody(equalToJson("{\"type\":\"KYC\",\"customerId\":\"C-42\"}")))
                .withMultipartRequestBody(aMultipart().withName("file").withBody(binaryEqualTo(workbook)))
                .willReturn(aResponse().withStatus(201).withHeader("Content-Type", "application/json")
                        .withBody("{\"documentId\":\"doc-9\"}")));
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        wireMock.stop();
    }

    @Test(description = "Binary download: content type, file name and SHA-256 checksum")
    public void downloadsBinaryFile() throws NoSuchAlgorithmException {
        byte[] downloaded = given().baseUri(wireMock.baseUrl())
        .when()
                .get("/reports/users.xlsx")
        .then()
                .statusCode(200)
                .contentType(XLSX)
                .header("Content-Disposition", containsString("filename=\"users.xlsx\""))
                .extract().asByteArray();

        assertEquals(sha256(downloaded), sha256(workbook), "the downloaded file is byte-for-byte the original");
    }

    @Test(description = "Text download: read the CSV and check its rows")
    public void downloadsCsv() {
        String csv = given().baseUri(wireMock.baseUrl()).when().get("/reports/statement.csv")
                .then().statusCode(200).extract().asString();
        String[] lines = csv.strip().split("\n");

        assertEquals(lines.length, 3);
        assertEquals(lines[0], "date,amount");
        double total = java.util.Arrays.stream(lines).skip(1).mapToDouble(line -> Double.parseDouble(line.split(",")[1])).sum();
        assertEquals(total, 900.50, 0.001);
    }

    @Test(description = "Multipart upload with a JSON part and a file part")
    public void uploadsJsonAndFileParts() {
        given().baseUri(wireMock.baseUrl())
                .multiPart("metadata", "metadata.json", "{\"type\":\"KYC\",\"customerId\":\"C-42\"}".getBytes(StandardCharsets.UTF_8), "application/json")
                .multiPart("file", "users.xlsx", workbook, XLSX)
        .when()
                .post("/documents")
        .then()
                .statusCode(201)
                .body("documentId", equalTo("doc-9"));
    }

    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
