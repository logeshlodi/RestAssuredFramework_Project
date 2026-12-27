package io.github.logeshlodi.apiframework.payments.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A card payment. Amounts are stored in minor units (paise, cents) as a {@code long},
 * never as a floating-point number, so 0.1 + 0.2 rounding errors cannot happen.
 * Only the masked card number is stored (PCI DSS: never persist the full PAN).
 */
@Entity
@Table(name = "payments")
public class Payment {

    @Id
    private String id;

    @Column(name = "idempotency_key", nullable = false, unique = true)
    private String idempotencyKey;

    @Column(name = "merchant_id", nullable = false)
    private String merchantId;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "masked_pan", nullable = false)
    private String maskedPan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    /** ISO 8583-style response code: "00" approved, "51" insufficient funds. */
    @Column(name = "response_code", nullable = false, length = 2)
    private String responseCode;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Payment() {
        // for JPA
    }

    public Payment(String id, String idempotencyKey, String merchantId, long amountMinor, String currency,
            String maskedPan, PaymentStatus status, String responseCode, Instant createdAt) {
        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.merchantId = merchantId;
        this.amountMinor = amountMinor;
        this.currency = currency;
        this.maskedPan = maskedPan;
        this.status = status;
        this.responseCode = responseCode;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getMerchantId() { return merchantId; }
    public long getAmountMinor() { return amountMinor; }
    public String getCurrency() { return currency; }
    public String getMaskedPan() { return maskedPan; }
    public PaymentStatus getStatus() { return status; }
    public String getResponseCode() { return responseCode; }
    public Instant getCreatedAt() { return createdAt; }
}
