# Live API examples: every lesson on a real public API

Most lessons in this repository run against the in-process `support.LearningApiFixture` or
WireMock. That keeps `./mvnw verify` fast, offline and deterministic, but it also means a lesson
only ever proved itself against our own copy of an API. Since December 2026 every lesson that
calls an API has a **live twin**: a `*LiveTest` class next to it (same package, same lesson,
same method names where possible) that calls a free public practice API instead.

| Run | Command | What runs |
| --- | --- | --- |
| Fast, offline (pull-request CI) | `./mvnw verify` | Local twins only; the `live` group and `@live` scenarios are excluded |
| Live (needs the internet) | `./mvnw verify -Plive` | Only the live twins and the `@live` Cucumber features |
| One live twin | `./mvnw verify -Plive -Dtest=HttpVerbsLiveTest` | That class only |
| IDE | Run any `*LiveTest` class, or `suites/all-modules.xml` test "Live public APIs" | The same live classes |

The **Live API smoke** workflow (`.github/workflows/live-api-smoke.yml`) runs `-Plive` every
Monday, on demand, and on every pull request that changes tests or the POM. It is not a
required check: an outage on a free public service must never block a merge.

## The public APIs

None of them needs an account or an API key. Logins are the demo logins each service prints in
its own documentation, and each can still be overridden from an environment variable, the way a
real suite reads credentials from CI secrets. All of them live in `live/PublicApis.java`.

