# Testing a real service (Module 12)

Modules 1 to 11 test APIs that someone else wrote: a local fixture, WireMock, public demo APIs. In a real job you also test the service your team builds, with its database, its events and the other teams that call it. This module adds a small **card payments service** to the repository and tests it the way an enterprise team would.

Run everything with `./mvnw verify`. The Postgres tests need Docker: `./mvnw verify -Pcontainers`.

## The service under test

`src/main/java/io/github/logeshlodi/apiframework/payments` is a Spring Boot 4 application:

| Endpoint | What it does |
| --- | --- |
| `POST /api/payments` | Authorise a card payment. Needs an `Idempotency-Key` header. Returns `201 Created` with a `Location` header. |
| `GET /api/payments/{id}` | Read one payment, or `404` as an RFC 9457 problem document. |
| `GET /api/payments?merchantId=&page=&size=` | List a merchant's payments, oldest first, paged. |

Business rules, kept close to real card processing:

- **Idempotency.** Sending the same `Idempotency-Key` again returns the first payment with `200 OK` and `Idempotent-Replayed: true`, so a client retry never charges a card twice.
- **Validation (400).** Missing merchant, zero or negative amount, a currency that is not three capital letters, a card number that is not 13 to 19 digits.
- **Business rejections (422).** A card that fails the Luhn check (`INVALID_CARD`), or a currency the service does not support (`UNSUPPORTED_CURRENCY`; only INR, USD, EUR and GBP).
- **Response codes.** Like ISO 8583 field 39: `00` approved, `51` insufficient funds (any amount above 100,000.00 in this demo).
- **Card data.** The full card number is never stored or returned, only a masked PAN such as `411111******1111`.
- **Events.** Each new payment publishes a `payments.created` event to Kafka (switched off by default, `payments.events.enabled=true` switches it on).

```mermaid
flowchart LR
    C[Client / checkout app] -->|POST, GET| API[PaymentController]
    API --> S[PaymentService<br/>idempotency, Luhn,<br/>response codes]
    S --> DB[(payments table<br/>H2 or PostgreSQL)]
    S --> E[PaymentEventPublisher]
    E -->|payments.created| K[(Kafka)]
```

## The tests, from fastest to most realistic

| Test | Tool | Starts | Proves | Folder |
| --- | --- | --- | --- | --- |
| `PaymentsMockMvcTest` | RestAssuredMockMvc | Spring context, no HTTP server | Controller rules: validation, headers, status codes, problem documents | `service/` |
| `PaymentsApiIT` | Rest Assured + `JdbcTemplate` | Real server on a random port, H2 | The full HTTP stack, and that the database row is right | `service/` |
| `PaymentEventsKafkaIT` | Rest Assured + `@EmbeddedKafka` | Server and an in-JVM Kafka broker | The event is published with the right key and payload | `service/` |
| `PaymentsPostgresIT` | Testcontainers | Server and PostgreSQL 17 in Docker | It works on the real database engine, constraints included | `service/` (group `containers`) |
| `CheckoutPaymentsConsumerPactTest` | Pact (consumer) | Pact mock server | What the checkout app needs from the service | `service/contract/` |
| `PaymentsProviderPactTest` | Pact (provider) | Real server | The service still gives the checkout app what it needs | `service/contract/` |

### 1. RestAssuredMockMvc: the controller without a server

```java
RestAssuredMockMvc.mockMvc(mockMvc);

given().contentType(ContentType.JSON)
        .header("Idempotency-Key", key)
        .body(paymentJson("M-100", 249_900, "INR", VISA))
.when().post("/api/payments")
.then().statusCode(201)
        .header("Location", startsWith("/api/payments/pay_"))
        .body("maskedPan", equalTo("411111******1111"))
        .body("$", not(hasKey("cardNumber")));
```

The syntax is the Rest Assured you already know; only the entry point changes. The request goes straight into Spring's `DispatcherServlet`, so there is no port, no network and the test runs in milliseconds. Use it for most controller rules.

### 2. A real server plus database checks

`@SpringBootTest(webEnvironment = RANDOM_PORT)` starts Tomcat on a free port and `@LocalServerPort` injects it. The test calls the API, then reads the table directly:

```java
Map<String, Object> row = jdbc.queryForMap("select * from payments where id = ?", id);
assertEquals(row.get("MASKED_PAN"), "555555******4444");
```

