# Part 10. Hard things to automate, and how teams solve them

These come up as "what was the hardest thing you automated?" Pick two you can talk about in depth.

### 1. One-time passwords and two-factor sign-in

**Why hard:** the code goes to a phone or email. **Solutions:** a test-only bypass or fixed OTP in non-production environments; read the code from a test mailbox or SMS provider API; generate TOTP codes yourself from the shared secret (RFC 6238) for test accounts; or authenticate with client credentials for service-to-service APIs and test the OTP flow separately.

### 2. CAPTCHA

It exists to stop automation. Ask for a test key or a bypass flag in lower environments; never try to beat it in tests. Test the API behind it directly.

### 3. Email or SMS verification links

Use a test mail service with an API (or a local SMTP catcher), poll for the message with Awaitility, extract the link with a regex, then call it. Use unique addresses per test (plus-addressing).

### 4. OAuth authorisation code flow (browser login)

The full flow needs a browser. For API tests use client credentials or a test-only token endpoint; cache tokens; refresh before expiry. Cover the browser flow with a few UI tests. In the repo: `OAuth2ClientCredentialsAuth` and `TokenRefreshFilter`.

### 5. Request signing (HMAC, JWS) and encryption

Many payment and banking APIs require a signature over the body and headers. Write a Rest Assured filter that computes the signature after the body is final and adds the header, so every request is signed consistently. The JWT test in `Security/` shows HMAC-SHA256 verification; the same `Mac` code signs requests. Test tampering: change one byte and expect 401.

### 6. Asynchronous processing and eventual consistency

The API answers before the work is done. Poll with Awaitility for the final state (status endpoint, database row, event) with a sensible timeout; never fixed sleeps. Use correlation ids to find your record among others.

### 7. Time-dependent logic

Expiry, cut-off times, end-of-day batches, daylight saving. Inject a `Clock` (as the repo's OAuth strategy and payment service do) so tests control "now"; in environments you cannot control, create data relative to the current time and avoid running near boundaries.

### 8. Test data that must be unique or consumed

Card numbers, accounts, emails that can only be used once. Generate them (Luhn-valid test card generator, UUID-based emails), keep a pool per environment with locking for parallel runs, or create fresh data through the API at the start of each test.

### 9. Shared, unstable test environments

Other teams change data and deploy without notice. Use unique data, correlation ids, health checks before the suite, mocks for the least stable neighbours, and separate "environment broken" from "test failed" in reports.

### 10. Third-party sandboxes with limits

Rate limits, missing scenarios, slow responses. Record and replay (WireMock record mode), stub the scenarios the sandbox cannot produce (declines, timeouts), and keep a small scheduled live suite.

### 11. Validating binary and document content (PDF, Excel, images)

Check headers and checksums first (`Files/FileTransferTest`); then parse: Apache POI for Excel, PDFBox for PDF text, image libraries for dimensions. Compare to a stored, reviewed golden file when output is deterministic.

### 12. WebSockets, server-sent events and streaming

Rest Assured is for request/response. Use a WebSocket client (Java's `HttpClient.newWebSocketBuilder()`), collect messages into a thread-safe queue, and assert with Awaitility.

### 13. Message queues and Kafka

Consumers in tests must not steal messages from real consumers: use a unique consumer group, filter by correlation id, and read from the right offset. Locally, use `@EmbeddedKafka` or Testcontainers (`Service/PaymentEventsKafkaIT`).

### 14. Databases you cannot reset

Read-only checks in shared environments; full control with Testcontainers in CI (`Service/PaymentsPostgresIT`); clean up by id, never with broad deletes.

### 15. Rate-limited or quota-limited APIs in CI

Reduce parallelism for that suite, back off on 429 with `Retry-After`, cache read-only results, and use separate credentials for CI. The repo met this twice in its own CI (Maven Central and the NVD) and fixed it by pacing and avoiding repeat downloads.

### 16. Flaky tests caused by parallel execution

Static state, shared files, fixed ports. Fix with `ThreadLocal` (`Framework/context/TestContext`), random ports, temporary directories per test, and an ArchUnit rule that forbids reassignable static fields in the framework.

### 17. Contract drift between teams

Your mocks say one thing, the real service another. Consumer-driven contracts (Pact) and provider verification in the provider's build, with a broker and `can-i-deploy`, close the gap (`Service/contract/`).

### 18. Legacy APIs without documentation

Capture real traffic (proxy or logs), write characterisation tests that lock in current behaviour, generate an OpenAPI draft from the traffic, then refactor with the tests as a safety net.
