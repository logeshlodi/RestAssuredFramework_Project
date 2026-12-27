package io.github.logeshlodi.apiframework.service;

import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.payments.PaymentsApplication;
import io.github.logeshlodi.apiframework.payments.events.KafkaPaymentEventPublisher;

import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;

/**
 * Module 12c: event-driven testing. The API call is synchronous, but the service also
 * publishes a {@code payments.created} event; downstream systems (fraud, ledger,
 * notifications) depend on it, so the test checks both.
 *
 * <p>{@link EmbeddedKafka} runs a real Kafka broker inside the test JVM (no Docker).
 * The test subscribes as a consumer, calls the API with Rest Assured, then reads the
 * event and checks its key and JSON payload.
 */
@SpringBootTest(classes = PaymentsApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "payments.events.enabled=true",
                "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}"
        })
@EmbeddedKafka(partitions = 1, topics = KafkaPaymentEventPublisher.TOPIC)
public class PaymentEventsKafkaIT extends AbstractTestNGSpringContextTests {

    @LocalServerPort
    private int port;

    @Autowired
    private EmbeddedKafkaBroker broker;

    private Consumer<String, String> consumer;

    @BeforeClass
    public void subscribe() {
        Map<String, Object> props = KafkaTestUtils.consumerProps(broker, "payments-test-" + UUID.randomUUID(), false);
        props.put("auto.offset.reset", "earliest");
        consumer = new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(), new StringDeserializer()).createConsumer();
        broker.consumeFromAnEmbeddedTopic(consumer, KafkaPaymentEventPublisher.TOPIC);
    }

    @AfterClass(alwaysRun = true)
    public void close() {
        if (consumer != null) {
            consumer.close();
        }
    }

    @Test(description = "Creating a payment publishes a payments.created event keyed by payment id")
    public void paymentCreatedEventIsPublished() {
        String id = given().baseUri("http://localhost").port(port).contentType(ContentType.JSON)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .body(TestCards.paymentJson("M-KAFKA", 75_000, "EUR", TestCards.VISA))
                .post("/api/payments").then().statusCode(201).extract().path("id");

        ConsumerRecord<String, String> event = KafkaTestUtils.getSingleRecord(consumer, KafkaPaymentEventPublisher.TOPIC, Duration.ofSeconds(10));
        JsonPath payload = JsonPath.from(event.value());

        assertEquals(event.key(), id);
        assertEquals(payload.getString("paymentId"), id);
        assertEquals(payload.getString("merchantId"), "M-KAFKA");
        assertEquals(payload.getLong("amountMinor"), 75_000L);
        assertEquals(payload.getString("status"), "AUTHORISED");
        assertEquals(payload.getString("responseCode"), "00");
    }
}
