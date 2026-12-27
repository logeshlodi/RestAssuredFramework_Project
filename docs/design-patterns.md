# Design patterns in an API test framework

Module 10 of the [learning roadmap](learning-roadmap.md). The framework layer lives in `src/test/java/io/github/logeshlodi/apiframework/framework`, and every pattern has a runnable test in `src/test/java/io/github/logeshlodi/apiframework/designpatterns`:

```bash
./mvnw test -Dtest='io/github/logeshlodi/apiframework/designpatterns/*'
./mvnw test -Dtest=CucumberRunner     # dependency injection in step definitions
```

Compare the original course flow (`crudflow/CrudFlowTest` → `crudflow/testcases/*FriendTestCase` (TC1-TC4) → `HttpMethodsClient`) with `ApiClientPatternTest`: same API, same checks, but no URLs, JSON paths or set-up code in the tests.

## How the pieces fit

```mermaid
flowchart TB
    T[Test class<br/>extends BaseApiTest] -->|Template Method| B[BaseApiTest.setUpFramework]
    B --> C[ConfigManager<br/>Singleton]
    B --> F[AuthStrategyFactory<br/>Factory]
    F --> S{{AuthStrategy<br/>Strategy}}
    S --> S1[NoAuth] & S2[BasicAuth] & S3[BearerTokenAuth] & S4[ApiKeyAuth] & S5[OAuth2ClientCredentialsAuth]
    B --> P[SpecFactory]
    P --> FL[CorrelationIdFilter<br/>Chain of Responsibility]
    T --> AC[FriendsApiClient / UsersApiClient<br/>Service Object]
    T --> AR[ApiRequest<br/>fluent Builder]
    T --> OM[FriendMother<br/>Object Mother]
    L[ApiTestListener<br/>Observer] -.notified by TestNG.-> T
```

## Pattern by pattern

| # | Pattern | Where | Problem it solves | When NOT to use it |
| --- | --- | --- | --- | --- |
| 1 | **Singleton** | `config/ConfigManager` | Config is read once and shared, thread-safely (holder idiom) | Anything mutable or anything tests must replace; `forEnvironment(...)` exists for tests |
| 2 | **Strategy** | `auth/AuthStrategy` + 5 implementations | Swap auth schemes without changing callers (Open/Closed) | One fixed scheme forever: a helper method is enough |
| 3 | **Factory** | `auth/AuthStrategyFactory`, `spec/SpecFactory` | Callers ask for "the auth for this environment" without knowing constructors | Only one product to create: call the constructor |
| 4 | **Service Object / API client** | `client/BaseApiClient`, `FriendsApiClient`, `UsersApiClient` | Endpoint details in one place; tests read as business steps | Tiny one-off scripts |
| 5 | **Builder + fluent interface** | `client/ApiRequest`, `payloads/FriendBuilder` | Many optional parts; readable construction | Objects with two or three required fields: use a constructor/record |
| 6 | **Template Method** | `base/BaseApiTest` | Fixed set-up order, customisable steps via hooks | Deep inheritance trees; prefer composition beyond one thin base class |
| 7 | **Object Mother** | `testdata/FriendMother` | Named, reusable test data for common cases | When every test needs different data: use the builder directly |
| 8 | **Chain of Responsibility** | `filters/CorrelationIdFilter` (a Rest Assured `Filter`) | Cross-cutting behaviour (ids, logging, auth refresh, reporting) around every request | Logic that belongs to one test only |
| 9 | **Observer** | `listeners/ApiTestListener` (TestNG `ITestListener`) | React to test events (logs, reports, alerts) without touching tests | Behaviour the test itself must control |
| 10 | **Dependency injection** | constructor injection in clients; `cucumber/ScenarioContext` via PicoContainer | Share per-scenario state without statics; swap specs per environment | Plain value objects; do not inject what can be a local variable |
| 11 | **Null Object** | `auth/NoAuth` | No `if (auth != null)` checks anywhere | When "nothing" must be an error |
| 12 | **Tolerant reader** | `@JsonIgnoreProperties(ignoreUnknown = true)` on `client/Friend`, `UserSummary`, `Page` | New response fields do not break old tests | Contract tests whose job is to catch any change (use JSON Schema there) |

Already in earlier modules: **Builder** for test data (`payloads/FriendBuilder`, module 3), **Specification** objects (`AdvancedApiTest`, module 5), **Data Provider** (module 6).

## Notes on each pattern

### 1. Singleton (`ConfigManager`)
- The `Holder` class is loaded only when `getInstance()` is first called; the JVM guarantees its initializer runs once, so the instance is lazy and thread-safe without `synchronized`.
- Lookup order: `-Dkey=value` → environment variable (`auth.oauth.client-secret` → `AUTH_OAUTH_CLIENT_SECRET`) → `config/<env>.properties`.
- Run against another environment: `./mvnw test -Denv=qa -DBASE_URL=...` or set `ENV=qa`. Non-local files hold no secrets on purpose; `ConfigManagerTest.overridesAndMissingSecrets` proves that.
- Interview trap: "Is Singleton an anti-pattern?" It is global state. Fine for immutable configuration; harmful for anything tests change.

