package io.github.logeshlodi.apiframework.service.contract;

import static io.restassured.RestAssured.given;

import io.restassured.http.ContentType;

/**
 * The consumer side of the contract: a tiny client that a checkout app would use to call
 * the payments service. It reads only the fields it needs (tolerant reader), which is
 * exactly what the Pact contract records.
 */
public class CheckoutPaymentsClient {

    public record PaymentView(String id, String status, String responseCode, long amountMinor) { }

    private final String baseUrl;

    public CheckoutPaymentsClient(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public PaymentView getPayment(String id) {
        var json = given().baseUri(baseUrl).accept("application/json")
                .get("/api/payments/{id}", id)
                .then().statusCode(200).extract().jsonPath();
        return new PaymentView(json.getString("id"), json.getString("status"), json.getString("responseCode"),
                json.getLong("amountMinor"));
    }

    public PaymentView authorise(String idempotencyKey, String merchantId, long amountMinor, String currency, String cardNumber) {
        var json = given().baseUri(baseUrl).contentType(ContentType.JSON).accept("application/json")
                .header("Idempotency-Key", idempotencyKey)
                .body("""
                        {"merchantId":"%s","amountMinor":%d,"currency":"%s","cardNumber":"%s"}"""
                        .formatted(merchantId, amountMinor, currency, cardNumber))
                .post("/api/payments")
                .then().statusCode(201).extract().jsonPath();
        return new PaymentView(json.getString("id"), json.getString("status"), json.getString("responseCode"),
                json.getLong("amountMinor"));
    }
}
