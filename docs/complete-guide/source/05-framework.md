# Part 5. Framework design

A framework is the code that makes writing the next hundred tests fast, consistent and safe. Interviewers ask you to "explain your framework" in almost every SDET round; this part gives you a structure to answer with.

## Layers

```text
Tests (what to check)        designpatterns/*, Cucumber steps, feature files
   |
API clients (how to call)    framework/client: FriendsApiClient, UsersApiClient
   |
Core (shared plumbing)       SpecFactory, auth strategies, filters
   |
Config and data              ConfigManager + config/*.properties,
                             FriendMother, testdata/*.json|csv|xlsx
   |
Reporting and observability  ApiTestListener, Allure, correlation ids
```

Each layer only calls the one below. A test never builds a URL or a token; it asks a client. If an endpoint path changes, you edit one client, not fifty tests.

**How to explain it in an interview (two minutes):** "It is a Maven project in Java with Rest Assured and TestNG. Configuration is per environment, loaded once by a ConfigManager, with system properties and environment variables overriding files so CI can inject secrets. Authentication is a Strategy chosen by a Factory from config. Request defaults live in a SpecFactory. Each service has an API client class, and tests use those clients plus test-data builders. Filters add correlation ids and attach every call to Allure. TestNG listeners log results; Cucumber covers the business-readable flows. It runs in GitHub Actions on Linux and Windows, in parallel, with Checkstyle, SpotBugs and ArchUnit as quality gates."

## Design patterns, each with its reason

| Pattern | Problem it solves | Repo class | When not to use |
| --- | --- | --- | --- |
| **Singleton** | Read config once, share it everywhere | `framework/config/ConfigManager` (holder idiom: lazy, thread-safe, no locks) | Anything mutable or that tests must replace; hence `ConfigManager.forEnvironment(...)` for tests |
| **Factory** | Hide which class to create | `framework/auth/AuthStrategyFactory` (switch on `auth.type`) | Only one implementation exists |
| **Strategy** | Swap behaviour at runtime | `AuthStrategy`: Basic, Bearer, ApiKey, OAuth2, NoAuth | Behaviour never varies |
| **Null Object** | Avoid `if (auth != null)` everywhere | `framework/auth/NoAuth` | |
| **Builder** | Readable creation with defaults | `payloads/FriendBuilder`, `framework/client/ApiRequest` (fluent) | Two-field objects |
| **Object Mother** | Named, reusable test personas | `framework/testdata/FriendMother.student()`, `.withoutFirstName()` | When every test needs unique data; combine with a builder |
| **Template Method** | Fix the order of steps, let subclasses fill in | `framework/base/BaseApiTest.setUpFramework()` is `final`; hooks `createConfig()`, `authStrategy()`, `afterSetUp()` | Deep hierarchies |
| **Service Object / API client** | One class per service or resource | `FriendsApiClient`, `UsersApiClient` | |
| **Chain of Responsibility** | Cross-cutting request logic | Rest Assured filters: `CorrelationIdFilter`, `TokenRefreshFilter` | |
| **Observer** | React to test events | `ApiTestListener` (TestNG `ITestListener`) | |
| **Dependency Injection** | Share state without statics | Cucumber `ScenarioContext` via PicoContainer; `Clock` injected into OAuth strategy | |
| **Facade** | Simple front for a complex subsystem | `SpecFactory.requestSpec(baseUrl, auth)` | |
| **Tolerant reader** | Do not break on new fields | `@JsonIgnoreProperties(ignoreUnknown = true)` on client records | When you must detect unexpected fields (use schema tests) |

**Repo:** each pattern has a runnable test in `designpatterns/` and a write-up in `docs/design-patterns.md`.

## Configuration and environments

```text
config/local.properties   base.url=, auth.type=none, fake demo credentials
config/qa.properties      real URLs; no secrets in files
-Denv=qa                                     pick the environment
-Dbase.url=... or BASE_URL=...               override any key
```

Lookup order (highest wins): JVM system property, then environment variable (dots become underscores, upper case), then the environment file. CI sets secrets as environment variables from its secret store; files in Git hold only non-secret defaults.

## Secrets

- Never commit passwords, tokens or keys. Read them from the environment (`LEARNING_CLIENT_SECRET`, `RESTFUL_BOOKER_PASSWORD`, `NVD_API_KEY`).
- Mask them in logs (`blacklistHeader`) and keep them out of reports.
- Use short-lived tokens; fetch them at runtime (OAuth client credentials).
- Rotate anything that leaked, even into a private repo's history.

## Test data

| Approach | Pros | Cons | Repo |
| --- | --- | --- | --- |
| Builders and Object Mothers in code | Versioned, readable, unique per test | Code to maintain | `FriendBuilder`, `FriendMother` |
| Files (JSON, CSV, Excel) | Easy for non-coders to extend | Can drift, hard to make unique | `testdata/` |
| Created through the API in set-up | Realistic, self-contained | Slower; needs clean-up | `CrudFlowTest` CRUD flow |
| Seeded database / Testcontainers | Full control | Needs DB access | `PaymentsPostgresIT` |
| Generated from the contract | Covers every rule automatically | Needs a good spec | `generated/NegativeCaseGenerator` |

Rules: every test owns its data; make it unique (UUIDs, timestamps); clean up what you create, or use data that expires; never depend on another test's leftovers.

## Logging and traceability

- SLF4J with Logback; quiet levels in `logback-test.xml`.
- `CorrelationIdFilter` adds `X-Correlation-Id` to every call, so a failure can be traced in server logs.
- `ApiTestListener` prints START, PASS (with duration), FAIL (with the message) and SKIP.
- Log on failure only; mask secrets.

## Reporting

Surefire XML (for machines and CI), Cucumber HTML/JSON, and Allure (for people: steps, attachments, history, severity). Part 8 covers Allure in detail.

## Folder conventions that scale

- `src/main/java`: production code (here, the payments service). `src/test/java`: all tests and framework code.
- One package per concern (`client`, `auth`, `config`, `spec`, `filters`, `testdata`, `listeners`).
- Test class names end in `Test` (or `IT` for slower integration tests); Surefire picks both up.
- Resources mirror their use: `config/`, `features/`, `schemas/`, `openapi/`, `testdata/`, `pacts/`.

## Framework anti-patterns to avoid

1. A giant `Utils` class with everything in it.
2. `static` mutable state (breaks parallel runs).
3. `Thread.sleep` for waiting.
4. Tests that must run in a fixed order.
5. Hard-coded URLs, ports and credentials.
6. Assertions hidden deep in helpers, so the test does not show what it checks.
7. Catching exceptions and ignoring them (Checkstyle's `EmptyCatchBlock` flags this).
8. Copy-pasted set-up in every class instead of specs and clients.
9. Logging every request and response at full detail (noise and secret leaks).
10. Retrying everything to get green.
