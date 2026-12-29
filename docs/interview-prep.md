# Interview preparation

Questions are grouped by module and by level. Answers are short on purpose: say them in your own words and point to the class in this repo where you have done it.

---

## How to explain this repo in an interview

Use this when the interviewer says "walk me through your framework". Open the files as you talk.

**Two-minute answer**

"This is my REST API test framework in Java. It started in 2022 as a course project, and in December 2026 I modernized it step by step. It is a learning and portfolio repo, not a company project. The stack is Java 25, Maven 3.10.3 through the wrapper, Rest Assured 7.0.1, TestNG 7.12.0 and Cucumber 8.1.0, all on the JUnit Platform with Surefire 3.7.0. Config is `framework/config/ConfigManager`, which reads a system property, then an environment variable, then `config/<env>.properties`. The client layer is `framework/client`, one service object per resource, built on `SpecFactory` and an `AuthStrategy`. Tests sit in module packages such as `basics`, `payloads`, `mocking` and `service`. Reporting is Allure 3 plus the Surefire and Cucumber reports. Every default test runs offline against `LearningApiFixture`, an in-process HTTP server, or WireMock, so `./mvnw verify` gives 213 tests on any machine. CI runs that on Linux and Windows, plus the suite XML and Cucumber CLI runs, Postgres in Testcontainers, and a separate live job against public practice APIs. It shows I design for deterministic runs and upgrade without breaking the original flow."

**Design choices and why**

- `support/LearningApiFixture` serves the lesson API in-process. Trade-off: the build never depends on the internet, but it is a long route list, so WireMock is shown as the team-scale option.
- `framework/auth/AuthStrategy` with `AuthStrategyFactory` picks Basic, Digest, Bearer, API key or OAuth from `auth.type`. A new scheme is one new class.
- `SpecFactory` builds request and response specs per test instead of setting `RestAssured.*` statics. Parallel runs stay safe, but specs must be passed around.
- `framework/context/TestContext` uses `ThreadLocal` for per-thread state, so the `-Pparallel` profile can run classes on four threads.
- Live tests are opt-in: each lesson has a `*LiveTest` twin in the `live` group, run with `-Plive` and the weekly "Live API smoke" workflow. A flaky public site never turns the main build red.
- Checkstyle, SpotBugs and ArchUnit run in every `verify`. Builds are slower, but the rules are enforced.

**One problem I solved**

- **Situation:** the build had Surefire pinned to 3.5.6, because Surefire 3.6 stopped reading `suiteXmlFiles`, and Cucumber ran outside Surefire through the exec plugin.
- **Task:** remove the pin without losing any tests or the original way of running them.
- **Action:** I moved to Surefire 3.7.0 on the JUnit Platform with `testng-engine` and `cucumber-junit-platform-engine`, and later restored the original suite XML and Cucumber CLI runs as the `-Ptestng-xml` and `-Pcucumber-cli` profiles.
- **Result:** one runner and one report, no pinned plugin, and a CI job that proves all three ways to start the tests still work ([modernization-report.md](modernization-report.md), CHANGELOG 2.4.0).

**Follow-up questions to expect**

- *How do you switch environments?* `-Denv=qa` selects `config/qa.properties`, and a system property or environment variable overrides any key. Secrets come only from the environment (`ConfigManager`).
- *How do you stop tokens leaking into logs?* Requests log only with `log().ifValidationFails()` (`HttpMethodsClient`), and blacklisted headers are masked (`filters/CustomFiltersTest`).
- *How do you handle a flaky call?* Fix the cause first; the retry example in `support/RetryAnalyzer` is shown, and its first attempt is reported as skipped on purpose.
- *How do you test the contract, not just values?* JSON Schema in `schemas/` for shape, Pact in `service/contract/` for consumer-driven contracts.
- *Why TestNG and Cucumber in one repo?* TestNG for engineer-facing tests, Cucumber for readable scenarios. Both run through Surefire on the JUnit Platform.

**If they ask what you would improve**

- Publish the Allure report to GitHub Pages.
- Add a Pact Broker with `can-i-deploy`.
- Add performance tests with Gatling and mutation testing with PIT (README "Future enhancements").

---

## 1. HTTP and REST fundamentals

