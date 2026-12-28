# Learning roadmap

Brand new to APIs? Read [start-here.md](start-here.md) first, and keep [cheatsheet.md](cheatsheet.md) and [mind-map.md](mind-map.md) open while you work.

Work through the modules in order. Each one builds on the previous, has a runnable class, a small exercise, and a "done when" check. Run a single module with `./mvnw test -Dtest=<ClassName>`.

A good habit for every module: run it, then break one expectation on purpose and read the failure message. Knowing what a failure looks like is half of debugging API tests.

## Stage 1: Foundations

### 0. Setup
- Install JDK 25, clone the repo, run `./mvnw verify`.
- Open the project in your IDE as a Maven project (see [setup-and-troubleshooting.md](setup-and-troubleshooting.md)).
- **Done when:** the build prints `Tests run: 169, Failures: 0`.

### 1. CRUD flow, POJOs and configuration (`crudflow/CrudFlowTest`, `crudflow/testcases/*FriendTestCase` (TC1-TC4))
- Learn: GET/POST/PUT/DELETE, status codes 200/201, POJO request bodies, reading `env.properties`, TestNG `priority` and `dependsOnMethods`.
- Exercise: run the flow against json-server (README) and watch `db.json` change.
- **Done when:** you can explain why `createFriend` failing makes the other three tests skip instead of fail.

### 2. HTTP methods and responses (`basics/HttpVerbsTest`)
- Learn: PATCH vs PUT, HEAD, OPTIONS, `given/when/then` vs extracting a `Response`, status line and headers.
- Exercise: add a test that checks the `X-Correlation-Id` header on `/users`.
- **Done when:** you can say which methods are idempotent and why that matters for retries.

### 3. Request bodies (`payloads/PayloadStylesTest`, `payloads/FriendBuilder`)
- Learn: String, Map, org.json, POJO, Builder, record and file payloads; form parameters.
- Exercise: add a `withAddress` method to the builder and a test that sends it.
- **Done when:** you can pick a payload style for a given situation and justify it.

### 4. Assertions and JSON path (`assertions/AssertionStylesTest`)
- Learn: Hamcrest (`hasItems`, `hasSize`, `everyItem`), GPath (`findAll`, `find`, `sum`, `max`), `SoftAssert`.
- Exercise: write a GPath expression that returns the names of users with the role `reader`.
- **Done when:** you can filter a JSON array without writing a Java loop.

## Stage 2: Real-project techniques

### 5. Specifications, authentication and contracts (`advanced/AdvancedApiTest`, `auth/OAuth2ClientCredentialsTest`)
- Learn: `RequestSpecBuilder`/`ResponseSpecBuilder`, logging filters, XML, Basic/Bearer/API-key/OAuth 2.0, cookies, multipart upload, records, JSON Schema.
- Exercise: add a `"minLength": 1` rule for `name` in `schemas/user.json` and see it pass; then break it.
- **Done when:** you can explain how a token is obtained, reused and kept out of logs.
- Digest: `auth/DigestAuthTest` adds the fifth strategy, `framework.auth.DigestAuth` (`auth.type=digest`): a 401 with a nonce, then a hash instead of the password. Live twin on httpbin.org.
- More ways: `advanced/OAuthAndProfilesTest` does the OAuth flow inside one test, loads `environments/*.properties` with `support/EnvironmentConfig`, and checks API versioning ([laptop-files.md](laptop-files.md)).

### 6. Data-driven testing (`datadriven/DataDrivenTest`)
- Learn: `@DataProvider`, reading JSON (Jackson), CSV and Excel (Apache POI), parallel providers.
- Exercise: add a fourth user to all three files; the fixture returns "Interview User" for unknown ids.
- **Done when:** you can say when Excel is the right format and when it is not.
- More ways: `advanced/ExternalDataApiTest` reads `data/users.csv` and `data/users.json` next to each provider and builds an Excel workbook in memory ([laptop-files.md](laptop-files.md)).
- Generated data: `datadriven/GeneratedTestDataTest` and `TestDataFactory` make bookings with Datafaker from a fixed seed (`-Dtestdata.seed=...` to try others): the same data every run, 20 rows through one rule set, and negative cases that change one field. Run `./mvnw test -Dtest=GeneratedTestDataTest`.

