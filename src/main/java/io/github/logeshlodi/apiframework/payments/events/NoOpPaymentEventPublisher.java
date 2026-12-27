package io.github.logeshlodi.apiframework.payments.events;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import io.github.logeshlodi.apiframework.payments.domain.Payment;

/** Used when payments.events.enabled is false (the default), so no Kafka broker is needed. */
@Component
@ConditionalOnProperty(name = "payments.events.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpPaymentEventPublisher implements PaymentEventPublisher {

    @Override
    public void paymentCreated(Payment payment) {
        // events switched off
    }
}
