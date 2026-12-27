package io.github.logeshlodi.apiframework.files;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;
import static org.testng.Assert.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;

import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.restassured.builder.MultiPartSpecBuilder;
import io.restassured.response.Response;

/**
 * Live twin of {@link FileTransferTest}: a binary download (httpbin.org's PNG), a text download
 * (httpbin.org's robots.txt) and a two-part multipart upload to Postman Echo, which echoes
 * every part it received.
 *
 * <p>Added December 2026. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class FileTransferLiveTest {

    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final byte[] PNG_SIGNATURE = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' };

    private byte[] workbook;

    @BeforeClass(alwaysRun = true)
    public void readWorkbook() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/testdata/users.xlsx")) {
            workbook = in.readAllBytes();
        }
    }

    @Test(groups = "live", description = "Binary download: content type, length, file signature and a stable SHA-256")
    public void downloadsBinaryFile() throws NoSuchAlgorithmException {
        Response response = given().baseUri(PublicApis.HTTPBIN).when().get("/image/png");
        response.then().statusCode(200).contentType("image/png");
        byte[] downloaded = response.asByteArray();

        assertEquals(Arrays.copyOf(downloaded, PNG_SIGNATURE.length), PNG_SIGNATURE, "starts with the PNG signature");
        String lengthHeader = response.getHeader("Content-Length");
        if (lengthHeader != null) {
            assertEquals(downloaded.length, Integer.parseInt(lengthHeader), "every byte arrived");
        }
        byte[] again = given().baseUri(PublicApis.HTTPBIN).get("/image/png").then().statusCode(200).extract().asByteArray();
        assertEquals(sha256(again), sha256(downloaded), "the same file twice gives the same checksum");
    }

    @Test(groups = "live", description = "Text download: read the file and check its lines")
    public void downloadsTextFile() {
        String text = given().baseUri(PublicApis.HTTPBIN).when().get("/robots.txt")
                .then().statusCode(200).contentType(startsWith("text/plain")).extract().asString();
        String[] lines = text.strip().split("\n");
        assertEquals(lines.length, 2);
        assertEquals(lines[0].strip(), "User-agent: *");
        assertEquals(lines[1].strip(), "Disallow: /deny");
    }

    @Test(groups = "live", description = "Multipart upload with a JSON part and a file part")
    public void uploadsJsonAndFileParts() {
        String metadata = "{\"type\":\"KYC\",\"customerId\":\"C-42\"}";
        given().baseUri(PublicApis.POSTMAN_ECHO)
                // A String part has no file name, so the server reads it as a form field.
                .multiPart(new MultiPartSpecBuilder(metadata).controlName("metadata").mimeType("application/json").build())
                .multiPart("file", "users.xlsx", workbook, XLSX)
        .when()
                .post("/post")
        .then()
                .statusCode(200)
                .body("form.metadata", equalTo(metadata))
                .body("files.'users.xlsx'", startsWith("data:"));
    }

    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
