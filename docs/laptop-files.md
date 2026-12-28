# More ways: your earlier laptop examples

These examples came from the `laptop-files` branch (commit `70dd67c`, work that was
still uncommitted on the laptop). The repository already had a modernized example for
each topic, so the laptop versions are kept **next to** them as a second approach.
Read both: an interviewer often asks "how else could you do this?".

All of them run offline against the in-process `support.LearningApiFixture`, so
`./mvnw verify` and CI stay independent of the network.

## Topic map: both ways

| Topic | Modernized example | Second approach (laptop) | What is different |
| --- | --- | --- | --- |
| OAuth 2.0 client credentials | `auth.OAuth2ClientCredentialsTest` | `advanced.OAuthAndProfilesTest#obtainsAndUsesClientCredentialsToken` | Modernized: token fetched once in `@BeforeClass`, secret from `LEARNING_CLIENT_SECRET`, negative cases. Laptop: fetch and use in one test method, so the whole flow reads top to bottom. |
| Environment profiles | `framework.config.ConfigManager` + `config/*.properties`, tested by `designpatterns.ConfigManagerTest` | `support.EnvironmentConfig` + `environments/*.properties`, tested by `OAuthAndProfilesTest#loadsEnvironmentProfiles` | Modernized: Singleton, typed `Environment`, system property > environment variable > file. Laptop: one static helper, `-Denv=qa` picks the file and `-Dapi.base.url` overrides the URL. |
| API versioning | (only here) | `OAuthAndProfilesTest#validatesApiVersionContract` | Asserts a versioned route (`/versioned/v1/users/42`) and the `X-API-Version` response header. |
| CSV / JSON / Excel data providers | `datadriven.DataDrivenTest` + `TestDataReaders`, data in `testdata/` | `advanced.ExternalDataApiTest`, data in `data/` | Modernized: one shared reader class, Jackson for JSON, a committed `users.xlsx`. Laptop: each reader sits next to its `@DataProvider`, JSON read with `org.json`, and the Excel workbook is created in memory, so no binary file is committed. |

## Run them

```bash
./mvnw verify -Dtest='OAuthAndProfilesTest,ExternalDataApiTest' -Dsurefire.failIfNoSpecifiedTests=false
```

Or right-click `suites/all-modules.xml` in the IDE: both classes are listed under module 5.

## Environment profiles in practice

`src/test/resources/environments/local.properties` is the safe default. Select another
profile with `-Denv=qa` and point it at a real non-production service with
`-Dapi.base.url=https://...`:

```bash
./mvnw verify -Denv=qa -Dapi.base.url=https://api.qa.example.test
```

Profiles may hold URLs, timeouts and non-secret feature flags. Passwords, access tokens,
client secrets and certificates belong in CI secrets or ignored local files, never in a
committed `.properties` file. The OAuth client id and secret used here are fake and only
the local fixture accepts them.

## Changes made while bringing them in

- `LegacyApiFixture` was renamed `LearningApiFixture` on master, and it already had the
  `/oauth/token` and `/secure/oauth` routes; only the `/versioned/v1/users/42` route was added.
- The OAuth test uses the fixture's `OAUTH_*` constants instead of repeating the fake values.
- `data/users.csv` now expects the fixture's names for users 1 and 99 (Ada Lovelace, Grace Hopper).
- `EnvironmentConfig.baseUrl` gained an overload that takes the overrides as `Properties`, so
  the test no longer changes JVM-wide system properties while other classes run in parallel.

## Restored from the old version (December 28, 2026)

A check of the old version and of this branch found two ways to start the tests that the
modernization had folded away. Both are back and run in CI:

| Old file or setting | Now |
| --- | --- |
| `TestNG.xml` on master (CRUD flow only) | `suites/crud-flow.xml`, run with `./mvnw verify -Ptestng-xml` |
| `TestNG.xml` on `laptop-files` (CRUD flow + three advanced classes) | `suites/crud-and-advanced.xml`, run with `./mvnw verify -Ptestng-xml -Dtestng.suite=suites/crud-and-advanced.xml` |
| pom `run-cucumber-features` (exec plugin, `io.cucumber.core.cli.Main`) | `./mvnw verify -Pcucumber-cli` |
