package io.github.logeshlodi.apiframework.payments.api;

import io.github.logeshlodi.apiframework.payments.service.PaymentCommand;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/** Request body for POST /api/payments. Bean Validation rejects bad input with 400 before any logic runs. */
public record CreatePaymentRequest(
        @NotBlank String merchantId,
        @Positive long amountMinor,
        @NotNull @Pattern(regexp = "[A-Z]{3}", message = "must be a 3-letter ISO 4217 code") String currency,
        @NotNull @Pattern(regexp = "\\d{13,19}", message = "must be 13 to 19 digits") String cardNumber) {

    /** Maps the web request to the service's own input type. */
    public PaymentCommand toCommand() {
        return new PaymentCommand(merchantId, amountMinor, currency, cardNumber);
    }
}
