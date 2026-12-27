package io.github.logeshlodi.apiframework.service;

/** Well-known test card numbers: they pass the Luhn check but are not real cards. */
public final class TestCards {

    public static final String VISA = "4111111111111111";
    public static final String MASTERCARD = "5555555555554444";
    public static final String FAILS_LUHN = "4111111111111112";

    private TestCards() {
    }

    public static String paymentJson(String merchantId, long amountMinor, String currency, String card) {
        return """
                {"merchantId":"%s","amountMinor":%d,"currency":"%s","cardNumber":"%s"}""".formatted(merchantId, amountMinor, currency, card);
    }
}
