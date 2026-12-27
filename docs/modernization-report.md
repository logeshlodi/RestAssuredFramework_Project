# Modernization and validation report

**Date:** 2026-12-21 · **Baseline:** `master` at `b6bf0d4` · **Branch:** `feature/learning-repo-modernization`

> **Names in this report are the names of December 21, 2026.** On December 27, 2026 the repository moved to the shared naming convention: `Org.Testing` and `com.logesh.payments` became `io.github.logeshlodi.apiframework`, `Trigger` became `crudflow.CrudFlowTest`, `TC1`-`TC4` became `crudflow.testcases.*FriendTestCase`, `TestNG.xml` became `suites/all-modules.xml`, `Env.properties` became `env.properties`, `Reference/` became `reference/` and the docs became lowercase kebab-case. The CHANGELOG lists every rename.

## Executive summary

The repository was already in reasonable shape on the baseline: Java 25, Rest Assured 7, green CI and an in-process API fixture from the December 11 and 15 updates. This round finishes the job: it removes the last workaround in the build (Surefire pinned to 3.5.6), fixes real bugs in the original CRUD flow, adds the learning topics that were missing, and documents everything as a study path with interview preparation.

| Area | Before | After | Main reason |
| --- | --- | --- | --- |
| Learning quality | 65 | 88 | 8 ordered modules, roadmap with exercises, original flow kept |
| Enterprise readiness | 62 | 85 | JUnit Platform, mocking, retries, secrets from env, Windows + Linux CI, wrapper |
| Interview readiness | 55 | 88 | Per-module beginner/intermediate/advanced Q&A, scenarios, trade-offs |
| Code quality | 58 | 85 | Java naming, assert order fixed, no global config, no NPE-prone parsing |
| Maintainability | 66 | 86 | Grouped Dependabot, no pinned plugin, no IDE files, one test runner |
| Documentation | 60 | 90 | README, roadmap, guide, interview prep, setup/troubleshooting, changelog |
| **Overall** | **61/100** | **87/100** | |

Scores are a reviewer's judgement against the goals in the modernization brief, not a tool metric.

## Validation results

| Check | Result |
| --- | --- |
| `mvn verify` (default) | **60 tests, 0 failures, 0 errors, 1 skipped** (the skip is the first, deliberately failing attempt in the retry example) |
| Original CRUD flow against a real json-server 0.17.4 with `Reference/data_Base.json` | 4/4 pass; `db.json` ends unchanged |
| `TestNG.xml` run directly with TestNG (IDE path) | 52 tests, 51 passes, 1 retry, 0 failures, classes in parallel |
| Single class, single method, Cucumber tag filter commands from the README | All work as documented |
| `-Plive` profile selects only the `live` group | Yes (3 tests; Cucumber suite reports 0, no error) |
| JSON validity of `Reference/*.json` | All three parse (one was fixed) |
| Live public APIs from this environment | **Not validated locally**: the sandbox proxy blocks those hosts. Validated by the "Live API smoke" workflow on the pull request. |
| JDK 25 | **Compiled and run locally on JDK 21** (`-Dmaven.compiler.release=21 -Denforcer.skip=true`) because JDK 25 could not be downloaded in the sandbox; no Java 22+ language features are used. GitHub Actions runs the real JDK 25 build on Linux and Windows. |
| Docker command | **Not run** (no Docker in the sandbox); it uses the official `maven:3.9-eclipse-temurin-25` image. |

External sites (checked 2026-12-21): `dummy.restapiexample.com` shows a hosting "Account Suspended" page and was removed. JSONPlaceholder returns data. Restful-Booker responds (418 when the `Accept: application/json` header is missing, which is its documented behaviour).

## File-by-file review