### 7. Mocking and resilience (`mocking/WireMockStubbingTest`, `support/RetryAnalyzer`)
- Learn: stubs, request matching, `verify`, latency, connection faults, stateful scenarios, TestNG retries.
- Exercise: stub a `429 Too Many Requests` with a `Retry-After` header and assert on both.
- **Done when:** you can explain why retries must not hide real bugs.

### 8. Real public APIs (`live/PublicApiLiveTest` and every `*LiveTest` twin, `./mvnw verify -Plive`)
- Learn: token-in-cookie auth (Restful-Booker), records round-trip, why live tests are kept out of the default build.
- Every earlier module has a live twin next to it (for example `basics/HttpVerbsLiveTest`); compare it with the local version and note what a real API does differently. The list is in [live-api-examples.md](live-api-examples.md).
- Exercise: add a PATCH (partial update) call to the booking lifecycle.
- **Done when:** you can describe how to keep a flaky external dependency from blocking a team's pipeline.

## Stage 3: Framework and delivery

### 9. BDD with Cucumber (`features/*.feature`, `cucumber/`)
- Learn: Feature, Scenario, Background, Scenario Outline + Examples, tags, step parameters, hooks, running by tag.
- Exercise: tag one scenario `@wip` and run only it with `-Dcucumber.filter.tags="@wip"`.
- **Done when:** you can say when BDD adds value and when it is overhead.

### 10. Framework design patterns (`framework/`, `designpatterns/`)
- Learn: Singleton config with environments, Strategy + Factory for auth, API clients (Service Object), fluent Builder, Template Method base test, Object Mother, filter chain, TestNG listener, Cucumber dependency injection. Guide: [design-patterns.md](design-patterns.md).
- Exercise: add a `UsersApiClient.getUserName(id)` typed method and a `DigestAuth` strategy, then add `digest` to `AuthStrategyFactory`.
- **Done when:** you can explain, for each pattern, the problem it solves and when you would not use it.

### 11. Rest Assured in depth (`filters/`, `resilience/`, `httpconfig/`, `security/`, `files/`, `protocols/`, `contract/`)
- Learn: custom filters and log masking, pagination, async polling with Awaitility, ETag, idempotency keys, 429 back-off, timeouts, HTTPS, JWT, file downloads and multipart, GraphQL, SOAP/XML/XSD, OpenAPI contract checks. Guide: [rest-assured-in-depth.md](rest-assured-in-depth.md).
- Exercise: add a `Link`-header pagination stub and collect all pages; then add an `exp` in the past to a JWT and assert your check rejects it.
- **Done when:** you can explain why POST needs an idempotency key, and how you would test an async job without `Thread.sleep`.

### 12. Testing a real service (`src/main/java/io/github/logeshlodi/apiframework/payments`, `service/`)
- Learn: a Spring Boot payments API with idempotency keys, Luhn checks and ISO-style response codes; RestAssuredMockMvc, a real server with database checks, Kafka events with `@EmbeddedKafka`, PostgreSQL in Testcontainers (`./mvnw verify -Pcontainers`), Pact consumer and provider contracts. Guide: [testing-a-real-service.md](testing-a-real-service.md).
- Exercise: add a refunds endpoint and a declined-payment Pact interaction, then break the contract on purpose and read the provider failure.
- **Done when:** you can explain what each of the six service tests catches that the faster one cannot.

### 13. Quality, reporting and parallel runs (`reporting/`, `parallel/`, `quality/`, `generated/`)
- Learn: Allure reports with every HTTP call attached, `ThreadLocal` test state and `-Pparallel`, Checkstyle, SpotBugs and ArchUnit in every build, the weekly OWASP dependency scan, negative tests generated from OpenAPI and where AI helps. Guide: [quality-and-reporting.md](quality-and-reporting.md).
- Exercise: add `maximum` to `amountMinor` in `payments-api.yaml` and make the new generated test pass; then break an ArchUnit rule on purpose and read the failure.
- **Done when:** you can say what each quality tool catches that the others cannot.

### 14. CI/CD and reporting (`.github/workflows/`, `target/` reports)
- Learn: GitHub Actions matrix (Linux + Windows), artifacts, scheduled live smoke, Dependabot groups, dependency review.
- Exercise: open a pull request with a deliberately failing assertion and download the report artifact.
- **Done when:** you can walk through what happens from `git push` to a green check.

### 15. Interview revision
- Go through [interview-prep.md](interview-prep.md) module by module and answer out loud before reading the answer.
