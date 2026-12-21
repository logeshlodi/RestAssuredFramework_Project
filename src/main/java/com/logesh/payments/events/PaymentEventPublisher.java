package com.logesh.payments.events;

import com.logesh.payments.domain.Payment;

/** Publishes domain events. Strategy: Kafka in tests that enable it, a no-op otherwise. */
public interface PaymentEventPublisher {

    void paymentCreated(Payment payment);
}