**Beginner**
- *What is the difference between PUT and PATCH?* PUT replaces the whole resource with the body you send; PATCH changes only the fields you send. (`HttpVerbsTest.patchIsAPartialUpdate`)
- *Which status code should a successful POST return?* Usually 201 Created, often with a `Location` header or the new id in the body. (`CreateFriendTestCase`)
- *Path parameter vs query parameter?* Path identifies the resource (`/users/42`); query filters, sorts or pages it (`?status=active&page=2`).

**Intermediate**
- *Which methods are idempotent?* GET, HEAD, OPTIONS, PUT and DELETE; POST is not, PATCH is not guaranteed. It matters because only idempotent calls are safe to retry automatically.
- *What is HEAD used for?* Checking existence, size or freshness without downloading the body. (`headReturnsHeadersOnly`)
- *401 vs 403?* 401: you are not authenticated (missing/invalid credentials). 403: you are authenticated but not allowed.

**Advanced**
- *How would you test an idempotent PUT?* Send the same PUT twice; both return the same status and the resource is identical afterwards; no duplicates are created.
- *How do you test a 429 rate limit?* Mock it (WireMock) with `Retry-After`; assert the client waits or backs off; on a real system, use a dedicated environment, never production.

**Common mistakes:** asserting only the status code; treating 200 as the only success; ignoring response headers.
**Docs:** [RFC 9110 HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110)

---

## 2. Rest Assured basics

**Beginner**
- *What does given/when/then mean?* `given()` builds the request (headers, params, body), `when()` sends it, `then()` validates the response.
- *How do you extract a value?* `.then().extract().path("id")` or `response.jsonPath().getString("id")`.

