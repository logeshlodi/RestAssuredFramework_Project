# Part 2. Test automation design questions

Some companies run a "system design" round for SDETs. You get 30 to 45 minutes and a whiteboard. They are not looking for one right answer. They watch how you clarify, structure and trade off.

**A five-step frame for every design question**

1. **Clarify** (3 minutes): who uses it, how many teams, services, tests, how often, what is the pain today.
2. **Goals and limits**: speed, reliability, cost, security, skills of the team.
3. **High-level design**: draw the boxes and arrows.
4. **Deep dive** on the hardest part: data, parallelism, environments, reporting.
5. **Trade-offs and next steps**: what you would do first, what you would measure.

## Design 1: A framework for three teams and 40 services

**Clarify:** Java everywhere? REST and events? Are teams in one repo? How do tests run today?

**Design**

```text
  +-------------------+     depends on    +----------------------+
  | team tests        | ----------------> | shared framework lib |
  | (in each service  |                   | config, auth, specs, |
  |  repository)      |                   | clients base, data,  |
  +-------------------+                   | reporting, filters   |
           |                              +----------------------+
           v                                         |
  +-------------------+                   published as a versioned
  | CI pipeline per   |                   Maven artifact
  | service           |
  +-------------------+
           |
           v
  +-------------------+
  | Allure results -> |
  | central dashboard |
  +-------------------+
```

**Deep dive:** the shared library holds what every team needs (the repo's `Framework` package: `ConfigManager`, `AuthStrategy`, `SpecFactory`, `BaseApiClient`, `CorrelationIdFilter`, `TestContext`). Each team writes its own API clients and tests in its own repository. The library has semantic versions, a changelog and its own tests, so a change cannot silently break 40 suites.

**Trade-offs:** a shared library needs an owner (a small platform team or a rotating role). Without one it rots. Teams that pin old versions miss fixes, so check versions on the dashboard.

## Design 2: A test data service

**Problem:** tests fight over shared accounts; data runs out; nobody knows which data is safe to use.

**Design**

- A small internal service (or library) with endpoints like `POST /test-data/users?type=premium` that creates fresh data through the real APIs and returns it.
- Every record is tagged with the test run id and an expiry time. A nightly job deletes expired data.
- For data that is expensive to create, a **pool**: pre-created records that a test checks out and returns (with a lock so two tests never get the same one).
- Synthetic data only. Masking rules if anything is copied from production.

**Trade-offs:** creating through APIs is slower but realistic; inserting into the database is fast but skips business rules. Use APIs by default, database only for bulk setup.

## Design 3: Contract testing at scale

**Problem:** services break each other in staging every week.

**Design**

- Consumers write Pact tests that record what they expect (the repo's `Service/contract/CheckoutPaymentsConsumerPactTest`).
- Pacts are published to a Pact Broker with the consumer's version and branch.
- Providers verify all pacts from consumers in their pipeline (`PaymentsProviderPactTest`).
- Before deploying, each service asks the broker "can I deploy this version to production?" (`can-i-deploy`). The answer blocks or allows the deploy.

**Rollout:** start with the two services that break each other most, show the win, then spread.

**Trade-offs:** contracts check the shape and agreed examples, not full business behaviour. Keep a thin end-to-end suite for journeys.

## Design 4: Handling flaky tests across the company

**Design**

- Every test result (name, status, duration, retry count, commit) goes into a store (a database or the CI's test analytics).
- A job flags a test as flaky when it both passes and fails on the same commit, or fails more than 2 percent of runs over a week.
- Flaky tests are moved to a quarantine group automatically, with a ticket for the owning team and a deadline. Quarantined tests still run but do not block merges.
- A weekly report: top 10 flaky tests, flaky rate trend, oldest quarantined tests.

**Trade-offs:** quarantine without an owner and a deadline becomes a graveyard. Set a rule: fix or delete within two sprints.

## Design 5: Environments for testing

**Design**

- Pull request level: Testcontainers spin up the database and message broker per build (the repo's `Service/PaymentsPostgresIT`, `PaymentEventsKafkaIT`); neighbours are WireMock stubs.
- Merge level: an ephemeral environment per branch (a Kubernetes namespace) for integration tests, destroyed after.
- Staging: one long-lived, production-like environment for end-to-end and performance tests.
- Production: smoke tests after deploy, synthetic monitors.

**Trade-offs:** ephemeral environments cost compute and need infrastructure skill; shared environments are cheap but cause collisions and "who broke staging?" days.

## Design 6: A test reporting dashboard

**Design**

- Each pipeline publishes Allure results (or JUnit XML) to central storage.
- A dashboard shows per service: pass rate, duration, flaky rate, last run, trend over 30 days, link to the full report.
- Alerts in the team chat when the main branch goes red or the smoke suite fails after deploy.
- Management view: one row per product with green, amber or red and escaped defects.

**Trade-offs:** dashboards nobody looks at are waste. Start with two numbers people already ask about.

## Questions they ask in this round

1. **How would you run 5,000 API tests in under 10 minutes?** Make tests independent, run in parallel across threads and machines (sharding by class), mock slow dependencies, and push checks down to component level.
2. **How do you make a framework easy for developers to adopt?** A five-minute quick start, one example test per pattern, sensible defaults, good error messages, and the same language as their code.
3. **How do you version a shared test library?** Semantic versioning, a changelog, deprecate before removing, and its own test suite in CI.
4. **How do you test event-driven systems?** Publish an event and await the side effect with a timeout (Awaitility), or consume the produced event from a test consumer (`PaymentEventsKafkaIT`). Check ordering, duplicates and schema.
5. **What would you put in a framework's README?** Purpose, quick start, how to add a test, how to run locally and in CI, configuration, troubleshooting, and who owns it.
