# Rest Assured API Testing: Learning Framework

[![API test suite](https://github.com/logeshlodi/project-rest-assured-api-framework/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/logeshlodi/project-rest-assured-api-framework/actions/workflows/ci.yml)
[![Live API smoke](https://github.com/logeshlodi/project-rest-assured-api-framework/actions/workflows/live-api-smoke.yml/badge.svg)](https://github.com/logeshlodi/project-rest-assured-api-framework/actions/workflows/live-api-smoke.yml)
![Java 25](https://img.shields.io/badge/Java-25-blue)
![Rest Assured 7](https://img.shields.io/badge/Rest%20Assured-7.0.1-green)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A runnable, beginner-to-advanced reference for REST API test automation in Java with **Rest Assured, TestNG and Cucumber**. It started in 2022 as a course project and has been modernized step by step without losing the original learning flow.

Every example runs offline against an in-process API or WireMock, so `./mvnw verify` is green on any machine and in CI. A separate, opt-in group calls real public APIs.

## New here? Start with these pages

| If you want to | Open |
| --- | --- |
| Learn API testing from zero: HTTP, JSON, your first test line by line, a 4-week plan | [docs/start-here.md](docs/start-here.md) |
| Look up syntax fast (requests, assertions, GPath, TestNG, Cucumber, Maven commands) | [docs/cheatsheet.md](docs/cheatsheet.md) |
| See the whole subject as a mind map, plus flow diagrams of a request, test design, the test pyramid and CI | [docs/mind-map.md](docs/mind-map.md) |
| Study everything in one book (Word or PDF): OOP, Rest Assured, strategy, 30 scenarios, 18 hard problems, 120 interview answers | [docs/complete-guide](docs/complete-guide/README.md) |
| Prepare for senior and lead interviews: strategy, design rounds, STAR stories, performance, security, AI testing, coding round | [docs/senior-guide](docs/senior-guide/README.md) |

Then follow [docs/learning-roadmap.md](docs/learning-roadmap.md) module by module.

## Learning objectives

By working through the modules you will be able to:

- Send every HTTP method and validate status, headers, cookies and JSON/XML bodies.
- Build request bodies seven different ways and choose the right one.
- Query JSON with GPath (`findAll`, `find`, `sum`, `max`) and Hamcrest matchers.
- Test Basic, Digest, Bearer, API-key and OAuth 2.0 client-credentials authentication.
- Drive one test from JSON, CSV and Excel data, and from generated data that repeats exactly with a fixed seed.
- Mock APIs with WireMock, including errors, latency, dropped connections and retries.
- Handle real-world API behaviour: redirects, gzip, token refresh, pagination, async jobs, ETags, idempotency, rate limits, timeouts, HTTPS, JWT, files, GraphQL, SOAP and OpenAPI contracts.
- Build a framework layer with Singleton, Strategy, Factory, Builder, Template Method, Object Mother, Observer, Chain of Responsibility and dependency injection.
- Test a real Spring Boot payments service: RestAssuredMockMvc, a running server with database checks, Kafka events, PostgreSQL in Testcontainers and Pact consumer-driven contracts.
- Run a suite like a team: Allure reports, safe parallel runs, Checkstyle, SpotBugs and ArchUnit gates, OWASP dependency scanning, and negative tests generated from OpenAPI.
- Validate contracts with JSON Schema and write BDD scenarios in Gherkin.
- Explain the trade-offs behind each technique in an interview.

## Technology stack

| Area | Tool | Version |
| --- | --- | --- |
| Language | Java (Temurin) | 25 LTS |
| Build | Maven via wrapper (`./mvnw`) | 3.10.3 |
| HTTP testing | Rest Assured (+ JSON Schema validator) | 7.0.1 |
| Test runner | TestNG on the JUnit Platform (`testng-engine`) | 7.12.0 / 1.1.0 |
| BDD | Cucumber (`cucumber-junit-platform-engine`) | 8.1.0 |
| Platform | JUnit Platform / Maven Surefire | 6.1.3 / 3.7.0 |
| Mocking | WireMock (standalone) | 3.13.3 |
| Async polling | Awaitility | 4.4.1 |
| JSON | Jackson, Gson, org.json | 2.23.1 / 2.15.0 / 20261213 |
| Excel | Apache POI | 6.0.1 |
| Generated test data | Datafaker (fixed seed) | 3.0.0 |
| Service under test | Spring Boot (Web MVC, Data JPA, Validation, Kafka), H2, PostgreSQL | 4.2.1 |
| Service testing | RestAssuredMockMvc, Spring Kafka test, Testcontainers, Pact JVM | 7.0.1 / 2.0.5 / 4.7.7 |
| Reporting | Allure Java / Allure report | 3.2.0 / 2.46.2 |
| Code quality | Checkstyle, SpotBugs, ArchUnit | 14.5.0 / 4.10.5 / 1.5.1 |
| Dependency scan | OWASP Dependency-Check | 13.1.0 |
| Logging | SLF4J with Logback (from Spring Boot) | |
| CI | GitHub Actions, Dependabot, dependency review | |

## Architecture

```mermaid
flowchart LR
    subgraph Tests
        T[TestNG classes<br/>*Test]
        C[Cucumber features<br/>CucumberRunner]
    end
    T -->|Rest Assured| F[LearningApiFixture<br/>in-process HTTP API]
    C -->|Rest Assured| F
    T -->|Rest Assured| W[WireMock]
    T -->|Rest Assured, MockMvc, Pact| PS[Payments service<br/>Spring Boot + H2 / Postgres + Kafka]
    T -.->|-Plive only:<br/>*LiveTest twins| P[(Public practice APIs:<br/>JSONPlaceholder, Restful-Booker,<br/>Postman Echo, httpbin, Duende demo,<br/>GraphQL, SOAP, PokeAPI, badssl)]
    S[Maven Surefire on the JUnit Platform] --> T
    S --> C
    S --> R[Reports:<br/>Allure, surefire-reports,<br/>cucumber-report.html]
    Q[Checkstyle, SpotBugs,<br/>ArchUnit] -.->|every verify| S
```

## Folder structure

```text
src/main/java/io/github/logeshlodi/apiframework/payments/
                        Module 12 The service under test: API, domain, service rules, Kafka events
src/test/java/io/github/logeshlodi/apiframework/
  crudflow/             Module 1  Original ordered CRUD flow: CrudFlowTest (TC2 -> TC1 -> TC4 -> TC3)
  crudflow/testcases/   Module 1  Create/Read/Update/DeleteFriendTestCase (TC2, TC1, TC4, TC3 in the course)
  crudflow/http/        Module 1  HttpMethodsClient: one method per HTTP verb
  crudflow/validation/, crudflow/utils/   Assertions, JSON parsing, env.properties loading
  basics/               Module 2  GET, PATCH, HEAD, OPTIONS, extracting a Response
  payloads/             Module 3  POJOs, Builder, seven payload styles, form params
  assertions/           Module 4  Hamcrest, GPath queries, JsonPath on files, SoftAssert
  advanced/             Module 5  Specs, filters, XML, auth, cookies, upload, schema, records;
                                  OAuthAndProfilesTest, ExternalDataApiTest (second approaches)
  auth/                 Module 5  OAuth 2.0 client credentials
  datadriven/           Module 6  JSON / CSV / Excel data providers
  mocking/              Module 7  WireMock stubs, faults, latency, retry
  live/                 Module 8  Real public APIs (group "live") and PublicApis, the list of live targets
  **/*LiveTest.java     Live twin of each lesson, next to it, against a public practice API (docs/live-api-examples.md)
  cucumber/             Module 9  Steps sharing a ScenarioContext (dependency injection) + CucumberRunner (JUnit Platform suite)
  framework/            Module 10 Config Singleton, auth Strategy/Factory, API clients, fluent builder, base test, listener
  designpatterns/       Module 10 Runnable tests for each pattern
  filters/, resilience/, httpconfig/, security/, files/, protocols/, contract/
                        Module 11 Rest Assured in depth (see docs/rest-assured-in-depth.md)
  service/              Module 12 MockMvc, real server + DB, Kafka, Testcontainers Postgres
  service/contract/     Module 12 Pact consumer and provider contracts
  reporting/            Module 13 Allure labels, steps and attachments
  parallel/             Module 13 ThreadLocal state, parallel invocations and data rows
  quality/              Module 13 ArchUnit architecture rules
  generated/            Module 13 Negative tests generated from the OpenAPI spec
  models/               Java records used across modules
  support/              LearningApiFixture, RetryAnalyzer, EnvironmentConfig
src/test/resources/
  config/               local, dev, qa, stage settings (no secrets)
  environments/         local, qa profiles for EnvironmentConfig (no secrets)
  features/             friends.feature, users.feature
  openapi/, xsd/        OpenAPI specs (learning API, payments) and XML schema and XML schema for contract checks
  schemas/              JSON Schema for contract tests
  pacts/                Pact contract shared by the consumer and provider tests
  testdata/             users.json, users.csv, users.xlsx, lotto.json
  data/                 users.csv, users.json for ExternalDataApiTest
  payloads/             External JSON request body
config/                 Checkstyle, SpotBugs and Dependency-Check settings
suites/                 TestNG suites: all-modules.xml (every module), crud-flow.xml (the original
                        TestNG.xml: CRUD flow only), crud-and-advanced.xml (the laptop TestNG.xml)
reference/              Original course data files (json-server databases)
docs/                   Learning roadmap, guides, complete guide (Word and PDF), interview prep, setup, modernization report
```

## Prerequisites

- **JDK 25** (Temurin recommended). Check with `java -version`.
- Nothing else: the Maven wrapper downloads Maven 3.10.3 on first use. A local Maven 3.9+ also works.
- Optional: Docker, only for the PostgreSQL Testcontainers tests (`-Pcontainers`).
- Optional: Node.js, only to run the CRUD flow against json-server.

## Quick start

```bash
git clone https://github.com/logeshlodi/project-rest-assured-api-framework.git
cd project-rest-assured-api-framework
./mvnw verify          # Windows: mvnw.cmd verify
```

Expected result: `Tests run: 213, Failures: 0, Errors: 0, Skipped: 1` (the skip is the first, deliberately failing attempt of the retry example).

## Running tests

| Goal | Command |
| --- | --- |
| Everything except live tests | `./mvnw verify` |
| One class | `./mvnw test -Dtest=DataDrivenTest` |
| One method | `./mvnw test -Dtest=HttpVerbsTest#patchIsAPartialUpdate` |
| The original CRUD flow | `./mvnw test -Dtest=CrudFlowTest` |
| Cucumber only | `./mvnw test -Dtest=CucumberRunner` |
| Cucumber by tag | `./mvnw test -Dtest=CucumberRunner -Dcucumber.filter.tags="@smoke"` |
| Live public APIs only (every `*LiveTest` twin and `@live` feature) | `./mvnw verify -Plive` |
| Payments service tests | `./mvnw test -Dtest='io/github/logeshlodi/apiframework/service/**/*'` |
| PostgreSQL in Docker (Testcontainers) | `./mvnw verify -Pcontainers` |
| Whole suite in parallel (4 threads) | `./mvnw verify -Pparallel` |
| Allure HTML report | `./mvnw verify allure:report` (or `allure:serve`) |
| OWASP dependency scan | `./mvnw verify -Psecurity -DskipTests` (set `NVD_API_KEY`) |
| Framework tests against another environment | `./mvnw test -Dtest='io/github/logeshlodi/apiframework/designpatterns/*' -Denv=qa` (needs real URLs and secrets) |
| From the IDE | Run any `*Test` class or any file in `suites/` directly |
| The original TestNG.xml run (TestNG command line, CRUD flow only) | `./mvnw verify -Ptestng-xml` |
| Another suite XML with the TestNG command line | `./mvnw verify -Ptestng-xml -Dtestng.suite=suites/crud-and-advanced.xml` |
| Cucumber command line (`io.cucumber.core.cli.Main`, as the original pom did) | `./mvnw verify -Pcucumber-cli` (pick scenarios with `-Dcucumber.cli.tags="@smoke"`) |

### Other ways to start the tests (restored from the old version)

The original project started its tests two other ways, and both still work:

- **A TestNG suite XML.** The original pom ran `TestNG.xml`, a suite with only the ordered CRUD
  flow. That file is `suites/crud-flow.xml` now; `suites/crud-and-advanced.xml` is the laptop
  version that also runs the three `advanced` classes. Surefire 3.6+ no longer reads suite XMLs,
  so `-Ptestng-xml` starts TestNG's own command line (`org.testng.TestNG`) with the file instead.
  Reports go to `target/testng-xml-output/`.
- **The Cucumber command line.** The original pom ran the features with `io.cucumber.core.cli.Main`
  through the exec plugin. `-Pcucumber-cli` does the same (reports in
  `target/cucumber-cli-report.html` and `.json`); `CucumberRunner` is the JUnit Platform way.

Both profiles skip the normal Surefire run, so they show only what that way of starting runs.
CI runs all three in the "Suite XML and Cucumber CLI runs" job.

### Run the CRUD flow against json-server

The original course ran TC1-TC4 (now `crudflow/testcases/*FriendTestCase`) against [json-server](https://github.com/typicode/json-server) on port 3000. That still works:

```bash
cp reference/data-base.json db.json
npx json-server@0.17.4 --port 3000 db.json
# in a second terminal
./mvnw test -Dtest=CrudFlowTest -Dapi.base.url=http://localhost:3000
```

The flow creates friend 999, reads, updates and deletes it, so `db.json` ends as it started.

## Configuration

The base URL for the CRUD flow is resolved in this order: `-Dapi.base.url`, then the `API_BASE_URL` environment variable, then `env.properties`. Without either override the tests start their own local API. Secrets are never read from files in Git: the OAuth and Restful-Booker examples read `LEARNING_CLIENT_SECRET`, `RESTFUL_BOOKER_USERNAME` and `RESTFUL_BOOKER_PASSWORD` from the environment and fall back to the public demo values.

## Reports

| Report | Location |
| --- | --- |
| Per-class TestNG/JUnit results | `target/surefire-reports/` |
| Cucumber HTML | `target/cucumber-report.html` |
| Cucumber JSON (for other tools) | `target/cucumber-report.json` |
| Allure (all engines, with HTTP calls) | `target/site/allure-maven-plugin/index.html` after `allure:report` |
| Checkstyle and SpotBugs | `target/checkstyle-result.xml`, `target/spotbugsXml.xml` |

CI uploads them as artifacts on every run, for both Linux and Windows.

## Learning roadmap

| # | Module | Start here |
| --- | --- | --- |
| 1 | CRUD flow, POJOs, properties | `crudflow/CrudFlowTest.java` |
| 2 | HTTP methods and responses | `basics/HttpVerbsTest.java` |
| 3 | Request bodies | `payloads/PayloadStylesTest.java` |
| 4 | Assertions and JSON path | `assertions/AssertionStylesTest.java` |
| 5 | Specs, auth, cookies, upload, XML, schema, profiles, API versioning | `advanced/AdvancedApiTest.java`, `auth/`, `advanced/OAuthAndProfilesTest.java` |
| 6 | Data-driven testing | `datadriven/DataDrivenTest.java`, `advanced/ExternalDataApiTest.java` |
| 7 | Mocking and retries | `mocking/WireMockStubbingTest.java` |
| 8 | Real public APIs | `live/PublicApiLiveTest.java`, then any `*LiveTest` twin, [docs/live-api-examples.md](docs/live-api-examples.md) |
| 9 | BDD with Cucumber | `src/test/resources/features/` |
| 10 | Framework design patterns | `designpatterns/ApiClientPatternTest.java`, [docs/design-patterns.md](docs/design-patterns.md) |
| 11 | Rest Assured in depth | [docs/rest-assured-in-depth.md](docs/rest-assured-in-depth.md) |
| 12 | Testing a real service | `service/PaymentsMockMvcTest.java`, [docs/testing-a-real-service.md](docs/testing-a-real-service.md) |
| 13 | Quality, reporting and parallel runs | `generated/GeneratedNegativeTest.java`, [docs/quality-and-reporting.md](docs/quality-and-reporting.md) |
| 14 | CI/CD and reporting | `.github/workflows/` |

Exercises and "done when" checks for each module are in [docs/learning-roadmap.md](docs/learning-roadmap.md). Explanations and code patterns are in [docs/rest-assured-learning-guide.md](docs/rest-assured-learning-guide.md).

## Documentation map

| Guide | What it covers |
| --- | --- |
| [Complete guide (Word and PDF)](docs/complete-guide/README.md) | Every topic in one 57-page book, with scenarios, hard problems, interview answers and exercises |
| [Senior SDET interview guide (Word and PDF)](docs/senior-guide/README.md) | Book 2: lead rounds, design questions, stories, performance, security, AI testing, coding round |
| [start-here.md](docs/start-here.md) | Absolute beginner: concepts, setup, first test, learning plan, glossary |
| [cheatsheet.md](docs/cheatsheet.md) | All the syntax on one page |
| [mind-map.md](docs/mind-map.md) | Mind map and flow diagrams |
| [learning-roadmap.md](docs/learning-roadmap.md) | 15 modules, each with an exercise and a "done when" check |
| [rest-assured-learning-guide.md](docs/rest-assured-learning-guide.md) | Modules 1 to 8 explained |
| [design-patterns.md](docs/design-patterns.md) | Module 10: framework design patterns |
| [rest-assured-in-depth.md](docs/rest-assured-in-depth.md) | Module 11: filters, async, idempotency, JWT, GraphQL, SOAP, OpenAPI |
| [testing-a-real-service.md](docs/testing-a-real-service.md) | Module 12: Spring Boot service, database, Kafka, Testcontainers, Pact |
| [quality-and-reporting.md](docs/quality-and-reporting.md) | Module 13: Allure, parallel runs, quality gates, OWASP, generated tests, AI |
| [interview-prep.md](docs/interview-prep.md) | Questions and answers for every module |
| [setup-and-troubleshooting.md](docs/setup-and-troubleshooting.md) | IDE set-up, CI, fixes for common errors |
| [modernization-report.md](docs/modernization-report.md) | What changed from the 2022 original and why |
| [laptop-files.md](docs/laptop-files.md) | More ways: OAuth, environment profiles, API versioning and data-driven tests written a second way |

## Interview preparation

[docs/interview-prep.md](docs/interview-prep.md) has beginner, intermediate and advanced questions with short answers for every module, plus enterprise scenarios, common mistakes and links to official documentation.

To present the framework itself, start with [How to explain this repo in an interview](docs/interview-prep.md#how-to-explain-this-repo-in-an-interview): a two-minute answer, design choices, one problem solved and the follow-up questions to expect.

## Troubleshooting

| Symptom | Fix |
| --- | --- |
| `Rule 0: RequireJavaVersion failed` | Install JDK 25 and point `JAVA_HOME` at it. |
| `mvnw: Permission denied` | `chmod +x mvnw` or run `sh mvnw verify`. |
| Live tests fail | Public demo APIs can be down or rate-limited; the default build never depends on them. |
| Corporate proxy blocks Maven Central | Configure `~/.m2/settings.xml` with your proxy or internal mirror. |

More, including IntelliJ, Eclipse, VS Code and Docker setup, in [docs/setup-and-troubleshooting.md](docs/setup-and-troubleshooting.md).

## Best practices this project follows

- Tests are independent and deterministic by default; network-dependent tests are opt-in.
- Shared configuration lives in request/response specifications, not copied into each test.
- Logging only on failure (`log().ifValidationFails()`), so tokens are not printed on green runs.
- Contracts are checked with JSON Schema; business rules with explicit assertions.
- Dependencies are kept current by Dependabot, grouped by library family, and gated by CI.

## Future enhancements

See "Future improvements" in [docs/modernization-report.md](docs/modernization-report.md): publishing the Allure report to GitHub Pages, a Pact Broker with `can-i-deploy`, performance tests with Gatling, and mutation testing with PIT.

## Contributing, security and licence

See [CONTRIBUTING.md](CONTRIBUTING.md) and [SECURITY.md](SECURITY.md). Release history is in [CHANGELOG.md](CHANGELOG.md). The code is released under the [MIT License](LICENSE).
