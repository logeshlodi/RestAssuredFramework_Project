package io.github.logeshlodi.apiframework.service.contract;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import io.github.logeshlodi.apiframework.payments.PaymentsApplication;
import io.github.logeshlodi.apiframework.payments.domain.Payment;
import io.github.logeshlodi.apiframework.payments.domain.PaymentRepository;
import io.github.logeshlodi.apiframework.payments.domain.PaymentStatus;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;

/**
 * Module 12e, provider side: replay every interaction in the consumer's contract against
 * the real payments service, started on a random port.
 *
 * <p>{@code @State} methods put the provider into the state the consumer described
 * ("payment ... exists") before that interaction runs. If a developer renames
 * {@code responseCode} or changes the status code, this test fails before the consumer does.
 */
@Provider("payments-service")
@PactFolder("pacts")
@SpringBootTest(classes = PaymentsApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PaymentsProviderPactTest {

    @LocalServerPort
    int port;

    @Autowired
    PaymentRepository payments;

    @BeforeEach
    void target(PactVerificationContext context) {
        context.setTarget(new HttpTestTarget("localhost", port));
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifyContract(PactVerificationContext context) {
        context.verifyInteraction();
    }

    @State("payment pay_pact000000000001 exists")
    void paymentExists() {
        if (payments.findById("pay_pact000000000001").isEmpty()) {
            payments.save(new Payment("pay_pact000000000001", "pact-state-1", "M-CHECKOUT", 125_000, "INR",
                    "411111******1111", PaymentStatus.AUTHORISED, "00", Instant.parse("2026-01-01T00:00:00Z")));
        }
    }
}
