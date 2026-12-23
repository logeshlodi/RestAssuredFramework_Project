# Rest Assured API Test Framework

A modern, CI-ready Java API-testing project that preserves the original Rest Assured + TestNG request flow and adds current Cucumber BDD coverage.

For the complete topic-by-topic learning path and interview checklist, read [the Rest Assured learning guide](docs/REST-ASSURED-LEARNING-GUIDE.md).

## What is included

- **Rest Assured 7** for readable HTTP request and response testing.
- **TestNG 7.12** for the original ordered create, read, update and delete flow.
- **Cucumber 8** with native CLI execution and Gherkin feature files.
- **Advanced Rest Assured examples** for JSON, XML, auth, schemas, cookies, multipart uploads, specifications, filters and data-driven tests.
- **Interview-ready extension modules** for OAuth client credentials, environment profiles, API-version contracts and CSV/JSON/Excel test data.
- A deterministic, in-process HTTP fixture; no external API or `localhost:3000` application is required.
- GitHub Actions CI, uploaded test reports, Dependabot and dependency-review automation.
- Java 25 LTS build baseline with Maven prerequisite checks.

## Prerequisites

- Java 25 or newer
- Maven 3.9 or newer

Verify the toolchain:

```bash
java -version
mvn -version
```

## Run the suite

Run every TestNG and Cucumber scenario:

```bash
mvn clean verify
```

Reports are generated locally under:

- `target/surefire-reports/` — TestNG and Maven reports
- `target/cucumber-report.html` — browser-ready Cucumber report
- `target/cucumber-report.json` — machine-readable Cucumber report

The test fixture chooses an unused local port and is stopped automatically at the end of the suite. For a real test environment, supply its base URL:

```bash
mvn test -Dapi.base.url=https://api.example.test
```

## Project structure

```text
src/test/java/Org/Testing/
  TestCases/       Original TestNG CRUD flow
  TestSteps/       Rest Assured request helpers
  TestUtilities/   Configuration and response helpers
  TestTrigger/     Existing ordered TestNG entry point
  Support/         Deterministic local API fixture
  Cucumber/        Cucumber step definitions and lifecycle hooks
src/test/resources/features/
  friends.feature  Executable BDD CRUD scenarios
.github/workflows/
  ci.yml           Build, test and report publishing
```

## Cucumber topics demonstrated

The `friends.feature` suite covers:

- Feature and scenario organization
- Tags (`@api`, `@regression`)
- Step definitions with parameter expressions
- REST create, retrieve, update and delete operations
- HTTP status and JSON-field assertions
- HTML and JSON report generation

To add a scenario, add a `.feature` file under `src/test/resources/features` and implement its steps in `src/test/java/Org/Testing/Cucumber`. Keep the scenario deterministic: use the local fixture for framework examples, and use a dedicated non-production environment for real service tests.

## Rest Assured learning topics

The runnable `AdvancedApiTest`, `OAuthAndProfilesTest` and `ExternalDataApiTest` classes cover JSON and XML assertions, Basic/Bearer/API-key/OAuth authentication, headers, cookies, query/path parameters, reusable specifications, logging filters, negative responses, response time, multipart upload, nested POJO/record mapping, TestNG/CSV/JSON/Excel data providers, environment profiles, API versioning and JSON Schema validation. See the [learning guide](docs/REST-ASSURED-LEARNING-GUIDE.md) for explanation, code patterns and interview prompts.

## Continuous integration

GitHub Actions runs `mvn verify` for pushes, pull requests and manual dispatches. It uses Temurin Java 25 and uploads TestNG and Cucumber reports whether the build passes or fails.

Dependabot checks Maven and GitHub Actions dependencies weekly. Review each update in a pull request; the CI run is the required compatibility check.

## AI-assisted testing, safely

AI can be useful for drafting edge cases, translating an API contract into Gherkin and suggesting negative tests. Treat generated cases as a review input—not as an authority—and keep credentials, production data and private API payloads out of prompts.

Suggested review prompt:

```text
Given this public API contract and these existing Cucumber scenarios, propose missing
negative, boundary and authorization cases. Return only Gherkin scenarios and state
the assumption behind each scenario. Do not include credentials or real customer data.
```

An API-backed AI test utility is intentionally not enabled by default: it would require an explicit provider choice and secure credentials. This keeps the default test run reproducible and safe in local development and CI.

## Branching workflow

Use a short-lived branch for each change and merge only after CI passes:

```bash
git switch master
git pull --ff-only
git switch -c feature/describe-the-change
# make and test the change
git add .
git commit -m "Describe the change"
git push -u origin feature/describe-the-change
```

Open a pull request into `master`, let GitHub Actions finish, review the dependency report when applicable, then merge. Avoid committing `target/`, `test-output/`, local IDE metadata or environment files.
