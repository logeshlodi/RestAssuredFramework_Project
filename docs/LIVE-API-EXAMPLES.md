# Live API examples: every lesson on a real public API

Most lessons in this repository run against the in-process `Support.LearningApiFixture` or
WireMock. That keeps `./mvnw verify` fast, offline and deterministic, but it also means a lesson
only ever proved itself against our own copy of an API. Since December 2026 every lesson that
calls an API has a **live twin**: a `*LiveTest` class next to it (same package, same lesson,
same method names where possible) that calls a free public practice API instead.

| Run | Command | What runs |
| --- | --- | --- |
| Fast, offline (pull-request CI) | `./mvnw verify` | Local twins only; the `live` group and `@live` scenarios are excluded |
| Live (needs the internet) | `./mvnw verify -Plive` | Only the live twins and the `@live` Cucumber features |
| One live twin | `./mvnw verify -Plive -Dtest=HttpVerbsLiveTest` | That class only |
| IDE | Run any `*LiveTest` class, or `TestNG.xml` test "Live public APIs" | The same live classes |

The **Live API smoke** workflow (`.github/workflows/live-api-smoke.yml`) runs `-Plive` every
Monday, on demand, and on every pull request that changes tests or the POM. It is not a
required check: an outage on a free public service must never block a merge.

## The public APIs

None of them needs an account or an API key. Logins are the demo logins each service prints in
its own documentation, and each can still be overridden from an environment variable, the way a
real suite reads credentials from CI secrets. All of them live in `Live/PublicApis.java`.

