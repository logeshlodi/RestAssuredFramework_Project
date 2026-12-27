package io.github.logeshlodi.apiframework.payments.service;

/** A well-formed request the business rules refuse (HTTP 422). */
public class PaymentRejectedException extends RuntimeException {

    private static final long serialVersionUID = 1L;
    private final String code;

    public PaymentRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
