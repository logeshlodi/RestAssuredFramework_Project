# Part 9. Real-time scenarios and how to answer them

Interviewers love "what would you do if..." questions. Answer in three beats: **what you check first, what you change, how you prevent it next time.** Each scenario below points at code in the repo where one exists.

### 1. The API returns 200, but the body says there was an error

`{"status":"FAILED","error":"insufficient funds"}` with HTTP 200. Assert the business field, not only the status: `.body("status", equalTo("SUCCESS"))`, and add a schema for the error shape. Raise it with the team: errors should be 4xx. GraphQL does this by design (errors with 200), see `Protocols/GraphQlTest`.

### 2. The token expires halfway through a long suite

Cache the token with its expiry and refresh it shortly before (`OAuth2ClientCredentialsAuth` refreshes 30 seconds early). As a safety net, a filter that catches 401, fetches a new token and replays once (`Filters/TokenRefreshFilter`). Never refresh on every request; it hammers the identity server.

### 3. The id you need comes from a previous response (request chaining)

Extract it: `String id = ...then().statusCode(201).extract().path("id");` and pass it on. Keep the chain inside one test or one scenario context (`Cucumber/ScenarioContext`). Avoid static fields shared between test classes (the 2022 `TC2.createdFriendId` style) because they break in parallel.

### 4. Tests pass locally and fail in CI

