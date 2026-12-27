# Rest Assured API Testing: Learning Framework

[![API test suite](https://github.com/logeshlodi/RestAssuredFramework_Project/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/logeshlodi/RestAssuredFramework_Project/actions/workflows/ci.yml)
[![Live API smoke](https://github.com/logeshlodi/RestAssuredFramework_Project/actions/workflows/live-api-smoke.yml/badge.svg)](https://github.com/logeshlodi/RestAssuredFramework_Project/actions/workflows/live-api-smoke.yml)
![Java 25](https://img.shields.io/badge/Java-25-blue)
![Rest Assured 7](https://img.shields.io/badge/Rest%20Assured-7.0.1-green)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A runnable, beginner-to-advanced reference for REST API test automation in Java with **Rest Assured, TestNG and Cucumber**. It started in 2022 as a course project and has been modernized step by step without losing the original learning flow.

Every example runs offline against an in-process API or WireMock, so `./mvnw verify` is green on any machine and in CI. A separate, opt-in group calls real public APIs.

## New here? Start with these pages

| If you want to | Open |
| --- | --- |
| Learn API testing from zero: HTTP, JSON, your first test line by line, a 4-week plan | [docs/START-HERE.md](docs/START-HERE.md) |
| Look up syntax fast (requests, assertions, GPath, TestNG, Cucumber, Maven commands) | [docs/CHEATSHEET.md](docs/CHEATSHEET.md) |
| See the whole subject as a mind map, plus flow diagrams of a request, test design, the test pyramid and CI | [docs/MIND-MAP.md](docs/MIND-MAP.md) |
| Study everything in one book (Word or PDF): OOP, Rest Assured, strategy, 30 scenarios, 18 hard problems, 120 interview answers | [docs/complete-guide](docs/complete-guide/README.md) |
| Prepare for senior and lead interviews: strategy, design rounds, STAR stories, performance, security, AI testing, coding round | [docs/senior-guide](docs/senior-guide/README.md) |

Then follow [docs/LEARNING-ROADMAP.md](docs/LEARNING-ROADMAP.md) module by module.

## Learning objectives

By working through the modules you will be able to:

- Send every HTTP method and validate status, headers, cookies and JSON/XML bodies.
- Build request bodies seven different ways and choose the right one.
- Query JSON with GPath (`findAll`, `find`, `sum`, `max`) and Hamcrest matchers.
- Test Basic, Bearer, API-key and OAuth 2.0 client-credentials authentication.
- Drive one test from JSON, CSV and Excel data.
- Mock APIs with WireMock, including errors, latency, dropped connections and retries.
- Handle real-world API behaviour: token refresh, pagination, async jobs, ETags, idempotency, rate limits, timeouts, HTTPS, JWT, files, GraphQL, SOAP and OpenAPI contracts.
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
        T[TestNG classes<br/>*Test + Trigger]
        C[Cucumber features<br/>RunCucumberTest]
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
src/main/java/com/logesh/payments/
                        Module 12 The service under test: API, domain, service rules, Kafka events
src/test/java/Org/Testing/
  TestTrigger/          Module 1  Original ordered CRUD flow (TC2 -> TC1 -> TC4 -> TC3)
  TestCases/            Module 1  TC1-TC4 step-by-step test cases
  TestSteps/            Module 1  HttpMethods: one method per HTTP verb
  TestResponseValidation/, TestUtilities/   Assertions, JSON parsing, Env.properties loading
  Basics/               Module 2  GET, PATCH, HEAD, OPTIONS, extracting a Response
  Payloads/             Module 3  POJOs, Builder, seven payload styles, form params
  Assertions/           Module 4  Hamcrest, GPath queries, JsonPath on files, SoftAssert
  Advanced/             Module 5  Specs, filters, XML, auth, cookies, upload, schema, records;
                                  OAuthAndProfilesTest, ExternalDataApiTest (second approaches)
  Auth/                 Module 5  OAuth 2.0 client credentials
  DataDriven/           Module 6  JSON / CSV / Excel data providers
  Mocking/              Module 7  WireMock stubs, faults, latency, retry
  Live/                 Module 8  Real public APIs (group "live") and PublicApis, the list of live targets
  **/*LiveTest.java     Live twin of each lesson, next to it, against a public practice API (docs/LIVE-API-EXAMPLES.md)
  Cucumber/             Module 9  Steps sharing a ScenarioContext (dependency injection) + JUnit Platform suite
  Framework/            Module 10 Config Singleton, auth Strategy/Factory, API clients, fluent builder, base test, listener
  DesignPatterns/       Module 10 Runnable tests for each pattern
  Filters/, Resilience/, HttpConfig/, Security/, Files/, Protocols/, Contract/
                        Module 11 Rest Assured in depth (see docs/REST-ASSURED-IN-DEPTH.md)
  Service/              Module 12 MockMvc, real server + DB, Kafka, Testcontainers Postgres
  Service/contract/     Module 12 Pact consumer and provider contracts
  Reporting/            Module 13 Allure labels, steps and attachments
  Parallel/             Module 13 ThreadLocal state, parallel invocations and data rows
  Quality/              Module 13 ArchUnit architecture rules
  Generated/            Module 13 Negative tests generated from the OpenAPI spec
  Models/               Java records used across modules
  Support/              LearningApiFixture, RetryAnalyzer, EnvironmentConfig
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
Reference/              Original course data files (json-server databases)
docs/                   Learning roadmap, guides, complete guide (Word and PDF), interview prep, setup, modernization report
```

## Prerequisites

- **JDK 25** (Temurin recommended). Check with `java -version`.
- Nothing else: the Maven wrapper downloads Maven 3.10.3 on first use. A local Maven 3.9+ also works.
- Optional: Docker, only for the PostgreSQL Testcontainers tests (`-Pcontainers`).
- Optional: Node.js, only to run the CRUD flow against json-server.

## Quick start

```bash
git clone https://github.com/logeshlodi/RestAssuredFramework_Project.git
cd RestAssuredFramework_Project
./mvnw verify          # Windows: mvnw.cmd verify
```

Expected result: `Tests run: 178, Failures: 0, Errors: 0, Skipped: 1` (the skip is the first, deliberately failing attempt of the retry example).

## Running tests

| Goal | Command |
| --- | --- |
| Everything except live tests | `./mvnw verify` |
| One class | `./mvnw test -Dtest=DataDrivenTest` |
| One method | `./mvnw test -Dtest=HttpVerbsTest#patchIsAPartialUpdate` |
| The original CRUD flow | `./mvnw test -Dtest=Trigger` |
| Cucumber only | `./mvnw test -Dtest=RunCucumberTest` |
| Cucumber by tag | `./mvnw test -Dtest=RunCucumberTest -Dcucumber.filter.tags="@smoke"` |
| Live public APIs only (every `*LiveTest` twin and `@live` feature) | `./mvnw verify -Plive` |
| Payments service tests | `./mvnw test -Dtest='Org/Testing/Service/**/*'` |
| PostgreSQL in Docker (Testcontainers) | `./mvnw verify -Pcontainers` |
| Whole suite in parallel (4 threads) | `./mvnw verify -Pparallel` |
| Allure HTML report | `./mvnw verify allure:report` (or `allure:serve`) |
| OWASP dependency scan | `./mvnw verify -Psecurity -DskipTests` (set `NVD_API_KEY`) |
| Framework tests against another environment | `./mvnw test -Dtest='Org/Testing/DesignPatterns/*' -Denv=qa` (needs real URLs and secrets) |
| From the IDE | Run any `*Test` class or `TestNG.xml` directly |

### Run the CRUD flow against json-server

The original course ran TC1-TC4 against [json-server](https://github.com/typicode/json-server) on port 3000. That still works:

```bash
cp Reference/data_Base.json db.json
npx json-server@0.17.4 --port 3000 db.json
# in a second terminal
./mvnw test -Dtest=Trigger -Dapi.base.url=http://localhost:3000
```

The flow creates friend 999, reads, updates and deletes it, so `db.json` ends as it started.

## Configuration

The base URL for the CRUD flow is resolved in this order: `-Dapi.base.url`, then the `API_BASE_URL` environment variable, then `Env.properties`. Without either override the tests start their own local API. Secrets are never read from files in Git: the OAuth and Restful-Booker examples read `LEARNING_CLIENT_SECRET`, `RESTFUL_BOOKER_USERNAME` and `RESTFUL_BOOKER_PASSWORD` from the environment and fall back to the public demo values.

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
| 1 | CRUD flow, POJOs, properties | `TestTrigger/Trigger.java` |
| 2 | HTTP methods and responses | `Basics/HttpVerbsTest.java` |
| 3 | Request bodies | `Payloads/PayloadStylesTest.java` |
| 4 | Assertions and JSON path | `Assertions/AssertionStylesTest.java` |
| 5 | Specs, auth, cookies, upload, XML, schema, profiles, API versioning | `Advanced/AdvancedApiTest.java`, `Auth/`, `Advanced/OAuthAndProfilesTest.java` |
| 6 | Data-driven testing | `DataDriven/DataDrivenTest.java`, `Advanced/ExternalDataApiTest.java` |
| 7 | Mocking and retries | `Mocking/WireMockStubbingTest.java` |
| 8 | Real public APIs | `Live/PublicApiLiveTest.java`, then any `*LiveTest` twin, [docs/LIVE-API-EXAMPLES.md](docs/LIVE-API-EXAMPLES.md) |
| 9 | BDD with Cucumber | `src/test/resources/features/` |
| 10 | Framework design patterns | `DesignPatterns/ApiClientPatternTest.java`, [docs/DESIGN-PATTERNS.md](docs/DESIGN-PATTERNS.md) |
| 11 | Rest Assured in depth | [docs/REST-ASSURED-IN-DEPTH.md](docs/REST-ASSURED-IN-DEPTH.md) |
| 12 | Testing a real service | `Service/PaymentsMockMvcTest.java`, [docs/TESTING-A-REAL-SERVICE.md](docs/TESTING-A-REAL-SERVICE.md) |
| 13 | Quality, reporting and parallel runs | `Generated/GeneratedNegativeTest.java`, [docs/QUALITY-AND-REPORTING.md](docs/QUALITY-AND-REPORTING.md) |
| 14 | CI/CD and reporting | `.github/workflows/` |

Exercises and "done when" checks for each module are in [docs/LEARNING-ROADMAP.md](docs/LEARNING-ROADMAP.md). Explanations and code patterns are in [docs/REST-ASSURED-LEARNING-GUIDE.md](docs/REST-ASSURED-LEARNING-GUIDE.md).

## Documentation map

| Guide | What it covers |
| --- | --- |
| [Complete guide (Word and PDF)](docs/complete-guide/README.md) | Every topic in one 57-page book, with scenarios, hard problems, interview answers and exercises |
| [Senior SDET interview guide (Word and PDF)](docs/senior-guide/README.md) | Book 2: lead rounds, design questions, stories, performance, security, AI testing, coding round |
| [START-HERE.md](docs/START-HERE.md) | Absolute beginner: concepts, setup, first test, learning plan, glossary |
| [CHEATSHEET.md](docs/CHEATSHEET.md) | All the syntax on one page |
| [MIND-MAP.md](docs/MIND-MAP.md) | Mind map and flow diagrams |
| [LEARNING-ROADMAP.md](docs/LEARNING-ROADMAP.md) | 15 modules, each with an exercise and a "done when" check |
| [REST-ASSURED-LEARNING-GUIDE.md](docs/REST-ASSURED-LEARNING-GUIDE.md) | Modules 1 to 8 explained |
| [DESIGN-PATTERNS.md](docs/DESIGN-PATTERNS.md) | Module 10: framework design patterns |
| [REST-ASSURED-IN-DEPTH.md](docs/REST-ASSURED-IN-DEPTH.md) | Module 11: filters, async, idempotency, JWT, GraphQL, SOAP, OpenAPI |
| [TESTING-A-REAL-SERVICE.md](docs/TESTING-A-REAL-SERVICE.md) | Module 12: Spring Boot service, database, Kafka, Testcontainers, Pact |
| [QUALITY-AND-REPORTING.md](docs/QUALITY-AND-REPORTING.md) | Module 13: Allure, parallel runs, quality gates, OWASP, generated tests, AI |
| [INTERVIEW-PREP.md](docs/INTERVIEW-PREP.md) | Questions and answers for every module |
| [SETUP-AND-TROUBLESHOOTING.md](docs/SETUP-AND-TROUBLESHOOTING.md) | IDE set-up, CI, fixes for common errors |
| [MODERNIZATION-REPORT.md](docs/MODERNIZATION-REPORT.md) | What changed from the 2022 original and why |
| [LAPTOP-EXAMPLES.md](docs/LAPTOP-EXAMPLES.md) | More ways: OAuth, environment profiles, API versioning and data-driven tests written a second way |

## Interview preparation

[docs/INTERVIEW-PREP.md](docs/INTERVIEW-PREP.md) has beginner, intermediate and advanced questions with short answers for every module, plus enterprise scenarios, common mistakes and links to official documentation.

## Troubleshooting

| Symptom | Fix |
| --- | --- |
| `Rule 0: RequireJavaVersion failed` | Install JDK 25 and point `JAVA_HOME` at it. |
| `mvnw: Permission denied` | `chmod +x mvnw` or run `sh mvnw verify`. |
| Live tests fail | Public demo APIs can be down or rate-limited; the default build never depends on them. |
| Corporate proxy blocks Maven Central | Configure `~/.m2/settings.xml` with your proxy or internal mirror. |

More, including IntelliJ, Eclipse, VS Code and Docker setup, in [docs/SETUP-AND-TROUBLESHOOTING.md](docs/SETUP-AND-TROUBLESHOOTING.md).

## Best practices this project follows

- Tests are independent and deterministic by default; network-dependent tests are opt-in.
- Shared configuration lives in request/response specifications, not copied into each test.
- Logging only on failure (`log().ifValidationFails()`), so tokens are not printed on green runs.
- Contracts are checked with JSON Schema; business rules with explicit assertions.
- Dependencies are kept current by Dependabot, grouped by library family, and gated by CI.

## Future enhancements

See "Future improvements" in [docs/MODERNIZATION-REPORT.md](docs/MODERNIZATION-REPORT.md): publishing the Allure report to GitHub Pages, a Pact Broker with `can-i-deploy`, performance tests with Gatling, and mutation testing with PIT.

## Contributing, security and licence

See [CONTRIBUTING.md](CONTRIBUTING.md) and [SECURITY.md](SECURITY.md). Release history is in [CHANGELOG.md](CHANGELOG.md). The code is released under the [MIT License](LICENSE).
