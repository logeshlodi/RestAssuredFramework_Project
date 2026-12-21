package com.logesh.payments.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/** Request body for POST /api/payments. Bean Validation rejects bad input with 400 before any logic runs. */
public record CreatePaymentRequest(
        @NotBlank String merchantId,
        @Positive long amountMinor,
        @Pattern(regexp = "[A-Z]{3}", message = "must be a 3-letter ISO 4217 code") String currency,
        @Pattern(regexp = "\\d{13,19}", message = "must be 13 to 19 digits") String cardNumber) {
}