| File | Purpose | Problems found | Change and reason | Breaking? |
| --- | --- | --- | --- | --- |
| `pom.xml` | Build | Surefire pinned to 3.5.6 because 3.6 dropped `suiteXmlFiles`; Cucumber ran through exec-maven-plugin outside Surefire; Rest Assured one patch behind; POI logged "no Log4j provider" | Rest Assured 7.0.1, Surefire 3.7.0 on the JUnit Platform with `testng-engine` and `cucumber-junit-platform-engine`; JUnit and Cucumber BOMs; WireMock, slf4j-simple, log4j-to-slf4j; `live` profile; empty jar skipped. One runner, one report, no pinned plugin. | `mvn verify` output layout changes; reports stay in the same folders |
| `TestNG.xml` | Suite file | `guice-stage` and `parallel="tests"` with one test had no effect; listed 2 of the classes | Lists every module, excludes `live`, parallel by class; comment explains Maven no longer reads it | IDE only |
| `Env.properties` | Config | Dead `dummy.restapiexample.com`; stale `QA_URI1` | Only `API_BASE_URL`, with comments on overrides and secrets | `QA_URI2` gone (unused) |
| `.classpath`, `.project`, `.settings/*` | Eclipse metadata | `.classpath` pointed at `D:/Automation Dependency/.../json-simple-1.1.1.jar` | Removed and ignored; m2e regenerates them from `pom.xml` | Re-import in Eclipse once |
| `.gitignore`, `.gitattributes`, `.editorconfig` | Repo hygiene | No IDE/OS ignores; binary files not marked | Ignore IDE/OS files; CRLF for `.cmd`; binary for xlsx/pdf; shared editor settings | No |
| `mvnw`, `mvnw.cmd`, `.mvn/wrapper/` | New | Maven had to be installed by hand | Maven wrapper 3.3.4 → Maven 3.9.16 | No |
| `Trigger.java` | Module 1 runner | Global `RestAssured.config` set in `@BeforeSuite` leaked into other classes; method names `first/second`; `priority` only | Per-class fixture, `dependsOnMethods`, descriptive names; uses a real server when `api.base.url`/`API_BASE_URL` is set | Method names in reports change |
| `TC1`–`TC4.java` | Module 1 steps | `GetRequest` ignored the id (GET `/friends` instead of `/friends/{id}`), PascalCase names, `System.out` | GET by id, Java naming, SLF4J logging, comments kept as numbered steps | No |
| `HttpMethods.java` | Verb helpers | Repeated `given()` setup; Content-Type on GET/DELETE; string-concatenated URLs | One spec (Gson mapper per request, `log().ifValidationFails()`), path params, clear error for unknown URI key | Methods renamed to lowerCamelCase |
| `ResponseValidations.java` | Assertions | `assertEquals(expected, actual)`: TestNG expects actual first, giving misleading messages | Correct order, body in failure message, logging | Renamed methods |
| `JsonResParsing.java` | JSON helper | `get(path).toString()` throws NPE on a missing field | `getString(path)` | Renamed method |
| `PropertiesFileLoad.java` | Config loader | No environment-variable support | System property → env var → file precedence | Renamed method |
| `PojoBodyData.java` and data classes | Payload | PascalCase fields serialized by Gson as `FirstName` | lowerCamelCase fields; Javadoc on records/Lombok alternatives | JSON keys now `firstName` (what the API expects) |
| `LegacyApiFixture.java` → `LearningApiFixture.java` | Local API | Name implied legacy; no PATCH/HEAD/OPTIONS/OAuth/form/echo; POST ignored the body | Renamed, new routes, POST validates `firstName`, exchanges always closed | Class renamed |
| `FriendsSteps.java` | Cucumber steps | Passed the base URL through a JVM system property | Reads the fixture directly; new steps for `users.feature` | No |
| `RunCucumberTest.java`, `junit-platform.properties`, `simplelogger.properties` | New | | Cucumber on the JUnit Platform; report plugins; quiet logging | No |
| `features/users.feature` | New | No Background / Scenario Outline example | Background, Scenario Outline + Examples, `@negative` | No |
| New test classes (`Basics`, `Payloads`, `Assertions`, `Auth`, `DataDriven`, `Mocking`, `Live`) | New modules | Topics missing from the repo | See the learning roadmap | No |
| `src/test/resources/testdata`, `payloads` | New data | | JSON/CSV/XLSX rows, lotto JSON from `Reference/data.json`, external body | No |
| `Reference/data_BK.json` | Course data | Invalid JSON (missing and trailing commas) | Fixed | No |
| `.github/workflows/ci.yml` | CI | Linux only, no concurrency control | Ubuntu + Windows matrix, Maven wrapper, cancel superseded runs | No |
| `.github/workflows/live-api-smoke.yml` | New | | Weekly + manual + PRs touching `Live/` | No |
| `.github/dependabot.yml` | Updates | Surefire ignore rule; one PR per library | Ignore removed; grouped updates | No |
| `.github/` templates, `CODEOWNERS`, `CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md` | New | Missing | Standard community files | No |
| `LICENSE` | New | No licence, so others could not legally reuse the code | MIT licence, chosen by the owner | No |
| `Reference/API Testing.pdf` | Course book | 146-page third-party book in a public repository | Removed at the owner's request; it remains in older Git history | No |
| `README.md`, `docs/*` | Docs | README had no roadmap, troubleshooting or interview section | Rewritten README; new roadmap, interview prep, setup guide, this report; guide updated | No |

