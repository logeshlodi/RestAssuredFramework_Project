package io.github.logeshlodi.apiframework.service;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.testng.Assert.assertEquals;

import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.payments.PaymentsApplication;

import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/**
 * Module 12b: end-to-end over real HTTP (random port) plus database checks.
 *
 * <p>API + DB validation is common in payments testing: the API said "authorised",
 * but did the row land with the right amount, currency and masked card? The test reads
 * the table with {@link JdbcTemplate}, independent of the service's own JPA code.
 */
@SpringBootTest(classes = PaymentsApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class PaymentsApiIT extends AbstractTestNGSpringContextTests {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    private RequestSpecification spec;

    @BeforeClass
    public void buildSpec() {
        spec = new RequestSpecBuilder().setBaseUri("http://localhost").setPort(port)
                .setContentType(ContentType.JSON).setAccept(ContentType.JSON).build();
    }

    private String create(String key, String body) {
        return given().spec(spec).header("Idempotency-Key", key).body(body)
                .post("/api/payments").then().statusCode(201).extract().path("id");
    }

    @Test(description = "API says authorised, and the database row agrees")
    public void paymentIsPersistedCorrectly() {
        String id = create(UUID.randomUUID().toString(), TestCards.paymentJson("M-DB", 125_050, "INR", TestCards.MASTERCARD));

        Map<String, Object> row = jdbc.queryForMap(
                "select merchant_id, amount_minor, currency, masked_pan, status, response_code from payments where id = ?", id);

        assertEquals(row.get("MERCHANT_ID"), "M-DB");
        assertEquals(((Number) row.get("AMOUNT_MINOR")).longValue(), 125_050L);
        assertEquals(row.get("CURRENCY"), "INR");
        assertEquals(row.get("MASKED_PAN"), "555555******4444", "only the masked PAN is stored");
        assertEquals(row.get("STATUS"), "AUTHORISED");
        assertEquals(row.get("RESPONSE_CODE"), "00");
    }

    @Test(description = "Same Idempotency-Key twice: one row, the replay returns the original")
    public void idempotentReplayDoesNotDuplicate() {
        String key = "order-" + UUID.randomUUID();
        String body = TestCards.paymentJson("M-IDEM", 50_000, "INR", TestCards.VISA);
        String id = create(key, body);

        given().spec(spec).header("Idempotency-Key", key).body(body)
        .when().post("/api/payments")
        .then().statusCode(200).header("Idempotent-Replayed", "true").body("id", equalTo(id));

        Integer rows = jdbc.queryForObject("select count(*) from payments where idempotency_key = ?", Integer.class, key);
        assertEquals(rows, Integer.valueOf(1));
    }

    @Test(description = "Large amount is declined with ISO 8583 response code 51")
    public void largeAmountIsDeclined() {
        String id = create(UUID.randomUUID().toString(), TestCards.paymentJson("M-BIG", 10_000_001, "INR", TestCards.VISA));
        given().spec(spec).when().get("/api/payments/{id}", id)
        .then().statusCode(200).body("status", equalTo("DECLINED")).body("responseCode", equalTo("51"));
    }

    @Test(description = "Pagination over a merchant's payments")
    public void listsMerchantPaymentsInPages() {
        String merchant = "M-PAGE-" + UUID.randomUUID().toString().substring(0, 6);
        for (int i = 1; i <= 5; i++) {
            create(UUID.randomUUID().toString(), TestCards.paymentJson(merchant, i * 100L, "USD", TestCards.VISA));
        }
        given().spec(spec).queryParam("merchantId", merchant).queryParam("page", 1).queryParam("size", 2)
        .when().get("/api/payments")
        .then().statusCode(200)
                .body("items", hasSize(2))
                .body("totalItems", equalTo(5))
                .body("totalPages", equalTo(3))
                .body("page", equalTo(1));
    }
}
