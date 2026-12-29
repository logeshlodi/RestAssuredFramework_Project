# Changelog

All notable changes to this learning project. Dates are in YYYY-MM-DD.

## Unreleased

### Interview notes (December 29, 2026)
- `docs/interview-prep.md`: new section "How to explain this repo in an interview" (two-minute answer walking through the config, client, test, reporting and CI layers; design choices; one problem solved; follow-up questions; improvements), linked from the README.

## [2.4.0] - unreleased

### Added (coverage round)
- `framework.auth.DigestAuth`, a fifth `AuthStrategy` (`auth.type=digest`, settings `auth.digest.username` and `auth.digest.password` in `config/local.properties`), and a Digest endpoint in `LearningApiFixture` that issues a nonce and checks the hash. `auth.DigestAuthTest` (5 tests) and its live twin `auth.DigestAuthLiveTest` (3, httpbin.org).
- `httpconfig.RedirectsAndCompressionTest` (7 tests): redirects followed, stopped and limited, gzip on and off, repeated and encoded query parameters, on new fixture routes; live twin `httpconfig.RedirectsAndCompressionLiveTest` (5, httpbin.org).
- `suites/all-modules.xml` lists the four classes. The default build is now 213 tests (1 skipped on purpose) and the live run 133.

### Restored from the old version
- `suites/crud-flow.xml`: the original `TestNG.xml` (only the ordered CRUD flow, `parallel="tests"`, `thread-count="5"`, `preserve-order="true"`). It had been folded into `suites/all-modules.xml`.
- `suites/crud-and-advanced.xml`: the laptop `TestNG.xml` (CRUD flow plus `AdvancedApiTest`, `OAuthAndProfilesTest`, `ExternalDataApiTest`).
- `-Ptestng-xml`: runs a suite XML with TestNG's command line, the way the original pom ran `TestNG.xml` (`-Dtestng.suite=...` picks the file).
- `-Pcucumber-cli`: runs the features with Cucumber's command line (`io.cucumber.core.cli.Main`), as the original pom's `run-cucumber-features` exec execution did.
- CI job "Suite XML and Cucumber CLI runs" runs all three on every push and pull request.

### Changed
- Shared naming convention (the same rules as the other learning repos): one base package `io.github.logeshlodi.apiframework` with lowercase subpackages. `Org.Testing.*` became `advanced`, `assertions`, `auth`, `basics`, `contract`, `cucumber`, `datadriven`, `designpatterns`, `files`, `filters`, `framework.*`, `generated`, `httpconfig`, `live`, `mocking`, `models`, `parallel`, `payloads`, `protocols`, `quality`, `reporting`, `resilience`, `security`, `service`, `support`; the payments service moved from `com.logesh.payments` to `io.github.logeshlodi.apiframework.payments`.
- The original CRUD flow is one `crudflow` package: `TestTrigger.Trigger` → `crudflow.CrudFlowTest`, `TriggerLiveTest` → `CrudFlowLiveTest`, `TestCases.TC1`-`TC4` → `crudflow.testcases.ReadFriendTestCase`, `CreateFriendTestCase`, `DeleteFriendTestCase`, `UpdateFriendTestCase` (method `run()`), `TestSteps.HttpMethods` → `crudflow.http.HttpMethodsClient`, `TestResponseValidation.ResponseValidations` → `crudflow.validation.ResponseValidationUtils`, `TestUtilities.JsonResParsing` → `crudflow.utils.JsonResponseUtils`, `PropertiesFileLoad` → `PropertiesFileUtils`.
- `RunCucumberTest` → `cucumber.CucumberRunner`; Surefire now includes `**/*Runner.java` in place of `**/Trigger.java`, so the same tests run.
- Maven coordinates: `io.github.logeshlodi:project-rest-assured-api-framework` (was `com.logesh.api:rest-assured-framework`).
- Files: `TestNG.xml` → `suites/all-modules.xml`, `Env.properties` → `env.properties`, `Reference/` → `reference/` (`data_BK.json` → `data-backup.json`, `data_Base.json` → `data-base.json`), every `docs/*.md` to lowercase kebab-case (`LAPTOP-EXAMPLES.md` → `laptop-files.md`), and the guide books to `rest-assured-complete-learning-guide.*` and `senior-sdet-interview-guide.*`.
- Clearer names for a few short variables (Luhn `digit`, lambda parameters such as `body`, `line`, `payment`, `fieldError`).

