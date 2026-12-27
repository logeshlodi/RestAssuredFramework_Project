package io.github.logeshlodi.apiframework.payments.events;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import io.github.logeshlodi.apiframework.payments.domain.Payment;

import tools.jackson.databind.json.JsonMapper;

/** Sends a JSON event to the payments.created topic, keyed by payment id. */
@Component
@ConditionalOnProperty(name = "payments.events.enabled", havingValue = "true")
public class KafkaPaymentEventPublisher implements PaymentEventPublisher {

    public static final String TOPIC = "payments.created";

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;

    public KafkaPaymentEventPublisher(KafkaTemplate<String, String> kafka, JsonMapper json) {
        this.kafka = kafka;
        this.json = json;
    }

    @Override
    public void paymentCreated(Payment payment) {
        PaymentCreatedEvent event = new PaymentCreatedEvent(payment.getId(), payment.getMerchantId(),
                payment.getAmountMinor(), payment.getCurrency(), payment.getStatus().name(), payment.getResponseCode());
        kafka.send(TOPIC, payment.getId(), json.writeValueAsString(event));
    }

    public record PaymentCreatedEvent(String paymentId, String merchantId, long amountMinor, String currency,
            String status, String responseCode) {
    }
}
