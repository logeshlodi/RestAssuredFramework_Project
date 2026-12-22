# Part 5. API security testing

You are not expected to be a penetration tester. You are expected to build security checks into everyday API testing, know the common weaknesses, and know when to call a specialist. The reference list is the **OWASP API Security Top 10 (2023 edition)**.

## OWASP API Security Top 10, with a test for each

### API1: Broken object level authorisation (BOLA)

A user can read or change another user's object by changing an id in the URL. The most common and most damaging API flaw.

**Test:** log in as user A, create an object, then request it as user B. (`asUser` stands for a small helper that returns a request spec with that user's token.)

```java
String id = given().spec(asUser("alice")).body(FriendMother.random())
    .post("/friends").then().statusCode(201).extract().path("id");

given().spec(asUser("bob"))
    .get("/friends/{id}", id)
    .then().statusCode(anyOf(is(403), is(404)));   // never 200
```

Also try sequential ids (`id + 1`) and ids from another tenant. Prefer 404 so attackers cannot learn which ids exist.

### API2: Broken authentication

Weak login, tokens that never expire, tokens accepted after logout, no lockout.

**Tests:** request without a token (expect 401), with a garbage token, with an expired token, with a token signed by a different key, with a tampered payload. The repo checks several of these: `Auth/OAuth2ClientCredentialsTest.rejectsMissingToken` and `rejectsWrongClientSecret`, and `Security/JwtTokenTest.tamperedTokenIsDetected`.

### API3: Broken object property level authorisation

The API returns fields the user should not see (excessive data exposure), or accepts fields the user should not set (mass assignment).

**Tests:**

- Assert the response does **not** contain sensitive fields: `.body("$", not(hasKey("passwordHash")))`, `.body("$", not(hasKey("internalNotes")))`.
- Send extra fields and check they are ignored or rejected: `{"name":"x","role":"admin"}` must not make the user an admin. Read the object back to confirm.

### API4: Unrestricted resource consumption

No limits on request size, page size, rate or expensive operations.

**Tests:** `?size=100000` should be capped; a 50 MB body should get 413; many fast requests should get 429 with `Retry-After` (the repo's `Resilience/RetryAfterHandler` shows the client side); deeply nested GraphQL queries should be limited.

### API5: Broken function level authorisation

A normal user can call admin functions.

**Test:** call every admin endpoint (`DELETE /users/{id}`, `POST /admin/...`) with a normal user's token; expect 403. Also try changing the HTTP method: if `GET /users/{id}` is allowed, is `DELETE` too?

### API6: Unrestricted access to sensitive business flows

Automated abuse of a legitimate flow: buying all stock, mass account sign-ups, spamming a "send invite" endpoint.

**Test:** run the flow many times fast and check the business controls kick in (rate limits per user, captcha, limits per account). Agree the expected limits with the product owner first.

### API7: Server-side request forgery (SSRF)

The API fetches a URL the user provides (a webhook, an image URL) and can be tricked into calling internal addresses.

**Test:** submit `http://localhost`, `http://169.254.169.254/` (cloud metadata), `file:///etc/passwd` and internal host names as the URL. Expect a validation error, never the content.

### API8: Security misconfiguration

Verbose errors, missing security headers, open CORS, debug endpoints, unpatched libraries.

**Tests:**

```java
given().get("/users/{id}", "not-a-number")
    .then().statusCode(400)
    .body(not(containsString("Exception")))
    .body(not(containsString("at org.")));       // no stack traces

given().get("/users")
    .then().header("X-Content-Type-Options", "nosniff")
    .header("Strict-Transport-Security", notNullValue());

given().header("Origin", "https://evil.example")
    .options("/users")
    .then().header("Access-Control-Allow-Origin",
        not(anyOf(is("*"), is("https://evil.example"))));
```

Library checks: the repo runs OWASP Dependency-Check in CI and fails on a CVSS score of 9 or more.

### API9: Improper inventory management

Old API versions or undocumented endpoints still running without the newer protections.

**Tests:** compare the endpoints the gateway exposes with the OpenAPI spec; call `/v1/` versions of endpoints that are now `/v2/`; make sure test and debug endpoints are not reachable in production.

### API10: Unsafe consumption of APIs

Your service trusts data from third-party APIs too much.

**Tests:** stub the third party with WireMock to return malformed JSON, huge payloads, slow responses, redirects and injection strings, and check your service validates, times out and fails safely (`Mocking/WireMockStubbingTest` shows the stubbing technique).

## More checks for every API

- **Input validation:** SQL and NoSQL injection strings (`' OR 1=1 --`, `{"$ne": null}`), script tags, very long strings, unicode, nulls. Expect 400, never 500 and never a changed result.
- **Transport:** HTTPS only; HTTP redirects or is refused; old TLS versions refused.
- **Tokens:** short expiry; refresh works; logout or revoke invalidates; tokens never appear in URLs or logs. `Filters/CustomFiltersTest` shows how to mask the `Authorization` header in Rest Assured logs with `blacklistHeader`.
- **JWT specifics:** reject `alg: none`; reject a token signed with a different key; check `exp`, `iss` and `aud` (`Security/JwtTokenTest` decodes and checks claims).
- **Rate limits:** 429 with `Retry-After` after the agreed number of requests.
- **Error messages:** the same message for "user not found" and "wrong password", so attackers cannot discover accounts.
- **Logs:** no passwords, tokens or full personal data in application or test logs.

## Tools

| Tool | Use |
| --- | --- |
| OWASP ZAP | Free scanner; run its API scan against the OpenAPI spec in CI |
| Burp Suite | Manual testing and interception by security testers |
| OWASP Dependency-Check, Snyk, Dependabot | Vulnerable libraries |
| Secret scanners (gitleaks, GitHub secret scanning) | Keys committed by mistake |
| Rest Assured | Your own repeatable security regression tests, like the examples above |

**Where you fit:** automate the checks above as regression tests so a fixed security bug never returns, run a scanner in the pipeline, and bring in specialists for penetration tests before major releases.

## Security questions with answers

1. **What is BOLA and how do you test it?** Accessing another user's object by changing its id. Create as user A, request as user B, expect 403 or 404.
2. **What is the difference between authentication and authorisation?** Authentication proves who you are (401 when missing or wrong). Authorisation decides what you may do (403 when not allowed).
3. **How do you test JWT security?** Expired token, wrong signature, tampered payload, `alg: none`, wrong audience or issuer; all must be rejected.
4. **What is mass assignment?** The API binds every field in the request to the object, so a user can set fields like `role` or `isAdmin`. Send them and read the object back.
5. **How would you add security testing to a pipeline?** Dependency scan, secret scan, a ZAP API scan against staging, and Rest Assured regression tests for authorisation rules.
6. **What headers do you check?** `Strict-Transport-Security`, `X-Content-Type-Options`, `Content-Security-Policy` where relevant, CORS headers, and no `Server` version details.
7. **How do you test rate limiting?** Send requests past the limit; expect 429 and `Retry-After`; check the limit resets.
8. **Why should an API return 404 instead of 403 for another user's object?** It does not reveal that the object exists.
9. **What is SSRF?** Making the server call a URL of the attacker's choosing, often internal addresses. Test URL inputs with internal and metadata addresses.
10. **How do you test for injection in an API?** Send injection strings in every field and parameter; expect 400 and no change in behaviour; never a 500 or a database error.
11. **What is excessive data exposure?** The API returns more fields than the client needs, relying on the client to hide them. Assert sensitive fields are absent.
12. **How do you keep secrets out of test code?** Environment variables or a secret store, never in files in Git; mask them in logs. The repo reads secrets from the environment only.
13. **What is CORS and how do you test it?** Browser rules for cross-site requests. Send an `Origin` from an unknown site; the API must not echo it back or allow `*` with credentials.
14. **Who is responsible for security testing?** Everyone: developers write secure code, testers automate security regression checks, specialists do penetration tests, and the pipeline runs scanners.
15. **What would you do if you found a security bug?** Report it privately to the right people with steps to reproduce, rate its severity, never share details publicly, and add a regression test after the fix.
