# Part 6. Test strategy

Tools are the easy part. Seniors are hired for deciding **what** to test, **where**, and **how much**.

## The test pyramid for APIs

| Layer | Speed | What it proves | In the repo |
| --- | --- | --- | --- |
| Unit and contract checks | Milliseconds | Rules, schemas, architecture | JSON Schema, OpenAPI, ArchUnit, generated cases |
| Component tests | Fast, no network | One service or client with fakes | MockMvc, WireMock, local learning API |
| Integration tests | Seconds | Real server, database, events, consumers | Random-port server, Kafka, Postgres in Docker, Pact |
| End-to-end / live | Slow, can be flaky | The deployed system works | `-Plive` against public APIs |

Many fast tests at the bottom, few slow ones at the top. If most of your suite is end-to-end, it will be slow and flaky; push checks down to the lowest layer that can catch the bug.

## Test design techniques

| Technique | Idea | Payments example |
| --- | --- | --- |
| Equivalence partitioning | One value per class of inputs | Currencies: supported (INR), unsupported (JPY), malformed (inr) |
| Boundary value analysis | Test at and around edges | `amountMinor` 0, 1, 10,000,000, 10,000,001 (decline threshold) |
| Decision tables | Combinations of conditions | Valid card x supported currency x amount over limit |
| State transitions | Allowed moves between states | AUTHORISED can be refunded; DECLINED cannot |
| Error guessing | Experience-driven | Null instead of missing, unicode names, duplicate key with a different body |
| Pairwise | Cover pairs, not every combination | Many optional fields |
| Contract-based generation | One case per schema rule | `NegativeCaseGenerator` (17 cases) |

## What to cover for one endpoint (checklist)

1. Happy path, with every field checked, plus side effects (row, event).
2. Each required field missing, and each one `null`.
3. Wrong types for each field; empty strings; whitespace.
4. Boundaries of every numeric and length rule.
5. Business rules (Luhn, currency, limits) return 422 with a useful code.
6. Authentication (none, expired, wrong) and authorisation (wrong role, another tenant's data).
7. Idempotency and duplicates; concurrent identical requests.
8. Large payloads, special characters, injection strings.
9. Content negotiation (`Accept`, `Content-Type` wrong gives 406/415).
10. Response headers, caching, security headers; no sensitive data returned.
11. Downstream failure behaviour (timeouts, 5xx from dependencies).
12. Backwards compatibility for existing consumers (contract tests).

## Data strategy

- **Independent data per test** (unique ids) so tests run in parallel and in any order.
- **Create what you need** in set-up, through the API or database; **clean up** in `@AfterMethod(alwaysRun = true)`, or use resources that expire.
- **Synthetic, not production, data.** No real card numbers, names or emails; use Luhn-valid test cards.
- **Reference data** (currency codes, merchant config) is loaded once and treated as read-only.

## Environment strategy

| Environment | Used for | Notes |
| --- | --- | --- |
| Local (in-process fixtures, WireMock, Testcontainers) | Every build, every developer | Fast and deterministic |
| Shared dev / QA | Integration with real neighbours | Data collisions; use unique data and correlation ids |
| Stage / pre-prod | Release candidates, smoke | Close to production configuration |
| Production | Synthetic monitoring only | Read-only checks, never create real money movement |

Switch with `-Denv=qa`; secrets come from the CI secret store.

## Mocking strategy

Mock what you do not own and cannot control (third-party gateways, card networks, slow partners). Do not mock the service under test. Keep mocks honest with contract tests and a small scheduled live suite. Use mocks to create the cases that are hard to trigger for real: timeouts, 503s, malformed responses, slow responses.

## Contract strategy

- **Provider-owned spec** (OpenAPI): validates that responses match the documented shape.
- **Consumer-driven contracts** (Pact): each consumer records what it actually uses; the provider verifies all of them in its build. Catches breaking changes before deployment.
- **Schema tests** are broad but strict; Pact is narrow but precise. Use both.

## CI strategy

- Pull requests: fast, deterministic suite (no internet), on every OS you support, with quality gates.
- Main branch: same, plus artifacts (Allure, reports).
- Scheduled: live smoke, dependency vulnerability scan, long-running suites.
- Fail fast, report clearly, keep the pipeline under about 15 minutes.

## Flaky test strategy

1. **Measure:** track failure rate per test; a test that fails without a code change is flaky.
2. **Quarantine is a last resort** and needs an owner and a date. Never disable silently.
3. **Find the cause**, usually one of: shared data, test order, time and time zones, fixed sleeps, async without polling, environment instability, parallel state, hard-coded ports.
4. **Fix:** unique data, Awaitility polling, injected `Clock`, random ports, `ThreadLocal` state, mocks for unstable neighbours.
5. Retries are allowed only for known transient infrastructure errors, and are reported.

## Regression and risk-based selection

Not every change needs every test. Tag by area and risk (`@payments`, `@smoke`), run smoke on every commit, the full suite on merge, and choose extra suites by the files changed. Rank features by business impact times likelihood of failure; money movement and authentication come first.

## Metrics that matter

- Escaped defects (bugs found after release) and their root cause.
- Suite duration and flaky rate.
- Requirement or endpoint coverage (which endpoints and rules have tests), not line coverage alone.
- Mean time to detect and to diagnose a failure (correlation ids and good reports shorten this).
