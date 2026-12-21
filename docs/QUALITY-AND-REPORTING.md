# Quality, reporting and parallel runs (Module 13)

Modules 1 to 12 teach you to write good tests. This module is about running them like a team does: reports people can read, suites that are safe on many threads, rules that stop bad code before review, a scan for vulnerable libraries, and tests generated from the API contract.

| Part | Tool | Run it | Folder or file |
| --- | --- | --- | --- |
| 13a Reporting | Allure 3 (Java) with the Allure 2.46 report | `./mvnw verify allure:report` | `Reporting/`, `Framework/reporting/` |
| 13b Parallel runs | TestNG threads, `ThreadLocal` | `./mvnw verify -Pparallel` | `Parallel/`, `Framework/context/TestContext` |
| 13c Static checks | Checkstyle, SpotBugs, ArchUnit | `./mvnw verify` (always on) | `config/checkstyle`, `config/spotbugs`, `Quality/` |
| 13d Dependency scan | OWASP Dependency-Check | `./mvnw verify -Psecurity -DskipTests` | `config/dependency-check`, `dependency-scan.yml` |
| 13e Generated tests | Cases derived from OpenAPI | `./mvnw test -Dtest=GeneratedNegativeTest` | `Generated/`, `openapi/payments-api.yaml` |

## 13a. Allure reports

`./mvnw verify` writes one result file per test to `target/allure-results`. Then:

- `./mvnw allure:report` builds a static site in `target/site/allure-maven-plugin/` (open `index.html`).
- `./mvnw allure:serve` builds it and opens it in your browser.
- CI builds the report on Linux with the Allure 3 command-line tool (`npx allure generate target/allure-results`) and uploads it as the `allure-report` artifact. That avoids a second Maven run, which Maven Central can rate-limit on busy CI runners. You can use the same command locally if you have Node.js.

What is wired up, and why:

- **One listener for all engines.** Surefire runs TestNG, Cucumber and JUnit 5 on the JUnit Platform, so `allure-jupiter` (which brings the JUnit Platform listener) reports TestNG and Jupiter tests. Cucumber scenarios come from the Cucumber plugin, with every Gherkin step. `allure-testng` is left out on purpose: `testng-engine` also runs TestNG during test discovery, and that listener would record each test three times.
- **Every HTTP call is attached.** `AllureRestAssuredSetup` is a `LauncherSessionListener` (registered in `META-INF/services`) that adds the `AllureRestAssured` filter once, before any test starts. Each Rest Assured call appears as an "HTTP exchange" with method, URL, headers and bodies. No test had to change.
- **Labels and steps.** `AllureReportingTest` shows `@Epic`, `@Feature`, `@Story`, `@Severity`, `@Owner`, `@Description`, `Allure.step(...)` and `Allure.attachment(...)`. The lambda form of `step` needs no AspectJ agent.

Be careful with attachments: the report shows full request and response bodies. Keep real tokens, card numbers and personal data out of test traffic, or mask them in a filter before they reach the report (Module 11 shows header masking).

## 13b. Safe parallel runs

Parallel runs cut suite time, but any shared state turns into random failures. The rules:

1. No `static` mutable fields. Two tests writing the same field at once overwrite each other.
2. Per-test state goes in a `ThreadLocal`, like `TestContext`. Each thread sees its own copy.
3. Always clear it: `@AfterMethod(alwaysRun = true) TestContext.clear()`. Thread pools reuse threads, so a value left behind leaks into the next test.
4. Shared results go in thread-safe collections (`ConcurrentHashMap.newKeySet()`).
5. Each test creates its own data and each local server listens on a random port.

`ParallelSafetyTest` proves it: 12 invocations on 4 threads each send their own correlation id and check that the server returned that id, not a neighbour's. Data rows also run in parallel (`@DataProvider(parallel = true)`).