This is the "API plus DB" check that payments teams use: the response can be right while the stored data is wrong. The idempotency test counts rows to prove the retry did not insert a second payment.

### 3. Kafka events

`@EmbeddedKafka` runs a Kafka broker inside the test JVM, with no Docker. The test subscribes first, calls the API, then reads exactly one record:

```java
ConsumerRecord<String, String> event =
        KafkaTestUtils.getSingleRecord(consumer, "payments.created", Duration.ofSeconds(10));
assertEquals(event.key(), id);
```

The key is the payment id, so all events for one payment land on the same partition in order. Never assert events with `Thread.sleep`; a polling read with a time limit is both faster and more reliable.

### 4. PostgreSQL in Testcontainers

H2 is quick but it is not your production database. Testcontainers starts `postgres:17-alpine` in Docker and Spring points at it:

```java
@DynamicPropertySource
static void postgresProperties(DynamicPropertyRegistry registry) {
    POSTGRES.start();
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
}
```

The second test inserts a duplicate `idempotency_key` with plain SQL and expects Postgres itself to refuse it. That proves the safety net is in the schema, not only in Java code. These tests are in group `containers`, outside the default build, and CI runs them in a separate Linux job (Windows runners have no Docker).

### 5. Consumer-driven contracts with Pact

Schema checks (Module 11) ask "does the response match the spec?". Pact asks "does the provider still give each **consumer** what it really uses?".

1. **Consumer test.** The checkout app writes down the requests it sends and the fields it reads. Matchers such as `stringMatcher("status", "AUTHORISED|DECLINED")` describe the shape, not one exact value. Pact runs a mock provider, the real client code calls it, and the contract is written to `target/pacts/checkout-web-payments-service.json`.
2. **Provider test.** The service replays every interaction against itself. `@State("payment ... exists")` methods set up the data each interaction expects.

If someone renames `responseCode` or returns `202` instead of `201`, the provider test fails with a message such as `expected status of 201 but was 202`, before the checkout app breaks in production. The repo keeps a copy of the contract in `src/test/resources/pacts`; a company would publish it to a Pact Broker and let `can-i-deploy` decide whether a release is safe. When you change the consumer test, copy the new file from `target/pacts` over the committed one.

## How this maps to a payments job

| Real system | In this repo |
| --- | --- |
| Authorisation response code (ISO 8583 field 39) | `responseCode` `00` / `51` |
| PCI DSS: never store the full PAN | `maskedPan`, and a test that the response has no `cardNumber` |
| Retry-safe payment initiation (also in ISO 20022 and open-banking APIs) | `Idempotency-Key` |
| Payment events for fraud, ledger and notifications | `payments.created` on Kafka |
| Many teams calling one payments API | Pact consumer and provider |

## Exercises

1. Add `POST /api/payments/{id}/refunds` that only works for `AUTHORISED` payments. Test the happy path with MockMvc and check the database row in `PaymentsApiIT`.
2. Add response code `05` (do not honour) for one test card, and a Pact interaction for a declined payment.
3. Publish a `payments.declined` event as well, and assert it in `PaymentEventsKafkaIT` with a second consumer.
4. Add a Flyway migration and make `PaymentsPostgresIT` run with `spring.jpa.hibernate.ddl-auto=validate`.
5. Break the contract on purpose (rename `responseCode` in `PaymentResponse`) and read the provider test failure.

**Done when** you can explain, for each of the six tests, what it catches that the faster one before it cannot.

## Notes

- Logging moved from slf4j-simple to Logback, because Spring Boot ships Logback. Quiet levels are in `src/test/resources/logback-test.xml`.
- The Pact tests are JUnit 5 (Jupiter) tests; Maven runs them on the same JUnit Platform as TestNG and Cucumber. Usage data is switched off with `pact_do_not_track=true` in the Surefire settings.
- Docs: [Spring Boot testing](https://docs.spring.io/spring-boot/reference/testing/index.html), [Rest Assured Spring MockMvc](https://github.com/rest-assured/rest-assured/wiki/Spring), [Spring for Apache Kafka testing](https://docs.spring.io/spring-kafka/reference/testing.html), [Testcontainers for Java](https://java.testcontainers.org/), [Pact JVM](https://docs.pact.io/implementation_guides/jvm).