### 2–3. Strategy + Factory (auth)
- `AuthStrategyTest.eachStrategyAuthenticates` runs one test body four times; only `auth.type` changes.
- `AuthStrategy` has a single method, so a one-off strategy can be a lambda (`lambdaStrategy`).
- `OAuth2ClientCredentialsAuth` caches the token and refreshes it 30 seconds before expiry. The `Clock` is injected so the test can move time forward instead of waiting an hour.

### 4. API client (Service Object)
- The API equivalent of the Page Object Model. Raw methods return `Response` for negative tests; typed methods return records for happy paths.
- `Page<T>` with `TypeRef` shows how to map generic JSON: `.as(Page.class)` loses `<UserSummary>` to type erasure, `new TypeRef<Page<UserSummary>>() {}` keeps it.

### 5. Builder / fluent interface (`ApiRequest`)
- Each method returns `this`; terminal methods (`get()`, `post()`) send the request.
- It always checks a status (`expectStatus`, default 200), so no call goes unchecked.

### 6. Template Method (`BaseApiTest`)
- `setUpFramework()` is `final`: config → base URL (starts the local fixture for `LOCAL`) → auth → spec → `afterSetUp()`.
- Subclasses override hooks only: `ApiClientPatternTest.afterSetUp()` creates its clients.

### 7. Object Mother (`FriendMother`)
- `student()`, `updatedProfessional()`, `withoutFirstName()` are named scenarios built with `FriendBuilder`.

### 8. Chain of Responsibility (`CorrelationIdFilter`)
- Each Rest Assured filter calls `ctx.next(...)` to pass the request on; the last link sends it.
- `FluentRequestTest` proves the header reached the server (`/debug/headers`) and that an explicit header is kept.

### 9. Observer (`ApiTestListener`)
- Prints `START / PASS / FAIL / SKIP` with timings for every class that extends `BaseApiTest`.

### 10. Dependency injection (Cucumber + PicoContainer)
- `FriendsSteps`, `UsersSteps` and `CommonSteps` each take a `ScenarioContext` in their constructor. PicoContainer creates one context per scenario and gives the same instance to all three, so `CommonSteps` can assert on the response `FriendsSteps` received, with no static fields.

## Enterprise perspective

| Concern | What the patterns buy you | Cost to watch |
| --- | --- | --- |
| Scalability | New endpoints = new client methods; new auth = new strategy class | More classes to navigate; keep packages clear |
| Maintainability | An endpoint change touches one client, not hundreds of tests | Over-abstraction: a "framework" nobody but its author understands |
| Performance | Token caching, shared specs, no per-test set-up | Shared caches must be thread-safe (`synchronized` token cache) |
| Security | Secrets only from environment/CI; strategy names never print secrets | Logging filters can still leak headers; keep `log().ifValidationFails()` |
| Parallel runs | No static mutable state; DI per scenario; random fixture ports | Singletons must stay immutable |

## Interview questions

**Beginner**
- *What is the Page Object Model's equivalent for APIs?* The API client / Service Object: one class per resource, one method per operation.
- *Why put auth in a Strategy?* Different environments use different schemes; callers depend on the interface, so switching is configuration.

**Intermediate**
- *How do you make a Singleton thread-safe and lazy?* Initialization-on-demand holder (used here), an `enum` singleton, or double-checked locking with `volatile`.
- *Builder vs Object Mother?* Builder: flexible construction of any variation. Mother: named ready-made cases, usually built with a builder.
- *How do Cucumber steps share state?* Constructor injection of a context object (PicoContainer, Spring or Guice), never static fields.

**Advanced**
- *Where do Rest Assured filters fit in design-pattern terms?* Chain of Responsibility (each filter decides and passes on), close to the Decorator/interceptor idea.
- *How do you test time-dependent code like token expiry?* Inject a `Clock` and move it in the test.
- *When does a framework become over-engineered?* When adding a simple test needs changes in several layers, or new team members cannot write a test in their first day. Patterns should remove repetition you already have, not repetition you imagine.

**Common mistakes:** static `RestAssured.baseURI` set in a base class (breaks parallel runs); a base test class with dozens of helpers (a "god class"); mutable singletons; mocks of your own clients instead of the HTTP layer.

**Docs:** [Refactoring.Guru design patterns](https://refactoring.guru/design-patterns), [TestNG listeners](https://testng.org/#_testng_listeners), [Cucumber dependency injection](https://cucumber.io/docs/cucumber/state/#dependency-injection), [Rest Assured filters](https://github.com/rest-assured/rest-assured/wiki/Usage#filters).