**Intermediate**
- *Why use RequestSpecification / ResponseSpecification?* To keep base URI, auth, headers and common expectations in one place (DRY). (`AdvancedApiTest` setup)
- *How do you log only failing requests?* `.log().ifValidationFails()`; it keeps green runs quiet and avoids printing tokens. (`HttpMethodsClient`)
- *What is a filter?* A hook around every request/response, used for logging, auth or reporting (for example Allure's filter).

**Advanced**
- *How does Rest Assured choose a JSON mapper?* It picks the first supported library it finds on the classpath, Jackson before Gson; you can force one with `ObjectMapperConfig`. This project sets Gson per request in `HttpMethodsClient` so it cannot leak into other classes.
- *Static `RestAssured.baseURI` vs per-request spec?* Static config is global mutable state and breaks parallel runs; prefer specs.

**Common mistakes:** setting `RestAssured.*` statics in one test class and relying on them in another; `log().all()` in CI printing secrets.
**Docs:** [Rest Assured usage guide](https://github.com/rest-assured/rest-assured/wiki/Usage)

---

## 3. Payloads and serialization

**Beginner**
- *How many ways can you send a request body?* String, Map, org.json `JSONObject`, POJO, Builder, Java record, external file. (`PayloadStylesTest`)
- *What is serialization?* Converting a Java object to JSON; deserialization is the reverse (`extract().as(UserProfile.class)`).

**Intermediate**
- *Why did the original POJO send `FirstName` instead of `firstName`?* Gson serializes field names as written; Jackson uses getter names. Using lowerCamelCase fields makes both agree.
- *POJO vs record?* Records are immutable and need no boilerplate; POJOs suit frameworks that need setters.

**Advanced**
- *When is a raw string body the right choice?* For negative tests that send malformed JSON a mapper would never produce.
- *How do you keep test data readable when there are many variations?* The Builder pattern with sensible defaults (`FriendBuilder`), or a test-data factory.

**Common mistakes:** hand-concatenated JSON with escaping bugs; one huge shared payload file edited by every test.

---

## 4. Assertions and JSON path

**Beginner**
- *How do you check a list contains a value?* `body("data.name", hasItems("Ada Lovelace"))`.
- *Hard vs soft assertion?* Hard stops at the first failure; soft (`SoftAssert`) collects all failures and reports them at `assertAll()`.

**Intermediate**
- *Filter a JSON array without a loop?* GPath: `data.findAll { it.age > 30 }.name`. (`AssertionStylesTest.gpathQueries`)
- *Does Rest Assured stop at the first failing `body()`?* No: failed `body()` checks in one `then()` are reported together.

**Advanced**
- *When would you use JSON Schema instead of field assertions?* For the shape of a stable contract (types, required fields); field assertions for business values. Use both.
- *What does `additionalProperties: false` cost you?* Strictness: any new field breaks the test, even a harmless one.

**Common mistakes:** forgetting `softly.assertAll()`; TestNG `assertEquals(expected, actual)` (TestNG is actual first, JUnit expected first).
**Docs:** [Hamcrest](https://hamcrest.org/JavaHamcrest/), [JSON Schema](https://json-schema.org/)

---

## 5. Authentication and security

**Beginner**
- *Name common API auth schemes.* Basic, Bearer token, API key, OAuth 2.0. (`AdvancedApiTest.validatesAuthenticationSchemes`)
- *Preemptive vs challenged Basic auth?* Preemptive sends the header on the first request; challenged waits for a 401 first.

**Intermediate**
- *Describe the OAuth 2.0 client-credentials flow.* POST client id and secret to the token endpoint, read `access_token`, send `Authorization: Bearer <token>`. (`OAuth2ClientCredentialsTest`)
- *Where do secrets live in CI?* In the CI secret store, exposed as environment variables; never in Git or test data.

**Advanced**
- *How do you avoid fetching a token for every test?* Fetch once per class or run, cache with its expiry, refresh when `expires_in` is near.
- *What security tests belong in a functional API suite?* Missing/invalid/expired token, wrong role (403), other users' data (IDOR), input validation. Full penetration testing is a separate activity.

**Common mistakes:** committing real credentials; logging the `Authorization` header.
**Docs:** [RFC 6749 OAuth 2.0](https://www.rfc-editor.org/rfc/rfc6749)

---

## 6. Data-driven testing

**Beginner**
- *What is a DataProvider?* A TestNG method returning `Object[][]`; the test runs once per row. (`DataDrivenTest`)

**Intermediate**
- *JSON vs CSV vs Excel?* JSON for nested data, CSV for big flat lists and clean Git diffs, Excel when non-developers own the data.
- *How do you read Excel safely?* Apache POI with `DataFormatter`, so numbers and dates come back as the text the sheet shows.

**Advanced**
- *How do you make data-driven tests parallel-safe?* Rows must not share mutable state; each row creates its own data or only reads. Then `@DataProvider(parallel = true)`.
- *Files or generated data?* Files when the exact values matter (a known customer, a boundary value); generated data (Datafaker) when only the shape matters and you want many values for free. Seed the generator and log the seed, so a failure can be replayed exactly. (`GeneratedTestDataTest`)
- *How do you write negative tests without a second data set?* Start from a valid object (an Object Mother) and change one field per test, so each test fails for one reason.

**Common mistakes:** one data file shared and edited by many suites; huge matrices that test the same equivalence class.

---

## 7. Mocking and resilience

**Beginner**
- *Why mock an API?* To test without depending on another team's service, and to simulate errors you cannot trigger on demand. (`WireMockStubbingTest`)

**Intermediate**
- *How do you verify a call was made?* `wireMock.verify(1, getRequestedFor(urlPathEqualTo("/accounts/123")))`.
- *How do you simulate a slow or broken dependency?* `withFixedDelay(ms)`, `withFault(Fault.CONNECTION_RESET_BY_PEER)`.

**Advanced**
- *How do you simulate "fails once, then works"?* A WireMock scenario: first state returns 503 and moves to "recovered", which returns 200.
- *What is the risk of mocks?* They encode your assumptions; if the real API changes, mocks stay green. Pair them with contract tests (Pact) or a few live tests.
- *When is a retry acceptable?* Only for transient infrastructure failures on idempotent calls, with a small limit and logging. (`RetryAnalyzer`)

**Docs:** [WireMock](https://wiremock.org/docs/)

---

## 8. BDD with Cucumber

**Beginner**
- *Feature, Scenario, Step?* A feature groups scenarios; a scenario is one example of behaviour; steps are Given/When/Then lines mapped to Java methods.
- *Scenario Outline?* A scenario template run once per row of its Examples table. (`users.feature`)

**Intermediate**
- *How do you run a subset?* Tags: `-Dcucumber.filter.tags="@smoke and not @wip"`.
- *How do steps share state within a scenario?* Instance fields (Cucumber creates a new step class per scenario) or dependency injection with PicoContainer.

**Advanced**
- *When is BDD overhead?* When no non-technical reader uses the features; then plain TestNG tests are cheaper to maintain.
- *How does Cucumber run in this project?* Through `cucumber-junit-platform-engine` and a JUnit `@Suite`, so Surefire runs it with everything else.

**Docs:** [Cucumber](https://cucumber.io/docs/cucumber/)

---

## 9. Framework design patterns

Full Q&A with code references: [design-patterns.md](design-patterns.md#interview-questions). Quick revision:

- *API equivalent of Page Object?* API client / Service Object (`FriendsApiClient`).
- *Thread-safe lazy Singleton?* Holder idiom (`ConfigManager`), enum, or double-checked locking with `volatile`.
- *Why Strategy for auth?* Switch Basic/Bearer/OAuth by config without touching callers (`AuthStrategyTest`).
- *Template Method vs composition?* One thin base class for fixed set-up order; everything else composed.
- *How do Cucumber steps share state safely?* Constructor-injected `ScenarioContext` via PicoContainer.

---

## 10. Rest Assured in depth

Full notes: [rest-assured-in-depth.md](rest-assured-in-depth.md). Quick revision:

- *Token expiry mid-suite?* A filter that refreshes on 401 and replays once (`TokenRefreshFilter`).
- *Mask secrets in logs?* `LogConfig.blacklistHeader(...)` plus `log().ifValidationFails()`.
- *Test an async API without sleeps?* Poll with Awaitility until the status is final, with a timeout.
- *Why idempotency keys?* Clients retry on timeouts; the key makes a retried payment return the original instead of charging twice.
- *Handle 429?* Respect `Retry-After`, cap the wait and the attempts.
- *Connect vs read timeout?* Establishing the connection vs waiting for the response.
- *Is `relaxedHTTPSValidation()` acceptable?* Only in disposable test environments; use a trust store otherwise.
- *What can you trust in a JWT?* Nothing until the signature is verified; then check `exp`, audience and scopes.
- *GraphQL error handling?* Errors arrive with HTTP 200 in an `errors` array.
- *SOAP vs REST testing?* XML envelope + `SOAPAction`, faults with 500, XSD instead of JSON Schema.
- *OpenAPI vs JSON Schema vs Pact?* Provider's documented API vs one payload's shape vs what consumers rely on.

---

## 11. Testing a real service

**Beginner**
- *What is RestAssuredMockMvc?* Rest Assured's given/when/then on top of Spring MockMvc: requests go straight into the controller layer with no HTTP server, so controller tests run in milliseconds. (`PaymentsMockMvcTest`)
- *Why check the database after an API call?* A 201 with the right body can still hide a wrong stored value (an unmasked card, a wrong amount). Payments teams verify both. (`PaymentsApiIT`)
- *What is an idempotency key?* A client-chosen key sent with a POST. The server stores it and returns the first result for a repeat, so a network retry cannot charge twice.

**Intermediate**
- *MockMvc or a random-port server?* MockMvc for most controller rules (fast, no port); a real server for filters, serialisation and the full stack, and anything a real client would notice.
- *How do you test that an event was published?* Subscribe before the action, trigger it through the API, then poll for one record with a time limit (`KafkaTestUtils.getSingleRecord`), and check its key and payload. Never `Thread.sleep`. (`PaymentEventsKafkaIT`)
- *Why Testcontainers if you already have H2?* H2 is not your production database. SQL dialect, types and constraint behaviour differ; Testcontainers runs the real engine in Docker and throws it away afterwards. (`PaymentsPostgresIT`)
- *What does the Luhn check catch?* Typing mistakes in a card number (one wrong digit, most swapped pairs), before the request goes to the card network.

**Advanced**
- *Schema validation or Pact?* A schema says what the provider promises to everyone. Pact records what each consumer actually uses, so the provider learns which change breaks whom. They complement each other.
- *Who writes the Pact contract, and how does it reach the provider?* The consumer writes it from its own tests; in a company it is published to a Pact Broker, the provider verifies it in its build, and `can-i-deploy` decides if a release is safe.
- *What is a provider state?* Data the provider sets up before replaying an interaction ("payment X exists"), done in a `@State` method, so contracts do not depend on shared test environments.
- *How would you map this to ISO 8583?* `responseCode` plays the role of field 39 (`00` approved, `51` insufficient funds); the masked PAN follows PCI DSS; the idempotency key is the same idea as a retrieval reference used to detect duplicates.

**Docs:** [Spring Boot testing](https://docs.spring.io/spring-boot/reference/testing/index.html), [Testcontainers](https://java.testcontainers.org/), [Pact](https://docs.pact.io/)

---

## 12. Quality, reporting and parallel runs

**Beginner**
- *Why Allure over the Surefire XML?* People read it: grouped by feature and severity, steps, the HTTP request and response attached, history across runs. The XML is for machines.
- *What does SpotBugs check that the compiler does not?* Bug patterns in the bytecode: possible nulls, mutable lists leaking out of objects, inconsistent locking, bad `equals`.
- *What is OWASP Dependency-Check?* It matches every library you use against known vulnerabilities (CVEs in the NVD) and can fail the build above a CVSS score.

**Intermediate**
- *How do you make a suite safe to run in parallel?* No static mutable state, per-thread state in `ThreadLocal` cleared after each test, thread-safe collections, unique data per test, random ports. (`ParallelSafetyTest`, `TestContext`)
- *Why must you clear a ThreadLocal?* Pool threads are reused; a leftover value leaks into the next test on that thread.
- *Checkstyle, SpotBugs, ArchUnit: what is the difference?* Source style and simple bug smells; bytecode bug patterns; dependency and design rules between classes and packages.
- *Why scan dependencies on a schedule as well as on PRs?* New CVEs are published for libraries you already use, with no change in your code.

**Advanced**
- *How do you generate API tests from OpenAPI?* Start from a valid example, break one schema rule per case (required, null, type, bounds, pattern, enum, extra field), expect 400. One change per case means a failure points at one rule. (`NegativeCaseGenerator`)
- *What did generated tests find here?* A 500 on a missing card number (`@Pattern` allows null), a 400 with no body for unreadable JSON, and silent acceptance of a number for a text field and of unknown fields.
- *Where does AI help in test design, and where does it not?* It helps draft business edge cases the schema cannot express. It must not decide the expected result; the spec and the business rules do, and a human reviews every suggestion.
- *How do you keep quality gates from being switched off?* Start with a small rule set that is green, fail the build, give every suppression a reason and a date, and add rules one at a time.

**Docs:** [Allure](https://allurereport.org/docs/), [ArchUnit](https://www.archunit.org/userguide/html/000_Index.html), [OWASP Dependency-Check](https://dependency-check.github.io/DependencyCheck/)

---

## 13. Framework design, CI/CD and reporting

**Intermediate**
- *Why a Maven wrapper?* Everyone and every CI agent uses the same Maven version without installing it.
- *Why run CI on Linux and Windows?* Path separators, line endings and file locking differ; developers here use Windows.
- *Why keep live API tests out of pull-request CI?* An outage on a free public service should not block merges; a scheduled job still watches them.

**Advanced**
- *How do you run tests in parallel safely?* No static mutable state, each test creates its own data, local servers on random ports (`LearningApiFixture` uses port 0).
- *How do you handle test order dependencies?* Avoid them; if a journey needs order, use `dependsOnMethods` so one failure skips dependants instead of cascading failures. (`CrudFlowTest`)
- *How do you keep dependencies current without breaking the build?* Dependabot with grouped updates, gated by CI and dependency review.

**Docs:** [Maven Surefire](https://maven.apache.org/surefire/maven-surefire-plugin/), [JUnit Platform](https://docs.junit.org/), [TestNG](https://testng.org/)

---

## Real enterprise scenarios to practise explaining

1. **Payments API returns 200 with an error inside the body.** Assert the business status field, not just the HTTP code; add a schema check for the error shape.
2. **A downstream card-network simulator is down every morning.** Mock it with WireMock for functional tests; keep a small scheduled live suite for the real integration.
3. **Tests pass locally, fail in CI.** Check hard-coded URLs/ports, test order, time zones, line endings and secrets missing in CI.
4. **A token expires halfway through a long suite.** Cache the token with its expiry and refresh it in a request filter.
5. **The suite takes 40 minutes.** Remove ordering, make tests independent, run classes in parallel, replace slow shared environments with mocks where the contract allows.

## Trade-offs and performance at a glance

| Choice | Faster / simpler | Costs |
| --- | --- | --- |
| Mocks over live services | Speed, determinism | May drift from reality |
| Schema validation | Broad contract coverage | Strict schemas break on harmless changes |
| Soft assertions | All failures in one run | Later checks can run on bad data |
| Retries | Fewer red builds from blips | Slower, can hide real bugs |
| BDD layer | Shared language with business | Extra layer to maintain |
