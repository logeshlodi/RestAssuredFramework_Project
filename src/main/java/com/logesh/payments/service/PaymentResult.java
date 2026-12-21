package com.logesh.payments.service;

import com.logesh.payments.domain.Payment;

/** A payment plus whether this call created it or replayed an earlier one (idempotency). */
public record PaymentResult(Payment payment, boolean replayed) {
}