## Dependency report

| Dependency | Before | After | Note |
| --- | --- | --- | --- |
| Rest Assured (+ json-path-gpath, xml-path-gpath, json-schema-validator) | 7.0.0 | 7.0.1 | Latest |
| maven-surefire-plugin | 3.5.6 (pinned) | 3.7.0 | Latest; pin and Dependabot ignore removed |
| testng-engine | (none) | 1.1.0 | Official JUnit Platform engine for TestNG |
| cucumber-junit-platform-engine, junit-platform-suite | (none) | 8.1.0, 6.1.3 (BOM) | Replace exec-maven-plugin |
| wiremock-standalone | (none) | 3.13.3 | Latest stable (4.x is still beta) |
| slf4j-simple, log4j-to-slf4j | (none) | 2.0.20, 2.26.1 | Console logging; POI's Log4j API calls routed to SLF4J |
| maven-jar-plugin | default | 3.5.1 | `skipIfEmpty` for a test-only project |
| exec-maven-plugin | 3.8.0 | removed | Cucumber runs in Surefire |
| TestNG 7.12.0, Cucumber 8.1.0, Jackson 2.23.1, Gson 2.15.0, org.json 20261213, POI 6.0.1, compiler 3.16.0, enforcer 3.7.0 | | unchanged | Already latest stable |

Not adopted on purpose: Jackson 3 (Cucumber's formatters use Jackson 2), JUnit 6.2 and WireMock 4 (milestone/beta), Lombok (hand-written POJO and builder are the teaching point).

## Code quality report

- **Duplicate code:** the CRUD helpers rebuilt the same request setup per call; now one specification. Each new module starts its own fixture in ~6 lines; a shared base class was considered and rejected to keep each example readable on its own.
- **Complexity:** `LearningApiFixture.route` is a long if-chain (about 40 routes). Acceptable for a teaching fixture; WireMock is shown as the enterprise alternative.
- **Naming:** Java conventions applied to methods and fields. The package root `Org.Testing` (capital O) and the `TC1`–`TC4` class names were kept: renaming a package by case only is error-prone on Windows file systems, and the TC numbers match the original course material.
- **Test quality:** assertions now check bodies and headers, not just status codes; negative cases added for auth and routing; tests are independent except the deliberately ordered CRUD journey.
- **Coverage:** this is a test-only repository, so code coverage does not apply; topic coverage is listed in the learning guide.

## Compatibility report

| Item | Supported |
| --- | --- |
| Java | 25+ (enforced). Sources avoid Java 22+ language features. |
| Maven | 3.9+ (enforced); wrapper pins 3.9.16 |
| Gradle | Not used |
| Node.js | Optional, any LTS, for json-server 0.17.4 |
| Browsers | Not applicable (API tests) |
| OS | Linux and Windows verified in CI; macOS expected to work (same JDK and wrapper) |

## Risk report

| Level | Item | Mitigation |
| --- | --- | --- |
| Medium | Live tests depend on free public services | Kept out of PR CI; weekly scheduled run |
| Medium | Renamed helper methods (`GetRequest` → `getRequest` etc.) | Only used inside this repo; all call sites updated |
| Low | Surefire reports the retried attempt as skipped | Documented in README and troubleshooting |
| Low | The removed PDF is still in older commits | Only a history rewrite removes it completely; not done, as it would break every existing clone |
| Low | Five stale `dependabot/*` branches and `main`/`feature/modernize-api-framework` branches remain | Delete them in GitHub once this PR is merged |

## Future improvements

**High priority**
- Set the repository description and topics on GitHub (for example `rest-assured`, `api-testing`, `testng`, `cucumber`, `java`), so the repo is found as a portfolio piece.

**Medium priority**
- Allure reports (`allure-rest-assured` filter + `allure-junit-platform`) published to GitHub Pages.
- Consumer-driven contract testing with Pact, next to the WireMock module.
- A payments-domain module (ISO 8583 / ISO 20022 style JSON over REST, idempotency keys, 409 conflicts) to tie the repo to day-to-day work.

**Nice to have**
- GraphQL and SOAP examples.
- Kafka/async validation with Awaitility.
- Test data generation with Datafaker.
- Parallel Cucumber scenarios once more features exist.