Check, in order: hard-coded URLs or ports; missing secrets in CI; time zone and locale (`Locale.ROOT` in the repo's string handling); test order; line endings and path separators (the repo runs CI on Linux and Windows for this reason); proxy and TLS certificates; data that exists on your machine only. Reproduce with the CI command and environment.

### 5. The suite takes 40 minutes

Remove test-order dependencies, make data independent, then run classes in parallel (`-Pparallel`). Replace slow shared dependencies with WireMock where contracts allow. Move checks down the pyramid (MockMvc instead of full stack). Split suites: smoke on every commit, full regression on merge, live on a schedule.

### 6. A test fails one time in ten

Treat it as a bug. Look for shared data, fixed sleeps, async work checked too early, time-of-day logic and parallel state. Fix with unique data, Awaitility, an injected `Clock`, `ThreadLocal`. Retry only known infrastructure blips (`Support/RetryAnalyzer`), and report every retry.

### 7. The endpoint is asynchronous (202 Accepted)

Follow the `Location` header and poll with Awaitility: `await().atMost(5s).pollInterval(100ms).until(() -> status(), "DONE"::equals)` (`Resilience/ResiliencePatternsTest.pollsAsyncJobUntilDone`). Always set an upper bound and fail with a clear message.

### 8. The list is paginated

Follow `next` (or increase `page`) until it is null, collecting items, with a page limit so a buggy server cannot loop forever (`collectsAllPages`). Check total counts, no duplicates between pages, and stable ordering.

### 9. A payment retry must not charge twice

Send the same `Idempotency-Key` twice: expect the same payment id, `Idempotent-Replayed: true`, and exactly one database row (`Service/PaymentsApiIT`, `Resilience/ResiliencePatternsTest`). Also test the same key with a different body: the API should reject it (409 or 422).

### 10. The API rate-limits you (429)

Read `Retry-After`, wait (capped), retry a limited number of times (`Resilience/RetryAfterHandler`). In CI, reduce concurrency for that suite or use a dedicated test account. Test that the API itself returns 429 with `Retry-After` when limits are exceeded.

### 11. A downstream service is down every morning

Mock it with WireMock for functional tests; keep a small scheduled live suite for the real integration; use contract tests so the mock stays honest. Report environment instability separately from product defects.

### 12. You must validate a response against the database

Call the API, then query: `jdbc.queryForMap(...)` (`Service/PaymentsApiIT`). Check stored values, masked data, timestamps, and that nothing extra was written. Use a read-only database user for test environments.

### 13. You must check that an event was published (Kafka, queue)

Subscribe before triggering, trigger through the API, then read with a timeout and assert key, headers and payload (`Service/PaymentEventsKafkaIT`). For shared topics, filter by a correlation id you sent.

### 14. The response field order or array order changes

JSON object order is not guaranteed; never compare whole JSON strings. For arrays without a defined order use `containsInAnyOrder` or sort before comparing. Use JSONassert in lenient mode when you must compare whole documents.

### 15. Dates and time zones break tests

Compare instants, not formatted strings. Inject a `Clock` into code that depends on "now" (`OAuth2ClientCredentialsAuth`, `PaymentService`). Freeze the clock in tests; run CI in UTC; test daylight-saving boundaries and month ends explicitly.

### 16. Dynamic values in the response (ids, timestamps)

Assert the shape: `matchesPattern("pay_[0-9a-f]{16}")`, `notNullValue()`, or Pact `stringMatcher`. Assert relationships (`createdAt` is after the request start) rather than exact values.

### 17. The schema changed and many tests broke

Separate shape checks (schema/contract tests) from behaviour checks. Use tolerant readers in clients (`@JsonIgnoreProperties(ignoreUnknown = true)`) so new fields do not break you, and strict schema tests so removed or renamed fields do. Agree versioning rules with the API owners; consumer-driven contracts show exactly who breaks.

### 18. The same suite must run against dev, QA and stage

Config per environment (`config/*.properties`), selected with `-Denv=qa`, with overrides from system properties and environment variables (`Framework/config/ConfigManager`). Data and accounts per environment; never hard-code ids that only exist in one place.

### 19. Secrets must not appear in the repo or the logs

Secrets from environment variables or a vault; CI secret store; `blacklistHeader("Authorization")`; log only on failure; scan the repo for secrets; rotate on any leak.

### 20. Corporate proxy and certificates block calls

Configure Maven's proxy in `~/.m2/settings.xml`; import the corporate CA into the JDK truststore or point `-Djavax.net.ssl.trustStore` at one. `relaxedHTTPSValidation()` only on throwaway test environments.

### 21. Sensitive data (PAN, personal data) in responses

Assert it is absent or masked: `.body("$", not(hasKey("cardNumber")))`, `.body("maskedPan", matchesPattern("\\d{6}\\*{6}\\d{4}"))`. Check logs and reports too. Use synthetic test data only.

### 22. A file upload or download must be verified

Upload with `multiPart`; for downloads check `Content-Type`, the file name in `Content-Disposition`, size, and a SHA-256 checksum against the original (`Files/FileTransferTest`). For CSV or Excel, parse and check rows.

### 23. SOAP service in a REST world

POST the XML envelope with `Content-Type: text/xml` and `SOAPAction`; read with GPath or namespace-aware XPath; validate with XSD; handle SOAP faults that come with HTTP 500 (`Protocols/SoapAndXmlTest`).

### 24. Multiple services in one business flow (end-to-end)

Create data through the first API, follow the id through each service, check each hop's response and side effect, use one correlation id for the whole flow, and clean up in reverse order. Keep only a few such flows; cover the rest at lower layers.

### 25. Performance concern with an API

Functional suites can guard simple thresholds (`.time(lessThan(1000L))`), but real performance testing needs a load tool (Gatling, JMeter, k6) in a production-like environment, with percentiles, not averages.

### 26. Testing authorisation (not just authentication)

For each role, call each endpoint and expect 200 or 403 as the rules say; try to read another tenant's data by id (should be 403 or 404); try changing ids in the URL or body (broken object-level authorisation is the top OWASP API risk).

### 27. A third-party sandbox behaves differently from production

Record the differences, mock the production behaviour you rely on, verify with a small set of production-like checks, and add contract tests for the fields you use.

### 28. Testing webhooks or callbacks

Start a local receiver (WireMock as the callback target), register its URL, trigger the event, then verify WireMock received the call with `verify(...)`, polling with Awaitility. Check signatures (HMAC header) and retries on failure.

### 29. ISO 8583 / ISO 20022 style payments testing

Map message fields to API fields: response code (field 39), amount and currency (fields 4 and 49), STAN and RRN for duplicate detection, masked PAN. Test approvals and every decline code you support, reversals and refunds, duplicates, timeouts and late responses, and currency minor units (JPY has zero decimals, KWD three).

### 30. You join a project with no API automation

Start with the most critical, stable endpoints; build a thin framework (config, client, spec, data builders, reporting); add CI on day one; agree a contract source (OpenAPI); add negative and contract tests next; then expand coverage by risk. Show value in the first two weeks with a smoke suite.
