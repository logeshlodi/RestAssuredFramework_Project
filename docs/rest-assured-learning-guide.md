# Rest Assured learning and interview guide

This project is a **runnable learning framework**, not an attempt to call every API on the internet. It covers the core Rest Assured techniques that appear in real projects and interviews, using an in-process API fixture so every example works without accounts, secrets, or a public server.

## Run the examples

```bash
mvn clean verify
```

The command runs every module on the JUnit Platform in one Surefire run: the original TestNG CRUD flow (`CrudFlowTest`), the topic modules (`*Test` classes) and the Cucumber features (`CucumberRunner`). Tests that call real public APIs are in the `live` group and run only with `mvn verify -Plive`.

The order to study them in is in [learning-roadmap.md](learning-roadmap.md); interview questions per topic are in [interview-prep.md](interview-prep.md).

Reports are written to `target/surefire-reports/`, `target/cucumber-report.html` and `target/cucumber-report.json`.

## Topic map

| Topic | Runnable example | Why it matters in interviews |
| --- | --- | --- |
| HTTP methods / CRUD | `crudflow.CrudFlowTest` | Shows the basic API lifecycle and response validation. |
| PATCH, HEAD, OPTIONS, extracted `Response` | `basics.HttpVerbsTest` | PUT vs PATCH, idempotency, what HEAD and OPTIONS are for. |
| Seven ways to send a body + form params | `payloads.PayloadStylesTest`, `payloads.FriendBuilder` | "How many ways can you create a payload?" plus the Builder pattern. |
| Hamcrest, GPath `findAll`/`find`/`sum`/`max`, soft asserts | `assertions.AssertionStylesTest` | Collection checks and filtering without loops. |
| OAuth 2.0 client credentials | `auth.OAuth2ClientCredentialsTest`, `advanced.OAuthAndProfilesTest` | Token fetch, `auth().oauth2()`, negative auth cases. |
| Environment profiles | `advanced.OAuthAndProfilesTest` + `environments/*.properties` | Keeps non-secret QA/local settings out of the test code. |
| API versioning | `OAuthAndProfilesTest#validatesApiVersionContract` | Checks a versioned route and the `X-API-Version` header. |
| JSON / CSV / Excel data providers | `datadriven.DataDrivenTest`, `advanced.ExternalDataApiTest` | Same test, many rows; parallel data providers; an Excel workbook built in memory. |
| API mocking, faults, latency, retry | `mocking.WireMockStubbingTest`, `support.RetryAnalyzer` | Testing failure paths you cannot trigger on a real service. |
| Real public APIs | `live.PublicApiLiveTest` and every `*LiveTest` twin (`-Plive`, see `docs/live-api-examples.md`) | Token cookie auth, records, real-world quirks. |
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
| JSON Schema | `validatesJsonSchema` | Detects incompatible response-contract changes. |
| BDD | `features/friends.feature`, `features/users.feature` | Gherkin, Background, Scenario Outline, tags. |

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

`datadriven.DataDrivenTest` feeds the same TestNG test from JSON, CSV and Excel files in `src/test/resources/testdata`. For real suites:

- Use JSON or CSV for readable API payload matrices; CSV diffs cleanly in pull requests.
- Use Excel only when a business team already owns the test data (`TestDataReaders.fromExcel` shows Apache POI with `DataFormatter`).
- Keep data small, versioned, anonymized and independent between tests.

`advanced.ExternalDataApiTest` is a second way to do the same: readers next to each data provider, `org.json` for JSON, and an Excel workbook created in memory so no binary file is committed. [laptop-files.md](laptop-files.md) compares both, plus the environment-profile and API-versioning examples.

## What is intentionally not simulated

These topics need a dedicated test environment or specialist tooling, so they should be added only when a real API requires them:

- OAuth authorization-code flows (client credentials *is* covered), mTLS and certificate rotation
- Kafka/async event validation and long-running polling
- Consumer-driven contract tools such as Pact
- Production load testing, penetration testing and real payment flows
- GraphQL, SOAP and WebSocket protocols

They are valuable extensions, but they do not belong in a basic Rest Assured learning repository unless the example remains deterministic and safe.

## Enterprise perspective

| Approach in this repo | Why enterprises use it | When not to | Watch out for |
| --- | --- | --- | --- |
| Request/response specifications | One place for base URI, auth, headers, logging | One-off scripts | A "god spec" with every header for every API |
| Local fixture / WireMock | Fast, deterministic, can simulate errors and latency | As the only evidence a real integration works | Mocks drifting from the real contract; pair with contract or live tests |
| JSON Schema validation | Catches breaking contract changes early | Fast-changing internal APIs | Over-strict `additionalProperties: false` blocks harmless additions |
| Data-driven providers | Broad coverage with little code | When each row needs different setup | Shared mutable data breaks parallel runs |
| Retries | Absorb genuinely transient infrastructure failures | To hide product bugs | Retries multiply run time; track flaky tests |
| Ordered CRUD flow (`CrudFlowTest`) | Mirrors a real user journey | Large suites, parallel runs | One failure cascades; prefer independent tests |
| Secrets from environment variables | Keeps credentials out of Git and logs | Never hard-code instead | `log().all()` can print tokens; prefer `log().ifValidationFails()` and blacklist headers |

Performance: every module runs against loopback HTTP, so the full suite finishes in seconds. Real suites stay fast by reusing specifications, fetching tokens once, and running independent classes in parallel.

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
