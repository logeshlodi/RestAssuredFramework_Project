# Part 1. Foundations

## What an API is

An API (Application Programming Interface) is a contract that lets one program ask another for data or for an action. A mobile banking app asks the bank's server for a balance; a checkout page asks a payments service to authorise a card. On the web this conversation uses **HTTP**, and the answer is data (usually JSON) instead of a web page.

**Why it matters:** most business logic lives behind APIs. UI tests are slow and break when a button moves; API tests run in milliseconds, check the rules directly, and find bugs before any screen exists. In a typical enterprise test pyramid, API tests are the largest automated layer above unit tests.

## Request and response

Every call is one request and one response.

```text
POST /api/payments HTTP/1.1              HTTP/1.1 201 Created
Host: payments.example.com               Location: /api/payments/pay_1a2b3c
Content-Type: application/json           Content-Type: application/json
Idempotency-Key: order-1001
Authorization: Bearer eyJhbGciOi...      {"id":"pay_1a2b3c",
                                          "status":"AUTHORISED",
{"merchantId":"M-1","amountMinor":4999,   "responseCode":"00",
 "currency":"INR",                        "maskedPan":"411111******1111"}
 "cardNumber":"<test card>"}
```

| Part | Request | Response |
| --- | --- | --- |
| Action / result | Method (GET, POST, PUT, PATCH, DELETE) | Status code (201) |
| Address | URL: scheme, host, port, path, query string | |
| Metadata | Headers (Content-Type, Accept, Authorization) | Headers (Location, Content-Type, Set-Cookie) |
| Data | Body (POST, PUT, PATCH) | Body |

## HTTP methods and their properties

| Method | Purpose | Safe (no change) | Idempotent (repeat = same effect) | Typical success |
| --- | --- | --- | --- | --- |
| GET | Read | Yes | Yes | 200 |
| HEAD | Headers only, no body | Yes | Yes | 200 |
| OPTIONS | Which methods are allowed | Yes | Yes | 200 / 204 |
| POST | Create, or run an action | No | No | 201 (create) / 200 / 202 |
| PUT | Replace the whole resource | No | Yes | 200 / 204 |
| PATCH | Change part of a resource | No | Not guaranteed | 200 |
| DELETE | Remove | No | Yes | 200 / 204 |

**Repo example:** `Basics/HttpVerbsTest.java` sends GET, PATCH, HEAD and OPTIONS to the local learning API and shows the difference between PUT and PATCH.

**Interview angle:** "Is POST idempotent?" No: two identical POSTs can create two payments. That is why payment APIs accept an **Idempotency-Key** header so a retry returns the first result (see Part 3 and `Resilience/ResiliencePatternsTest.idempotencyKeyPreventsDuplicates`).

## Status codes

| Code | Meaning | When you see it |
| --- | --- | --- |
| 200 OK | Success with a body | GET, PUT, PATCH |
| 201 Created | New resource; `Location` header points at it | POST |
| 202 Accepted | Work started, finishes later | Async jobs, report generation |
| 204 No Content | Success, empty body | DELETE, some PUTs |
| 304 Not Modified | Your cached copy is still valid | Conditional GET with ETag |
| 400 Bad Request | Malformed or invalid input | Missing field, wrong type |
| 401 Unauthorized | Not authenticated (no or bad token) | Expired token |
| 403 Forbidden | Authenticated, not allowed | Wrong role |
| 404 Not Found | No such resource or route | Wrong id |
| 405 Method Not Allowed | Method not supported on that path | DELETE on a read-only resource |
| 409 Conflict | Clashes with current state | Duplicate, version conflict |
| 415 Unsupported Media Type | Wrong Content-Type | XML sent to a JSON API |
| 422 Unprocessable | Valid shape, refused by a business rule | Card fails Luhn check |
| 429 Too Many Requests | Rate limit hit; check `Retry-After` | Bursty test suites |
| 500 Internal Server Error | Server bug | Always worth a bug report |
| 502 / 503 / 504 | Gateway, unavailable, timeout | Downstream outage |

A good API answers a wrong request with a 4xx and a clear message. A 500 caused by bad input is a bug: the generated tests in Part 7 found exactly this in the payments service (a null card number returned 500).

## REST in one page

REST (Representational State Transfer) is a style, not a standard:

- **Resources** are nouns with URLs: `/friends/999`, `/api/payments/{id}`.
- **Methods** are the verbs; do not put verbs in URLs (`/getFriend` is not RESTful).
- **Stateless:** each request carries everything needed (token, ids); the server keeps no session between calls.
- **Representations:** the same resource can be JSON or XML, chosen with `Accept`.
- **Hypermedia** (optional): responses link to next steps, such as a `next` link for pagination.

Other API styles you will meet: **SOAP** (XML envelopes, WSDL; banks and insurers), **GraphQL** (one endpoint, the client chooses fields), **gRPC** (binary, HTTP/2), **event APIs** (Kafka, webhooks). The repo covers SOAP and GraphQL in `Protocols/`, Kafka in `Service/`.

## JSON and XML

```json
{
  "id": "999",
  "firstName": "Arshbir",
  "roles": ["admin", "tester"],
  "address": { "city": "Chennai", "street": "Edward Road" }
}
```

JSON has objects `{}`, arrays `[]`, strings, numbers, booleans and `null`. A **path** finds a value: `firstName`, `roles[0]`, `address.city`. Rest Assured calls this **JsonPath**, using Groovy's **GPath** syntax.

XML adds attributes and namespaces: `<ns:user id="1"><ns:name>Ada</ns:name></ns:user>`. Rest Assured reads it with the same path style (`user.name`, `user.@id`). See `Protocols/SoapAndXmlTest.java`.

## What to test in an API

A complete API test checks four things, then the unhappy paths:

1. **Status code** is exactly right (201, not just "2xx").
2. **Body:** values (business correctness) and shape (contract: fields, types, required).
3. **Headers:** `Content-Type`, `Location`, caching, security headers; no secrets leaked.
4. **Side effects:** database rows, events published, emails sent, audit logs.

Then negative and edge cases: missing and null fields, wrong types, boundaries, no token, expired token, wrong role, duplicates, concurrency, large payloads, special characters, rate limits, downstream failure.

| Test type | Question it answers | Repo |
| --- | --- | --- |
| Functional | Does it do the right thing? | `Basics/`, `Payloads/` |
| Contract / schema | Is the shape what consumers rely on? | `Contract/`, `Service/contract/` |
| Negative | Does it reject bad input safely? | `Generated/`, `Advanced/` |
| Security | Auth, authorisation, data exposure | `Auth/`, `Security/` |
| Integration | Does it work with its database and events? | `Service/` |
| Resilience | Retries, timeouts, rate limits | `Resilience/`, `Mocking/`, `HttpConfig/` |
| Performance (light) | Is it fast enough? | `.time(lessThan(...))` in `Advanced/` |
| End-to-end / live | Does the real deployed thing work? | `Live/` |