`./mvnw verify -Pparallel` runs the whole suite with TestNG classes on four threads (testng-engine's `testng.parallel=classes` and `testng.threadCount=4`). It passes with the same count as the normal run. The ArchUnit rule `frameworkHasNoMutableStaticFields` keeps it that way.

## 13c. Checkstyle, SpotBugs and ArchUnit

All three run in every `./mvnw verify` and fail the build.

| Tool | Looks at | Catches | Example here |
| --- | --- | --- | --- |
| Checkstyle | Source text | Unused and star imports, `1l`, string `==`, empty catch blocks, missing `default` | `config/checkstyle/checkstyle.xml` |
| SpotBugs | Compiled bytecode | Null risks, mutable data leaking out of objects, inconsistent locking | Fixed: records now copy their lists; `LearningApiFixture.baseUrl()` is synchronized; a null unboxing in the Postgres test |
| ArchUnit | Class dependencies | Wrong-way dependencies, naming rules, banned calls | `Quality/ArchitectureRulesTest` |

The Checkstyle set is small on purpose. Big published sets report thousands of style issues on existing code and teams end up switching them off. Start with rules that point at real bugs, keep the build green, and add one rule at a time.

SpotBugs exclusions live in `config/spotbugs/exclude.xml`, and each one says why: Spring-injected beans, and the original 2022 course flow that stores an id in a static field on purpose.

ArchUnit found a real problem. The payments service took the web layer's `CreatePaymentRequest`, so the "service" layer depended on the "api" layer. The service now takes its own `PaymentCommand` and the controller maps to it. Other rules: controllers never use a repository directly, production code never depends on test code, framework code never calls `Thread.sleep`, API clients are named `*ApiClient`.

## 13d. OWASP dependency scan

OWASP Dependency-Check compares every library in the build with the US National Vulnerability Database (NVD) and fails the build on any finding with a CVSS score of 9 or more.

- It runs in `.github/workflows/dependency-scan.yml`, weekly and on demand, not on every pull request. New CVEs appear without any code change, so a schedule finds them. The NVD database is cached between runs.
- The first download of the NVD is slow without an API key: the NVD answers 429 (too many requests) if a client asks faster than about 5 requests per 30 seconds, so the workflow waits 12 seconds between pages and the first run takes about an hour. A free key comes from the NVD site; save it as a repository secret named `NVD_API_KEY` and the workflow uses it with a 2-second wait. The key is read from the environment and never written in the POM.
- False positives go in `config/dependency-check/suppressions.xml`, each with a reason and an `until` date. Never suppress a real vulnerability to get green: upgrade, or record the risk and when you will revisit it.
- GitHub's dependency review (already in CI) checks the libraries a pull request adds. Dependency-Check checks everything you already have.

## 13e. Tests generated from the OpenAPI spec

`NegativeCaseGenerator` reads `CreatePayment` from `openapi/payments-api.yaml`, starts from the schema's valid `example` and breaks one rule per case: drop each required field, send it as `null`, send the wrong JSON type, go one below `minimum`, one shorter than `minLength`, break each `pattern`, add an unknown field when `additionalProperties: false`. That gives 17 cases. `GeneratedNegativeTest` sends each one and expects 400.

The first run failed 8 of the 17, and each failure was a real gap in the payments service:

| Generated case | Before | Cause | Fix |
| --- | --- | --- | --- |
| `currency` or `cardNumber` missing or null | 500 | `@Pattern` lets `null` through, then the service hit a null | `@NotNull` on both |
| `amountMinor` is null or text | 400 with an empty body | No handler for unreadable JSON | `ApiExceptionHandler` returns a problem document |
| `merchantId` is a number | 201 | Jackson turned 123 into "123" | Strict JSON reading (`StrictJsonConfig`) |
| Unknown field added | 201 | Jackson ignored it | `FAIL_ON_UNKNOWN_PROPERTIES` |

This is why spec-driven generation is worth having: nobody wrote a test for "cardNumber is null", and it returned 500.

### Where AI fits

The generator is the deterministic half: rules a machine applies the same way every time. The other half is business cases a schema cannot express, and that is where an LLM helps you draft ideas faster. A prompt that works well:

```text
You are a senior API test designer for a card payments service.
Here is the OpenAPI schema for POST /api/payments: <paste the YAML>.
Here are the business rules: idempotency key required; Luhn check on cardNumber;
only INR, USD, EUR, GBP; amounts above 10,000,000 minor units decline with code 51.
List negative and edge-case tests that the schema alone cannot catch.
For each: name, request body, expected status, expected response code, and why it matters.
Do not repeat simple type, required-field or pattern cases.
```

Then review every suggestion like a pull request from a new teammate. Check each expected result against the real rules, delete the duplicates, and turn the good ones into data rows. Never let a model decide what "correct" is: the spec and the business rules do. Keep the generated cases in code, so they run on every build and do not depend on a model being available.

## Exercises

1. Add `maximum: 100000000` to `amountMinor` in the spec and watch a new generated test appear. Make it pass.
2. Make the Allure report show the payment id as a parameter in `PaymentsApiIT`.
3. Add a static `Map` to a framework class, run `ArchitectureRulesTest`, read the failure, then move the map into `TestContext`.
4. Turn on Checkstyle's `NeedBraces` rule and fix what it reports, or explain why you would not.
5. Use the AI prompt above, pick the three best suggestions, and add them as `@DataProvider` rows.

**Done when** you can explain what each tool catches that the others cannot, and why generated tests still need a human to decide the expected result.

## Docs

[Allure Java](https://allurereport.org/docs/), [TestNG parallel runs](https://testng.org/#_parallelism_and_time_outs), [Checkstyle checks](https://checkstyle.org/checks.html), [SpotBugs bug descriptions](https://spotbugs.readthedocs.io/en/latest/bugDescriptions.html), [ArchUnit user guide](https://www.archunit.org/userguide/html/000_Index.html), [OWASP Dependency-Check](https://dependency-check.github.io/DependencyCheck/), [OpenAPI 3.0 schema objects](https://spec.openapis.org/oas/v3.0.3#schema-object).
