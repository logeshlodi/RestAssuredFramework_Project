package io.github.logeshlodi.apiframework.service;

import static io.restassured.module.mockmvc.RestAssuredMockMvc.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;
import org.springframework.test.web.servlet.MockMvc;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.payments.PaymentsApplication;

import io.restassured.module.mockmvc.RestAssuredMockMvc;

/**
 * Module 12a: Rest Assured's MockMvc module tests the Spring controllers without
 * starting an HTTP server: same given/when/then syntax, millisecond-fast, ideal for
 * the many validation and error-format cases.
 *
 * <p>TestNG + Spring: extending {@link AbstractTestNGSpringContextTests} gives TestNG
 * classes the Spring test context (dependency injection, cached application context).
 */
@SpringBootTest(classes = PaymentsApplication.class)
@AutoConfigureMockMvc
public class PaymentsMockMvcTest extends AbstractTestNGSpringContextTests {

    @Autowired
    private MockMvc mockMvc;

    @BeforeClass
    public void useMockMvc() {
        RestAssuredMockMvc.mockMvc(mockMvc);
    }

    @Test(description = "A valid card payment is authorised with response code 00 and a masked card number")
    public void authorisesValidPayment() {
        given()
                .contentType("application/json")
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .body(TestCards.paymentJson("M-100", 249_900, "INR", TestCards.VISA))
        .when()
                .post("/api/payments")
        .then()
                .statusCode(201)
                .header("Location", startsWith("/api/payments/pay_"))
                .body("status", equalTo("AUTHORISED"))
                .body("responseCode", equalTo("00"))
                .body("maskedPan", equalTo("411111******1111"))
                .body("$", not(hasKey("cardNumber")));
    }

    @Test(description = "Bean Validation errors come back as RFC 9457 problem details, field by field")
    public void validationErrorsAreProblemDetails() {
        given()
                .contentType("application/json")
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .body(TestCards.paymentJson("", -5, "rupees", "12ab"))
        .when()
                .post("/api/payments")
        .then()
                .statusCode(400)
                .contentType("application/problem+json")
                .body("title", equalTo("Invalid request"))
                .body("errors.merchantId", equalTo("must not be blank"))
                .body("errors.amountMinor", equalTo("must be greater than 0"))
                .body("errors.currency", equalTo("must be a 3-letter ISO 4217 code"))
                .body("errors.cardNumber", equalTo("must be 13 to 19 digits"));
    }

    @Test(description = "Missing Idempotency-Key header is a 400")
    public void idempotencyKeyIsRequired() {
        given().contentType("application/json").body(TestCards.paymentJson("M-100", 100, "INR", TestCards.VISA))
        .when().post("/api/payments")
        .then().statusCode(400).body("detail", equalTo("Idempotency-Key header is required"));
    }

    @Test(description = "Luhn failure and unsupported currency are business rejections: 422 with a code")
    public void businessRulesGive422() {
        given().contentType("application/json").header("Idempotency-Key", UUID.randomUUID().toString())
                .body(TestCards.paymentJson("M-100", 100, "INR", TestCards.FAILS_LUHN))
        .when().post("/api/payments")
        .then().statusCode(422).body("code", equalTo("INVALID_CARD"));

        given().contentType("application/json").header("Idempotency-Key", UUID.randomUUID().toString())
                .body(TestCards.paymentJson("M-100", 100, "JPY", TestCards.VISA))
        .when().post("/api/payments")
        .then().statusCode(422).body("code", equalTo("UNSUPPORTED_CURRENCY"));
    }

    @Test(description = "Unknown payment id is a 404 problem")
    public void unknownPaymentIs404() {
        given().when().get("/api/payments/{id}", "pay_missing")
        .then().statusCode(404).body("title", equalTo("Payment not found"));
    }
}
