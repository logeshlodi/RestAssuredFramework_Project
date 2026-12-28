# Rest Assured in depth

Module 11 of the [learning roadmap](learning-roadmap.md): the behaviour real APIs have that simple CRUD examples skip. Every example is deterministic (local fixture or WireMock) and runs in the default build.

```bash
./mvnw test -Dtest='CustomFiltersTest,ResiliencePatternsTest,TimeoutsAndHttpsTest,RedirectsAndCompressionTest,JwtTokenTest,FileTransferTest,GraphQlTest,SoapAndXmlTest,OpenApiContractTest'
```

| # | Topic | Class | Key API |
| --- | --- | --- | --- |
| 11a | Custom filters, log masking | `filters/CustomFiltersTest`, `filters/TokenRefreshFilter` | `Filter`, `ctx.next`, `ctx.send`, `LogConfig.blacklistHeader` |
| 11b | Pagination, async jobs, ETag, idempotency, 429 | `resilience/ResiliencePatternsTest`, `resilience/RetryAfterHandler` | `next` links, Awaitility `await().until`, `If-None-Match`, `Idempotency-Key`, `Retry-After` |
| 11c | Timeouts and HTTPS | `httpconfig/TimeoutsAndHttpsTest` | `HttpClientConfig.connectTimeout/readTimeout`, `relaxedHTTPSValidation()` |
| 11c | Redirects, compression, query encoding | `httpconfig/RedirectsAndCompressionTest` | `redirects().follow(false)`, `redirects().max(n)`, `Location`, gzip and `DecoderConfig.noContentDecoders()`, repeated `queryParam`, `%20` |
| 11d | JWT access tokens | `security/JwtTokenTest`, `security/Jwt` | claims, `exp`, HS256 signature, tampering |
| 11e | Downloads and multipart uploads | `files/FileTransferTest` | `asByteArray()`, SHA-256, `multiPart(name, file, bytes, mime)` |
| 11f | GraphQL | `protocols/GraphQlTest` | `{query, variables}`, errors with HTTP 200 |
| 11g | SOAP and XML | `protocols/SoapAndXmlTest` | `SOAPAction`, GPath on XML, `hasXPath`, faults, `matchesXsdInClasspath` |
| 11h | OpenAPI contract | `contract/OpenApiContractTest`, `contract/OpenApiSchemas` | schemas from `openapi/learning-api.yaml` via JSON Pointer |

## 11a. Custom filters and log masking

- `TokenRefreshFilter` adds a bearer token; on 401 it fetches a new one and replays the request **once**. `ctx.next(...)` can only be called once per chain, so the replay uses `ctx.send(request)`, which runs the filters again; a flag stops the replay from refreshing a second time.
- `LogConfig.blacklistHeader("Authorization", "X-API-Key")` makes every Rest Assured log print `[ BLACKLISTED ]` instead of the value. `blacklistDefaultSensitiveHeaders()` covers the usual ones.
- **Interview:** *How would you handle token expiry in a long suite?* A filter that refreshes on 401 (or before `exp`), limited to one retry. *How do you keep tokens out of CI logs?* Log only on failure and blacklist sensitive headers.

## 11b. Resilience patterns

- **Pagination:** follow `next` until it is null, with an upper bound on pages so a buggy server cannot loop forever. Variants: `page`/`size`, `offset`/`limit`, cursor tokens, `Link` headers.
- **Async jobs:** `202 Accepted` + `Location`, then poll. Awaitility (`await().atMost(5s).pollInterval(100ms).until(...)`) replaces `Thread.sleep` loops and fails with a clear timeout.
- **ETag:** send the `ETag` back as `If-None-Match`; `304 Not Modified` with an empty body means "your copy is current".
- **Idempotency keys:** the same `Idempotency-Key` must never create a second payment; the replay returns the original result. Critical for payments, where clients retry on timeouts.
- **Rate limits:** on `429`, wait for `Retry-After` (capped) and retry a limited number of times.
- **Interview:** *Why is POST not safe to retry, and how do idempotency keys fix that?* *How do you test an async API without sleeps?*

## 11c. Timeouts and HTTPS

- Rest Assured 7 uses the JDK HTTP client by default (`HttpClientType.JDK`; Apache 5 is optional). Timeouts are `Duration`s: `HttpClientConfig.httpClientConfig().connectTimeout(...).readTimeout(...)`.
- A self-signed certificate is rejected (`PKIX path building failed`) unless you trust it. `relaxedHTTPSValidation()` trusts everything: acceptable for a throw-away test environment, never for production or for tests that must prove TLS works. The proper fix is a trust store with the environment's CA (`SSLConfig.trustStore(...)`), and for mutual TLS a key store with the client certificate (`SSLConfig.keyStore(...)`).
- **Interview:** *Connect timeout vs read timeout?* Connect: establishing the TCP/TLS connection. Read: waiting for response data after connecting.

