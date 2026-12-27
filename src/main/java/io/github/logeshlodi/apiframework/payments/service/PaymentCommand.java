package io.github.logeshlodi.apiframework.payments.service;

/**
 * What the service needs to authorise a payment. The web layer maps its own request
 * type to this, so the service does not depend on the API layer (checked by
 * {@code ArchitectureRulesTest}).
 */
public record PaymentCommand(String merchantId, long amountMinor, String currency, String cardNumber) {
}
