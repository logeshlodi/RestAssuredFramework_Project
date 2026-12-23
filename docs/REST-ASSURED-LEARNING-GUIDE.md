# Rest Assured learning and interview guide

This project is a **runnable learning framework**, not an attempt to call every API on the internet. It covers the core Rest Assured techniques that appear in real projects and interviews, using an in-process API fixture so every example works without accounts, secrets, or a public server.

## Run the examples

```bash
mvn clean verify
```

The command runs two independent test styles:

1. The original TestNG CRUD flow (`Trigger`) for backward-compatible GET, POST, PUT and DELETE practice.
2. `AdvancedApiTest` for focused Rest Assured techniques, followed by Cucumber feature scenarios.

Reports are written to `target/surefire-reports/`, `target/cucumber-report.html` and `target/cucumber-report.json`.

## Topic map

| Topic | Runnable example | Why it matters in interviews |
| --- | --- | --- |
| HTTP methods / CRUD | `TestTrigger.Trigger` | Shows the basic API lifecycle and response validation. |
| JSON body assertions | `validatesJsonPathQuerySpecificationsAndHeaders` | Demonstrates GPath and nested response checks. |
| Path and query parameters | `validatesJsonPathQuerySpecificationsAndHeaders`, `validatesCookiesAndQueryParameters` | Avoids string-concatenated URLs. |
| Request and response specifications | `AdvancedApiTest` setup + JSON test | Keeps shared base URI, headers and expectations reusable. |
| Request / response filters | JSON test | Provides focused diagnostics without duplicating logging code. |
| XML | `validatesXmlResponses` | Shows `ContentType.XML` and XML GPath assertions. |
| Basic, Bearer and API-key auth | `validatesAuthenticationSchemes` | Covers the three common starting points. |
| Headers and cookies | `validatesCookiesAndQueryParameters` | Covers correlation IDs, session creation and replay. |
| Negative scenarios | `validatesErrorsAndPerformance` | Validates error contracts, not only happy paths. |
| Response time | `validatesErrorsAndPerformance` | Adds a lightweight performance guardrail. |
| Multipart upload | `uploadsMultipartData` | Covers file-based endpoints. |
| POJO / record mapping | `serializesAndDeserializesNestedJson` | Covers request serialization and response deserialization. |
| Data-driven tests | `validatesUsersFromDataProvider` | Uses TestNG `@DataProvider`; adapt the inputs to JSON, CSV or Excel. |
| External CSV / JSON / Excel data | `ExternalDataApiTest` | Shows three practical ways to separate test data from test logic. |
| JSON Schema | `validatesJsonSchema` | Detects incompatible response-contract changes. |
| Environment profiles | `OAuthAndProfilesTest` + `environments/*.properties` | Separates non-secret QA/local configuration from the test code. |
| OAuth 2.0 client credentials | `obtainsAndUsesClientCredentialsToken` | Covers token acquisition and protected resource access. |
| API versioning | `validatesApiVersionContract` | Validates both a versioned route and an API-version response header. |
| BDD | `src/test/resources/features/friends.feature` | Connects Gherkin to executable API checks. |

## How to use the examples

Start with one topic, run it, change an expectation intentionally, and read the failure output. That exercise is far more valuable than memorizing a large cheat sheet.

### JSON, parameters and specifications

Use a request specification for shared configuration, then add only the request-specific details:

```java
given().spec(requestSpec)
       .pathParam("id", "42")
       .queryParam("include", "roles")
.when().get("/users/{id}")
.then().spec(jsonOk)
       .body("roles", equalTo(List.of("reader", "tester")));
```

### XML

Treat XML as a first-class API format. Check the content type and assert using XML GPath expressions:

```java
given().spec(requestSpec)
.when().get("/xml/users/42")
.then().contentType(ContentType.XML)
       .body("user.id", equalTo("42"));
```

### Authentication

Never hard-code a real password, bearer token or API key. The local fixture uses deliberately fake values. In a real project, read secret values from protected CI secrets or an ignored local environment file.

```java
given().auth().preemptive().basic(username, password);
given().header("Authorization", "Bearer " + token);
given().header("X-API-Key", apiKey);
```

OAuth 2.0 normally adds a token-acquisition step. It is documented conceptually here but deliberately not run against a real identity provider because that would require client credentials and a dedicated test tenant.

### Contract and negative testing

Use schema validation for stable public contracts; use explicit field assertions for business rules. Test expected failures such as 400, 401, 403, 404, 409 and 422 as intentionally as success cases. A status code alone is not enough—assert the error code/message shape too.

### Data-driven tests

This repository uses TestNG's `@DataProvider` because it is simple and keeps the example self-contained. For real suites:

- Use JSON or CSV for readable API payload matrices.
- Use Excel only when a business team already owns the test data; Apache POI is available in this project.
- Keep data small, versioned, anonymized and independent between tests.

The repository now contains runnable examples for `src/test/resources/data/users.csv` and `users.json`. `ExternalDataApiTest` also creates and reads a minimal `.xlsx` workbook in memory, so the Excel dependency and reading pattern can be practiced without committing binary test artifacts.

### Environment profiles

`src/test/resources/environments/local.properties` is the safe default. Select a profile with `-Denv=qa`, and override the endpoint for a real non-production service with `-Dapi.base.url=https://...`.

```bash
mvn verify -Denv=qa -Dapi.base.url=https://api.qa.example.test
```

Profiles may contain URLs, timeouts and non-secret feature flags. Keep passwords, access tokens, client secrets and certificates in protected CI secrets or ignored local files—not in any `.properties` file committed to Git.

### OAuth 2.0 and versioned APIs

The local OAuth client-credentials example proves the sequence: request a token with `grant_type=client_credentials`, extract `access_token`, then call a protected endpoint using `auth().oauth2(token)`. Its client id/secret are deliberately fake. For a real identity provider, replace only the configuration and secret source; do not change the assertion flow.

The versioning example checks `/versioned/v1/...` and `X-API-Version`. In production, treat version and deprecation headers as a contract: support them in tests during a migration rather than checking only the response body.

## What is intentionally not simulated

These topics need a dedicated test environment or specialist tooling, so they should be added only when a real API requires them:

- OAuth authorization-code flows, mTLS and certificate rotation
- Kafka/async event validation and long-running polling
- Consumer-driven contract tools such as Pact
- Production load testing, penetration testing and real payment flows
- GraphQL, SOAP and WebSocket protocols

They are valuable extensions, but they do not belong in a basic Rest Assured learning repository unless the example remains deterministic and safe.

## Interview revision prompts

1. Why use `RequestSpecification` and `ResponseSpecification` instead of repeating headers and status checks?
2. What is the difference between a path parameter and a query parameter?
3. When would you choose schema validation over individual JSON-field assertions?
4. How do you keep tokens and API keys out of Git and CI logs?
5. How would you design a test for a 429 rate-limit response or an idempotent `PUT` endpoint?
6. How would you make data-driven API tests parallel-safe?
7. When should an API test use a mock/local fixture versus a shared integration environment?

## Safe AI-assisted practice

AI can suggest edge cases from a sanitized API contract, but verify every suggestion and never send secrets, customer data or production responses to a model. Use it to draft ideas such as invalid payloads, boundary values and missing authorization scenarios; write the final Gherkin and assertions yourself.