### Added
- Module 6, generated test data: `datadriven/TestDataFactory` (Datafaker 3.0.0 with a fixed, overridable seed and a fixed "today") and `GeneratedTestDataTest` (23 tests: same seed gives the same data, a booking round trip through `/echo`, 20 generated rows checked against one rule set, negative cases from one changed field). Added to `suites/all-modules.xml`. Idea from the bookmarked amuthansakthivel/RestAssuredAprilMonthFramework; the code is new.
- Live twins: every lesson that calls an API now has a `*LiveTest` class next to it (and `features/live/*.feature`) that runs the same lesson against a free public practice API: JSONPlaceholder, Restful-Booker, Postman Echo, httpbin.org, Duende's demo identity server, the Countries GraphQL API, W3Schools' SOAP TempConvert service, PokeAPI and badssl.com. `Live.PublicApis`, `Framework.client.PostsApiClient`, RS256 checks in `Security.Jwt`, `environments/live.properties`, `openapi/jsonplaceholder.yaml`, `docs/live-api-examples.md`. The Live API smoke workflow runs them all and now also runs on pull requests that change tests.
- Laptop examples as a second approach: `OAuthAndProfilesTest` (OAuth client credentials, environment profiles, API versioning), `ExternalDataApiTest` (CSV, JSON and in-memory Excel data), `Support.EnvironmentConfig`, `environments/` and `data/` resources; `LearningApiFixture` serves `/versioned/v1/users/42`; `docs/laptop-files.md`.
- Phase D, quality and reporting: Allure 3 reports for TestNG, Jupiter and Cucumber with every Rest Assured call attached; `allure:report` in CI.
- `ThreadLocal` `TestContext`, `ParallelSafetyTest` and a `parallel` profile (TestNG classes on four threads).
- Checkstyle 14.5.0 and SpotBugs 4.10.5 in every `verify`; ArchUnit architecture rules.
- OWASP Dependency-Check 13.1.0 (`security` profile) and a weekly `dependency-scan.yml` workflow.
- `payments-api.yaml`, `NegativeCaseGenerator` and `GeneratedNegativeTest` (17 cases from the OpenAPI schema).
- `docs/quality-and-reporting.md`, roadmap module 13, interview section.
- Beginner docs: `docs/start-here.md` (from zero), `docs/cheatsheet.md`, `docs/mind-map.md` (mind map and flow diagrams); README "start here" and documentation map.

### Fixed
- Payments service: a missing or null `currency` or `cardNumber` returned 500; now 400.
- Payments service: unreadable JSON returned 400 with no body; now a problem document.
- Payments service: JSON numbers in text fields and unknown fields were accepted; JSON is now read strictly.
- Payments service: the service layer no longer depends on the web layer's request type (`PaymentCommand`).
- Records copy their lists; `LearningApiFixture.baseUrl()` is synchronized (SpotBugs findings).

## [2.3.0] - 2026-12-21

### Added
- Phase C, testing a real service: a Spring Boot 4.2.1 card payments service (`src/main/java/com/logesh/payments`) with idempotency keys, Luhn checks, ISO-style response codes, masked card numbers and `payments.created` Kafka events.
- Service tests: RestAssuredMockMvc, a random-port server with database checks, `@EmbeddedKafka`, PostgreSQL 17 in Testcontainers (group `containers`, `-Pcontainers`, own Linux CI job), Pact consumer and provider contracts.
- `docs/testing-a-real-service.md`, roadmap module 12, interview section.

