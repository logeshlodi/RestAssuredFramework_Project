# Changelog

All notable changes to this learning project. Dates are in YYYY-MM-DD.

## [2.1.0] - unreleased

### Added
- Phase A, framework design patterns (`Org.Testing.Framework`): Singleton `ConfigManager` with local/dev/qa/stage files, auth Strategy (Basic, Bearer, API key, cached OAuth 2.0, Null Object) with a Factory, `SpecFactory`, API clients with typed records and `Page<T>` via `TypeRef`, fluent `ApiRequest`, Template Method `BaseApiTest`, `FriendMother`, `CorrelationIdFilter`, `ApiTestListener`.
- `Org.Testing.DesignPatterns` tests and `docs/DESIGN-PATTERNS.md`.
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
- Offline `dummy.restapiexample.com` URL from `Env.properties`.
- `Reference/API Testing.pdf`, a third-party book that should not be redistributed from a public repository.

### Fixed
- POJO fields serialized as `FirstName` by Gson; invalid JSON in `Reference/data_BK.json`.

## [1.0.0] - 2026-12-15 (state before the 2.0 modernization)
- Java 25, Rest Assured 7, TestNG 7.12, Cucumber 8, in-process API fixture, advanced Rest Assured examples, learning guide, GitHub Actions CI.

## 2022-03 to 2024-04
- Original course project: TestNG CRUD flow (TC1-TC4) against json-server.