### Redirects and compression (added December 2026)

- Rest Assured follows redirects by default, so a test that only checks the final 200 cannot see a wrong `Location` or a redirect loop. `redirects().follow(false)` stops at the 3xx; `redirects().max(n)` fails a chain that is too long.
- Compressed answers (`Content-Encoding: gzip`) are unpacked before any body check. `DecoderConfig.noContentDecoders()` stops offering gzip, which is how a test proves the server also answers uncompressed.
- A repeated query parameter (`queryParam("tag", "sale", "new")`) becomes `tag=sale&tag=new`; a space is sent as `%20`.
- Live twin: `httpconfig/RedirectsAndCompressionLiveTest` on httpbin.org.

## 11d. JWT

- A JWT is `base64url(header).base64url(payload).signature`. Anyone can read and edit the payload; only the signature proves it was issued by the server.
- Test the claims your API relies on (`sub`, roles/scopes, `exp`, audience) and negative cases: expired, tampered, wrong audience, missing scope → 401/403.
- `security/Jwt` uses only the JDK to show the mechanics. Use a maintained library (jjwt, Nimbus) in real code, and RS256/ES256 with public keys rather than shared secrets.

## 11e. Files

- Assert more than the status: `Content-Type`, `Content-Disposition` file name, size or checksum (`SHA-256`), and for text formats the parsed content.
- Multipart: each `multiPart(...)` call is one part with its own name, file name and MIME type. WireMock's `aMultipart()` matcher proves both parts arrived with the right content.

## 11f. GraphQL

- One endpoint, always POST, body `{"query": "...", "variables": {...}}`. Build the body with a `Map` so variables are escaped correctly.
- Errors usually come back with **HTTP 200** and an `errors` array; partial data is possible. Always assert `errors` is absent on happy paths.

## 11g. SOAP and XML

- SOAP 1.1: XML envelope, `Content-Type: text/xml`, `SOAPAction` header; faults usually with HTTP 500 and `faultcode`/`faultstring`.
- Rest Assured GPath reads XML by local element name (`Envelope.Body.GetBalanceResponse.Balance`, attributes with `.@currency`). For namespace-exact checks use XPath with `namespace-uri()`.
- `matchesXsdInClasspath("xsd/user.xsd")` validates structure, like JSON Schema for JSON.

## 11h. OpenAPI contract

- The schemas live in the API's OpenAPI file, so documentation and tests share one source of truth. `OpenApiSchemas.errors("User", json)` validates against `#/components/schemas/User`.
- Validate request bodies before sending (catches broken test data) and responses after.
- Full OpenAPI filters (Atlassian `openapi-request-validator-restassured`) also check paths, parameters and status codes. Version 3.0.0 needs networknt json-schema-validator 2.x, while Rest Assured 7.0.1 uses 3.x, so it cannot share a classpath here yet. Revisit when either side updates.
- **Interview:** *JSON Schema vs OpenAPI validation vs consumer-driven contracts (Pact)?* Schema: one payload's shape. OpenAPI: the provider's documented API. Pact: what each consumer actually relies on, verified against the provider (Phase C).

## Enterprise perspective

| Technique | Why enterprises use it | Watch out for |
| --- | --- | --- |
| Token-refresh filter | Long suites outlive tokens | Retrying 401s forever; mask tokens in logs |
| Awaitility polling | Async, event-driven systems | Generous timeouts hide slow systems; keep them realistic |
| Idempotency tests | Duplicate payments are a top production incident | Test concurrent replays, not only sequential |
| Timeouts everywhere | A hung dependency should fail one test, not the pipeline | Too-tight timeouts cause flaky failures on slow agents |
| Trust stores over relaxed HTTPS | Proves TLS is configured correctly | Certificate rotation breaks stored trust stores |
| OpenAPI-driven checks | Docs and tests cannot drift | Spec must be maintained; strict schemas reject harmless additions |

**Docs:** [Rest Assured usage](https://github.com/rest-assured/rest-assured/wiki/Usage), [Awaitility](https://github.com/awaitility/awaitility/wiki/Usage), [RFC 9110 conditional requests](https://www.rfc-editor.org/rfc/rfc9110#name-conditional-requests), [RFC 6585 429](https://www.rfc-editor.org/rfc/rfc6585#section-4), [RFC 7519 JWT](https://www.rfc-editor.org/rfc/rfc7519), [GraphQL over HTTP](https://graphql.org/learn/serving-over-http/), [OpenAPI](https://spec.openapis.org/oas/latest.html), [WireMock](https://wiremock.org/docs/).
