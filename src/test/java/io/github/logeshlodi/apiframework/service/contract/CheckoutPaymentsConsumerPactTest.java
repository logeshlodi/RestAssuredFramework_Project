package io.github.logeshlodi.apiframework.service.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;

/**
 * Module 12e, consumer side of consumer-driven contract testing (Pact, JUnit 5).
 *
 * <p>The checkout app (consumer) states what it sends and what it needs back. Pact starts
 * a mock provider, the real {@link CheckoutPaymentsClient} calls it, and if the client is
 * happy Pact writes the contract to {@code target/pacts/checkout-web-payments-service.json}.
 * Matchers ({@code stringMatcher}, {@code integerType}) say "any value of this shape", so
 * the contract does not break on every new id.
 *
 * <p>The provider side ({@link PaymentsProviderPactTest}) replays that file against the
 * real service. A copy is committed in {@code src/test/resources/pacts}; in a company it
 * would be published to a Pact Broker instead.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "payments-service")
class CheckoutPaymentsConsumerPactTest {

    static final String EXISTING_ID = "pay_pact000000000001";

    @Pact(consumer = "checkout-web")
    V4Pact getExistingPayment(PactDslWithProvider builder) {
        return builder
                .given("payment " + EXISTING_ID + " exists")
                .uponReceiving("a request for an existing payment")
                .path("/api/payments/" + EXISTING_ID)
                .method("GET")
                .headers("Accept", "application/json")
                .willRespondWith()
                .status(200)
                .body(new PactDslJsonBody()
                        .stringValue("id", EXISTING_ID)
                        .stringMatcher("status", "AUTHORISED|DECLINED", "AUTHORISED")
                        .stringMatcher("responseCode", "\\d{2}", "00")
                        .integerType("amountMinor", 125_000))
                .toPact(V4Pact.class);
    }

    @Pact(consumer = "checkout-web")
    V4Pact authoriseCardPayment(PactDslWithProvider builder) {
        return builder
                .uponReceiving("a card payment to authorise")
                .path("/api/payments")
                .method("POST")
                .matchHeader("Idempotency-Key", "[A-Za-z0-9-]+", "order-1001")
                .headers("Content-Type", "application/json")
                .body(new PactDslJsonBody()
                        .stringType("merchantId", "M-CHECKOUT")
                        .integerType("amountMinor", 4_999)
                        .stringMatcher("currency", "[A-Z]{3}", "INR")
                        .stringMatcher("cardNumber", "\\d{13,19}", "4111111111111111"))
                .willRespondWith()
                .status(201)
                .body(new PactDslJsonBody()
                        .stringMatcher("id", "pay_[0-9a-f]{16}", "pay_0123456789abcdef")
                        .stringValue("status", "AUTHORISED")
                        .stringValue("responseCode", "00")
                        .integerType("amountMinor", 4_999))
                .toPact(V4Pact.class);
    }

    @Test
    @PactTestFor(pactMethod = "getExistingPayment")
    void readsAnExistingPayment(MockServer mockServer) {
        var payment = new CheckoutPaymentsClient(mockServer.getUrl()).getPayment(EXISTING_ID);

        assertEquals(EXISTING_ID, payment.id());
        assertEquals("AUTHORISED", payment.status());
        assertEquals(125_000, payment.amountMinor());
    }

    @Test
    @PactTestFor(pactMethod = "authoriseCardPayment")
    void authorisesACardPayment(MockServer mockServer) {
        var payment = new CheckoutPaymentsClient(mockServer.getUrl())
                .authorise("order-1001", "M-CHECKOUT", 4_999, "INR", "4111111111111111");

        assertEquals("00", payment.responseCode());
    }
}
