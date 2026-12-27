package io.github.logeshlodi.apiframework.payments.events;

import io.github.logeshlodi.apiframework.payments.domain.Payment;

/** Publishes domain events. Strategy: Kafka in tests that enable it, a no-op otherwise. */
public interface PaymentEventPublisher {

    void paymentCreated(Payment payment);
}