| API | Used for | Login |
| --- | --- | --- |
| [JSONPlaceholder](https://jsonplaceholder.typicode.com) | CRUD verbs, payload echo, users and todos, schema and OpenAPI checks, ETags | none (writes are simulated) |
| [Restful-Booker](https://restful-booker.herokuapp.com) | Token login, real create/read/update/delete of bookings | `admin` / `password123` (`RESTFUL_BOOKER_USERNAME`, `RESTFUL_BOOKER_PASSWORD`) |
| [Postman Echo](https://postman-echo.com) | Basic auth, headers, cookies, query and form echo, multipart, status codes, delays | `postman` / `password` for `/basic-auth` |
| [httpbin.org](https://httpbin.org) | Bearer check, Digest login, redirects, gzip, query echo, XML sample, PNG and text downloads | none (Digest's demo user is part of the address) |
| [Duende IdentityServer demo](https://demo.duendesoftware.com) | OAuth 2.0 client credentials, RS256 JWTs with a JWKS, token refresh | client `m2m` / `secret` (`DUENDE_CLIENT_SECRET`) |
| [Countries GraphQL](https://countries.trevorblades.com) | GraphQL queries, variables, errors | none |
| [W3Schools TempConvert](https://www.w3schools.com/xml/tempconvert.asmx) | SOAP 1.1 envelope, namespaces, faults | none |
| [PokeAPI](https://pokeapi.co) | Versioned routes (`/api/v2`), pagination by `next` links | none |
| [badssl.com](https://badssl.com) | Self-signed, untrusted-root and expired certificates | none |

## Lesson by lesson

| Lesson (local twin) | Live twin | Live target | What changed for the live version |
| --- | --- | --- | --- |
| `crudflow.CrudFlowTest` (TC1-TC4) | `crudflow.CrudFlowLiveTest` | Restful-Booker | The original flow targeted json-server on localhost and the offline dummy.restapiexample.com; the live twin keeps the ordered flow (`priority`, `dependsOnMethods`) on bookings |
| `basics.HttpVerbsTest` | `basics.HttpVerbsLiveTest` | JSONPlaceholder | OPTIONS answers with CORS headers instead of `Allow`; status line may be HTTP/2 |
| `payloads.PayloadStylesTest` | `payloads.PayloadStylesLiveTest` | JSONPlaceholder `POST /posts`, Postman Echo | Echo is `201` + `id: 101`; form posts say `charset=UTF-8` (Postman Echo answers Rest Assured's default ISO-8859-1 with 500) |
| `assertions.AssertionStylesTest` | `assertions.AssertionStylesLiveTest` | JSONPlaceholder users and todos | Root-array paths; the local-file JsonPath lesson has no API call and stays local |
| `advanced.AdvancedApiTest` | `advanced.AdvancedApiLiveTest` | JSONPlaceholder, httpbin, Postman Echo | Cookie set by a 302 (redirects off), API key shown by echo, generous response-time limit, schema `schemas/live/jsonplaceholder-user.json` |
| `advanced.OAuthAndProfilesTest` | `advanced.OAuthAndProfilesLiveTest` | Duende demo, PokeAPI | New `environments/live.properties` profile; versioning shown by PokeAPI's `/api/v2` links |
| `advanced.ExternalDataApiTest` | `advanced.ExternalDataApiLiveTest` | JSONPlaceholder | Data in `data/live-users.*` |
| `auth.DigestAuthTest` | `auth.DigestAuthLiveTest` | httpbin `/digest-auth` | httpbin takes its demo user and password from the address |
| `httpconfig.RedirectsAndCompressionTest` | `httpconfig.RedirectsAndCompressionLiveTest` | httpbin `/redirect`, `/redirect-to`, `/gzip`, `/get` | httpbin's `/redirect/n` ends at `/get`; its gzip echo says `gzipped: true` |
| `auth.OAuth2ClientCredentialsTest` | `auth.OAuth2ClientCredentialsLiveTest` | Duende demo | A wrong secret is `400 invalid_client` (RFC 6749 allows 400 or 401) |
| `datadriven.DataDrivenTest` | `datadriven.DataDrivenLiveTest` | JSONPlaceholder | Data in `testdata/live-users.json`, `.csv`, `.xlsx` |
| `designpatterns.AuthStrategyTest` | `designpatterns.AuthStrategyLiveTest` | Postman Echo, httpbin, Duende demo | The same strategy classes, real servers; token caching checked against real tokens |
| `designpatterns.ApiClientPatternTest` | `designpatterns.ApiClientPatternLiveTest` | JSONPlaceholder | New `framework.client.PostsApiClient` and `Post` record |
| `designpatterns.FluentRequestTest` | `designpatterns.FluentRequestLiveTest` | Postman Echo, httpbin | The echo shows the correlation id the filter added |
| `filters.CustomFiltersTest` | `filters.CustomFiltersLiveTest` | Duende demo, Postman Echo | A bad token gets a real 401; the filter fetches a real token and replays once |
| `resilience.ResiliencePatternsTest` | `resilience.ResiliencePatternsLiveTest` | PokeAPI, JSONPlaceholder | Pagination and ETag only (see "Local only" below) |
| `httpconfig.TimeoutsAndHttpsTest` | `httpconfig.TimeoutsAndHttpsLiveTest` | Postman Echo `/delay`, badssl.com | Real slow endpoint and real broken certificates; `relaxedHTTPSValidation()` stays local (badssl.com drops lenient clients at random). badssl.com also drops some strict handshakes before sending a certificate: those dropped connections are retried (self-signed, then untrusted-root), and the test passes only on a real PKIX/certificate rejection |
| `security.JwtTokenTest` | `security.JwtTokenLiveTest` | Duende demo | RS256 signature checked with the server's JWKS public key (`Jwt.hasValidRs256Signature`) |
| `files.FileTransferTest` | `files.FileTransferLiveTest` | httpbin, Postman Echo | PNG signature and checksum, text download, JSON + file multipart |
| `protocols.GraphQlTest` | `protocols.GraphQlLiveTest` | Countries GraphQL | Errors still arrive with HTTP 200; an unknown id is `null`, not an error |
| `protocols.SoapAndXmlTest` | `protocols.SoapAndXmlLiveTest` | W3Schools TempConvert, httpbin `/xml` | dataaccess.com and dneonline.com were tried first and dropped (they refuse GitHub runners / the JDK client); XSD `xsd/live/slideshow.xsd` |
| `contract.OpenApiContractTest` | `contract.OpenApiContractLiveTest` | JSONPlaceholder | Spec `openapi/jsonplaceholder.yaml`; drift shown by checking the real user against the learning API's schema |
| `reporting.AllureReportingTest` | `reporting.AllureReportingLiveTest` | JSONPlaceholder | Same labels and steps |
| `parallel.ParallelSafetyTest` | `parallel.ParallelSafetyLiveTest` | Postman Echo, JSONPlaceholder | Twelve small calls: a thread-safety check, never a load test |
| `features/friends.feature`, `features/users.feature` | `features/live/booking.feature`, `features/live/users.feature` | Restful-Booker, JSONPlaceholder | Tag `@live`; `ScenarioContext.usePublicApi` switches the target, new steps in `cucumber/LiveApiSteps` |
| (already live) | `live.PublicApiLiveTest` | JSONPlaceholder, Restful-Booker | Unchanged |

## Local only, on purpose

These lessons are about controlling the server, which no free public API lets you do on demand,
so they have no live twin:

| Class | Why it stays local |
| --- | --- |
| `mocking.WireMockStubbingTest` | The lesson is WireMock itself: stubs, request matching, injected faults and delays |
| `resilience.ResiliencePatternsTest` (async job, idempotency key, 429 + Retry-After) | Needs a server that changes its answer on cue |
| `designpatterns.ConfigManagerTest`, `quality.ArchitectureRulesTest` | No API call |
| `service.*`, `service.contract.*`, `generated.GeneratedNegativeTest` | Test this repository's own payments service (MockMvc, a real local server, Kafka, Testcontainers, Pact) |

## Rules the live twins follow

- Writes only on practice APIs that exist for it, and every Restful-Booker booking that is created is deleted again.
- No load: a handful of calls per test, never a loop against a public service.
- Generous timeouts and response-time limits: these are public services on the internet.
- No real secrets anywhere: only the demo logins above.
