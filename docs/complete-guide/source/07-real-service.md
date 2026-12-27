# Part 7. Testing a real service

The repo contains a small Spring Boot 4 card payments service (`src/main/java/io/github/logeshlodi/apiframework/payments`) and tests it six ways, from fastest to most realistic.

## The service

| Endpoint | Behaviour |
| ------ | ------------ |
| `POST /api/payments` | Needs `Idempotency-Key`. Returns 201 with `Location`; a repeat key returns the first payment with 200 and `Idempotent-Replayed: true` |
| `GET /api/payments/{id}` | 200, or 404 as an RFC 9457 problem document |
| `GET /api/payments?merchantId=&page=&size=` | Paged list |

Rules: Bean Validation gives 400 (`currency` must be three capital letters, `cardNumber` 13 to 19 digits, both required); a card failing the Luhn check gives 422 `INVALID_CARD`; only INR, USD, EUR and GBP are supported (422 `UNSUPPORTED_CURRENCY`); amounts above 10,000,000 minor units are declined with response code `51`, others are authorised with `00`, like ISO 8583 field 39. Only a masked PAN (`411111******1111`) is stored or returned. Each new payment can publish a `payments.created` event to Kafka.

Layers: `api` (controller, request and response records, exception handler) calls `service` (rules, idempotency), which uses `domain` (JPA entity and repository) and `events` (publisher). ArchUnit enforces that direction.

## The six tests

| Test | Starts | Proves |
| --- | --- | --- |
| `service/PaymentsMockMvcTest` | Spring context, no HTTP server (RestAssuredMockMvc) | Controller rules: validation, headers, status codes, problem documents |
| `service/PaymentsApiIT` | Real server on a random port, H2 | The full HTTP stack, and that the database row is right (`JdbcTemplate`) |
| `service/PaymentEventsKafkaIT` | Server plus in-JVM Kafka (`@EmbeddedKafka`) | The event is published, keyed by payment id, with the right payload |
| `service/PaymentsPostgresIT` | Server plus PostgreSQL 17 in Docker (Testcontainers) | It works on the real database engine; the unique constraint is enforced by Postgres |
| `service/contract/CheckoutPaymentsConsumerPactTest` | Pact mock provider | What the checkout app needs |
| `service/contract/PaymentsProviderPactTest` | Real server | The service still gives the checkout app what it needs |

### RestAssuredMockMvc

```java
RestAssuredMockMvc.mockMvc(mockMvc);
given().contentType("application/json")
        .header("Idempotency-Key", UUID.randomUUID().toString())
        .body(TestCards.paymentJson("M-100", 249_900, "INR", TestCards.VISA))
.when().post("/api/payments")
.then().statusCode(201).body("maskedPan", equalTo("411111******1111"));
```

Same syntax, no port, millisecond-fast. TestNG gets Spring's dependency injection by extending `AbstractTestNGSpringContextTests`.

### API plus database

```java
Map<String, Object> row = jdbc.queryForMap("select * from payments where id = ?", id);
assertEquals(row.get("MASKED_PAN"), "555555******4444");
```

The response can be right while the stored data is wrong. The idempotency test counts rows to prove a retry did not insert a second payment.

### Kafka

Subscribe first, call the API, then `KafkaTestUtils.getSingleRecord(consumer, "payments.created", Duration.ofSeconds(10))`. Assert the key and the JSON payload. Never `Thread.sleep`.

### Testcontainers

```java
private static final PostgreSQLContainer POSTGRES =
        new PostgreSQLContainer("postgres:17-alpine");
@DynamicPropertySource
static void postgresProperties(DynamicPropertyRegistry registry) {
    if (!POSTGRES.isRunning()) { POSTGRES.start(); }
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
}
```

Group `containers`, run with `./mvnw verify -Pcontainers`; CI runs it in a Linux-only job because Windows runners have no Docker.

### Pact (consumer-driven contracts)

The consumer test describes the request and the fields it reads with matchers (`stringMatcher("status", "AUTHORISED|DECLINED")`), the real client calls Pact's mock server, and Pact writes `target/pacts/checkout-web-payments-service.json`. The provider test replays that contract against the real service; `@State("payment pay_pact000000000001 exists")` inserts the data first. Changing a 201 to a 202 makes the provider test fail with `expected status of 201 but was 202`. In a company the contract goes to a Pact Broker and `can-i-deploy` gates releases.

## Generated negative tests

`generated/NegativeCaseGenerator` reads `CreatePayment` from `openapi/payments-api.yaml`, starts from the schema's valid `example`, and breaks one rule per case: each required field missing and null, wrong JSON type for each field, below `minimum`, shorter than `minLength`, each `pattern` broken, an unknown field when `additionalProperties: false`. That is 17 cases, each expected to get 400.

The first run found real bugs:

| Case | Before | Fix |
| --- | --- | --- |
| `currency` or `cardNumber` missing or null | **500** (`@Pattern` lets null through) | `@NotNull` |
| `amountMinor` null or text | 400 with an empty body | Problem document for unreadable JSON |
| Number sent for `merchantId` | 201 (Jackson turned 123 into "123") | Strict JSON reading (`StrictJsonConfig`) |
| Unknown field | 201 (silently ignored) | `FAIL_ON_UNKNOWN_PROPERTIES` |

## Mapping to the payments domain

| Real system | In the repo |
| ------ | ------------ |
| ISO 8583 field 39 response code | `responseCode` `00` / `51` |
| PCI DSS: never store or return the full PAN | `maskedPan`; test asserts no `cardNumber` in the response |
| Duplicate detection (retrieval reference, STAN, ISO 20022 end-to-end id) | `Idempotency-Key` |
| Events for fraud, ledger and notifications | `payments.created` on Kafka |
| Many channels calling one switch | Pact consumer and provider |