### Changed
- Logging moved from slf4j-simple to Logback (Spring Boot's default), with `logback-test.xml`; log4j-to-slf4j is no longer needed.
- Surefire also runs `*IT` classes; Pact usage data is switched off.

## [2.2.0] - 2026-12-21

### Added
- Phase B, Rest Assured in depth: token-refresh filter and header masking; pagination, async polling with Awaitility, ETag/304, idempotency keys and 429 back-off (WireMock); connect/read timeouts and HTTPS; JWT claims and signatures; file downloads with checksums and multipart uploads; GraphQL; SOAP, XML namespaces, faults and XSD; OpenAPI schema checks.
- `docs/rest-assured-in-depth.md`, roadmap module 11, interview section.
- Dependencies: Awaitility 4.4.1, Jackson 3 BOM 3.3.1 with YAML, Jackson 2 BOM.

## [2.1.0] - 2026-12-21

### Added
- Phase A, framework design patterns (`Org.Testing.Framework`): Singleton `ConfigManager` with local/dev/qa/stage files, auth Strategy (Basic, Bearer, API key, cached OAuth 2.0, Null Object) with a Factory, `SpecFactory`, API clients with typed records and `Page<T>` via `TypeRef`, fluent `ApiRequest`, Template Method `BaseApiTest`, `FriendMother`, `CorrelationIdFilter`, `ApiTestListener`.
- `Org.Testing.DesignPatterns` tests and `docs/design-patterns.md`.
- Cucumber steps split into `FriendsSteps`, `UsersSteps` and `CommonSteps` sharing a PicoContainer-injected `ScenarioContext`.

### Changed
- Maven wrapper now downloads Maven 3.10.3 (Dependabot, PR 26).
- Local fixture: POST /friends requires a string `firstName`; new GET /debug/headers.

## [2.0.0] - 2026-12-21

### Added
- Learning modules: HTTP verbs (PATCH/HEAD/OPTIONS), seven payload styles and the Builder pattern, Hamcrest/GPath/soft assertions, OAuth 2.0 client credentials, JSON/CSV/Excel data-driven tests, WireMock mocking with faults, latency and retries, live tests against JSONPlaceholder and Restful-Booker.
- Cucumber `users.feature` with Background, Scenario Outline and tags.
- Maven wrapper (Maven 3.9.16), CI on Ubuntu and Windows, scheduled live API workflow.
- MIT `LICENSE`.
- Docs: learning roadmap, interview prep, setup and troubleshooting, modernization report; contributing, security, PR and issue templates, CODEOWNERS.

### Changed
- Rest Assured 7.0.0 -> 7.0.1; Surefire 3.5.6 -> 3.7.0. TestNG and Cucumber now run on the JUnit Platform (testng-engine, cucumber-junit-platform-engine); exec-maven-plugin removed.
- Original CRUD flow: Java naming, correct TestNG assert order, GET by id, `dependsOnMethods`, per-request Gson mapper, SLF4J logging; it now also runs against json-server.
- `LegacyApiFixture` renamed `LearningApiFixture` and extended.
- Dependabot groups related libraries.

### Removed
- Eclipse metadata (`.classpath` referenced a local `D:/` jar); IDEs regenerate it from `pom.xml`.
- Offline `dummy.restapiexample.com` URL from `env.properties`.
- `reference/API Testing.pdf`, a third-party book that should not be redistributed from a public repository.

### Fixed
- POJO fields serialized as `FirstName` by Gson; invalid JSON in `reference/data-backup.json`.

## [1.0.0] - 2026-12-15 (state before the 2.0 modernization)
- Java 25, Rest Assured 7, TestNG 7.12, Cucumber 8, in-process API fixture, advanced Rest Assured examples, learning guide, GitHub Actions CI.

## 2022-03 to 2024-04
- Original course project: TestNG CRUD flow (TC1-TC4) against json-server.