| API | Used for | Login |
| --- | --- | --- |
| [JSONPlaceholder](https://jsonplaceholder.typicode.com) | CRUD verbs, payload echo, users and todos, schema and OpenAPI checks, ETags | none (writes are simulated) |
| [Restful-Booker](https://restful-booker.herokuapp.com) | Token login, real create/read/update/delete of bookings | `admin` / `password123` (`RESTFUL_BOOKER_USERNAME`, `RESTFUL_BOOKER_PASSWORD`) |
| [Postman Echo](https://postman-echo.com) | Basic auth, headers, cookies, query and form echo, multipart, status codes, delays | `postman` / `password` for `/basic-auth` |
| [httpbin.org](https://httpbin.org) | Bearer check, XML sample, PNG and text downloads | none |
| [Duende IdentityServer demo](https://demo.duendesoftware.com) | OAuth 2.0 client credentials, RS256 JWTs with a JWKS, token refresh | client `m2m` / `secret` (`DUENDE_CLIENT_SECRET`) |
| [Countries GraphQL](https://countries.trevorblades.com) | GraphQL queries, variables, errors | none |
| [W3Schools TempConvert](https://www.w3schools.com/xml/tempconvert.asmx) | SOAP 1.1 envelope, namespaces, faults | none |
| [PokeAPI](https://pokeapi.co) | Versioned routes (`/api/v2`), pagination by `next` links | none |
| [badssl.com](https://badssl.com) | Self-signed, untrusted-root and expired certificates | none |

## Lesson by lesson

| Lesson (local twin) | Live twin | Live target | What changed for the live version |
| --- | --- | --- | --- |
| `TestTrigger.Trigger` (TC1-TC4) | `TestTrigger.TriggerLiveTest` | Restful-Booker | The original flow targeted json-server on localhost and the offline dummy.restapiexample.com; the live twin keeps the ordered flow (`priority`, `dependsOnMethods`) on bookings |
| `Basics.HttpVerbsTest` | `Basics.HttpVerbsLiveTest` | JSONPlaceholder | OPTIONS answers with CORS headers instead of `Allow`; status line may be HTTP/2 |
| `Payloads.PayloadStylesTest` | `Payloads.PayloadStylesLiveTest` | JSONPlaceholder `POST /posts`, Postman Echo | Echo is `201` + `id: 101`; form posts say `charset=UTF-8` (Postman Echo answers Rest Assured's default ISO-8859-1 with 500) |
| `Assertions.AssertionStylesTest` | `Assertions.AssertionStylesLiveTest` | JSONPlaceholder users and todos | Root-array paths; the local-file JsonPath lesson has no API call and stays local |
| `Advanced.AdvancedApiTest` | `Advanced.AdvancedApiLiveTest` | JSONPlaceholder, httpbin, Postman Echo | Cookie set by a 302 (redirects off), API key shown by echo, generous response-time limit, schema `schemas/live/jsonplaceholder-user.json` |
| `Advanced.OAuthAndProfilesTest` | `Advanced.OAuthAndProfilesLiveTest` | Duende demo, PokeAPI | New `environments/live.properties` profile; versioning shown by PokeAPI's `/api/v2` links |
| `Advanced.ExternalDataApiTest` | `Advanced.ExternalDataApiLiveTest` | JSONPlaceholder | Data in `data/live-users.*` |
| `Auth.OAuth2ClientCredentialsTest` | `Auth.OAuth2ClientCredentialsLiveTest` | Duende demo | A wrong secret is `400 invalid_client` (RFC 6749 allows 400 or 401) |
| `DataDriven.DataDrivenTest` | `DataDriven.DataDrivenLiveTest` | JSONPlaceholder | Data in `testdata/live-users.json`, `.csv`, `.xlsx` |
| `DesignPatterns.AuthStrategyTest` | `DesignPatterns.AuthStrategyLiveTest` | Postman Echo, httpbin, Duende demo | The same strategy classes, real servers; token caching checked against real tokens |
| `DesignPatterns.ApiClientPatternTest` | `DesignPatterns.ApiClientPatternLiveTest` | JSONPlaceholder | New `Framework.client.PostsApiClient` and `Post` record |
| `DesignPatterns.FluentRequestTest` | `DesignPatterns.FluentRequestLiveTest` | Postman Echo, httpbin | The echo shows the correlation id the filter added |
| `Filters.CustomFiltersTest` | `Filters.CustomFiltersLiveTest` | Duende demo, Postman Echo | A bad token gets a real 401; the filter fetches a real token and replays once |
| `Resilience.ResiliencePatternsTest` | `Resilience.ResiliencePatternsLiveTest` | PokeAPI, JSONPlaceholder | Pagination and ETag only (see "Local only" below) |
| `HttpConfig.TimeoutsAndHttpsTest` | `HttpConfig.TimeoutsAndHttpsLiveTest` | Postman Echo `/delay`, badssl.com | Real slow endpoint and real broken certificates; `relaxedHTTPSValidation()` stays local (badssl.com drops lenient clients at random). badssl.com also drops some strict handshakes before sending a certificate: those dropped connections are retried (self-signed, then untrusted-root), and the test passes only on a real PKIX/certificate rejection |
| `Security.JwtTokenTest` | `Security.JwtTokenLiveTest` | Duende demo | RS256 signature checked with the server's JWKS public key (`Jwt.hasValidRs256Signature`) |
| `Files.FileTransferTest` | `Files.FileTransferLiveTest` | httpbin, Postman Echo | PNG signature and checksum, text download, JSON + file multipart |
| `Protocols.GraphQlTest` | `Protocols.GraphQlLiveTest` | Countries GraphQL | Errors still arrive with HTTP 200; an unknown id is `null`, not an error |
| `Protocols.SoapAndXmlTest` | `Protocols.SoapAndXmlLiveTest` | W3Schools TempConvert, httpbin `/xml` | dataaccess.com and dneonline.com were tried first and dropped (they refuse GitHub runners / the JDK client); XSD `xsd/live/slideshow.xsd` |
| `Contract.OpenApiContractTest` | `Contract.OpenApiContractLiveTest` | JSONPlaceholder | Spec `openapi/jsonplaceholder.yaml`; drift shown by checking the real user against the learning API's schema |
| `Reporting.AllureReportingTest` | `Reporting.AllureReportingLiveTest` | JSONPlaceholder | Same labels and steps |
| `Parallel.ParallelSafetyTest` | `Parallel.ParallelSafetyLiveTest` | Postman Echo, JSONPlaceholder | Twelve small calls: a thread-safety check, never a load test |
| `features/friends.feature`, `features/users.feature` | `features/live/booking.feature`, `features/live/users.feature` | Restful-Booker, JSONPlaceholder | Tag `@live`; `ScenarioContext.usePublicApi` switches the target, new steps in `Cucumber/LiveApiSteps` |
| (already live) | `Live.PublicApiLiveTest` | JSONPlaceholder, Restful-Booker | Unchanged |

## Local only, on purpose

These lessons are about controlling the server, which no free public API lets you do on demand,
so they have no live twin:

| Class | Why it stays local |
| --- | --- |
| `Mocking.WireMockStubbingTest` | The lesson is WireMock itself: stubs, request matching, injected faults and delays |
| `Resilience.ResiliencePatternsTest` (async job, idempotency key, 429 + Retry-After) | Needs a server that changes its answer on cue |
| `DesignPatterns.ConfigManagerTest`, `Quality.ArchitectureRulesTest` | No API call |
| `Service.*`, `Service.contract.*`, `Generated.GeneratedNegativeTest` | Test this repository's own payments service (MockMvc, a real local server, Kafka, Testcontainers, Pact) |

## Rules the live twins follow

- Writes only on practice APIs that exist for it, and every Restful-Booker booking that is created is deleted again.
- No load: a handful of calls per test, never a loop against a public service.
- Generous timeouts and response-time limits: these are public services on the internet.
- No real secrets anywhere: only the demo logins above.
