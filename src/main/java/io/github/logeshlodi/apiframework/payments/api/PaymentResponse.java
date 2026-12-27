package io.github.logeshlodi.apiframework.payments.api;

import java.time.Instant;

import io.github.logeshlodi.apiframework.payments.domain.Payment;

/** What the API returns. Note: no full card number, ever. */
public record PaymentResponse(String id, String merchantId, long amountMinor, String currency, String maskedPan,
        String status, String responseCode, Instant createdAt) {

    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getMerchantId(), p.getAmountMinor(), p.getCurrency(), p.getMaskedPan(),
                p.getStatus().name(), p.getResponseCode(), p.getCreatedAt());
    }
}
