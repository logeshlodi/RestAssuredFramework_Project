# Part 3. Rest Assured in full

Rest Assured is a Java library for testing HTTP APIs with a readable, chainable syntax. This repo uses version 7.0.1, which sends requests with the JDK's built-in HTTP client.

## Set-up

`pom.xml` declares `io.rest-assured:rest-assured` (plus `json-schema-validator` and `spring-mock-mvc`) with test scope. Static imports keep tests short:

```java
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
```

## The given / when / then shape

```java
given().baseUri(api.baseUrl()).accept(ContentType.JSON)   // GIVEN: build the request
.when()
        .get("/friends/{id}", "999")                       // WHEN: send it
.then()
        .statusCode(200)                                   // THEN: check the response
        .contentType(ContentType.JSON)
        .body("firstName", equalTo("Arshbir"));
```

This reads like a BDD scenario. Every method before `when()` returns a `RequestSpecification`; after `then()` you have a `ValidatableResponse`. **Repo:** `Basics/HttpVerbsTest.getWithGivenWhenThen`.

**Extract instead of assert** when you need values for later steps:

```java
Response response = given().baseUri(api.baseUrl()).when().get("/friends/999");
assertEquals(response.getStatusCode(), 200);
assertEquals(response.jsonPath().getString("lastName"), "Singh");
long ms = response.getTime();
```

## Building the request

| Need | Code |
| ------ | ------------ |
| Base URI, port, base path | `.baseUri("http://localhost").port(8080).basePath("/api")` |
| Path parameter | `.get("/users/{id}", 42)` or `.pathParam("id", "42")` |
| Query parameters | `.queryParam("status", "active").queryParam("page", 2)` |
| Headers | `.header("X-Correlation-Id", id)`, `.headers(map)` |
| Content type and accept | `.contentType(ContentType.JSON).accept(ContentType.JSON)` |
| Cookies | `.cookie("sessionId", sessionId)` |
| Form fields | `.formParam("username", "learner")` |
| Multipart | `.multiPart("file", file, "text/csv")` |

**Repo:** `Advanced/AdvancedApiTest.validatesCookiesAndQueryParameters` reads a cookie from one call and sends it in the next; that is **request chaining**.

## Request bodies: seven ways

`Payloads/PayloadStylesTest.java` posts the same kind of body seven ways:

| # | Style | When to use |
| --- | --- | --- |
| 1 | Raw string / text block | Quick experiments, exact malformed JSON for negative tests |
| 2 | `Map<String, Object>` | Dynamic fields, small bodies |
| 3 | `org.json` `JSONObject` | Building JSON step by step |
| 4 | POJO with getters/setters | Classic course style, mutable |
| 5 | Builder on top of the POJO | Readable defaults plus overrides (`FriendBuilder.aFriend().withFirstName("Gowri").build()`) |
| 6 | Java record (nested) | Modern, immutable, recommended for frameworks |
| 7 | External file | Large or shared payloads (`src/test/resources/payloads/create-friend.json`) |

Plus form parameters for `application/x-www-form-urlencoded`.

**Serialization** (Java object to JSON) and **deserialization** (JSON to Java) are done by Jackson when it is on the classpath: `.body(record)` and `response.as(Friend.class)`.

## Checking the response

```java
.then()
    .statusCode(201)
    .header("Location", startsWith("/api/payments/pay_"))
    .contentType(ContentType.JSON)
    .body("status", equalTo("AUTHORISED"))
    .body("roles", hasItem("tester"))
    .body("data", hasSize(3))
    .body("$", not(hasKey("cardNumber")))   // the full card number must never come back
    .time(lessThan(2000L));
```

Hamcrest matchers you should know: `equalTo`, `not`, `nullValue`, `notNullValue`, `hasItem(s)`, `hasSize`, `hasKey`, `containsString`, `startsWith`, `greaterThan`, `lessThan`, `closeTo`, `everyItem`, `anyOf`, `allOf`, `containsInAnyOrder`.

### Three assertion styles (`Assertions/AssertionStylesTest.java`)

1. **Hamcrest inside `then()`**: fluent, stops at the first failure.
2. **Extract, then TestNG `Assert`**: when you need logic between steps.
3. **`SoftAssert`**: collects every failure and reports them together at `assertAll()`; good for checking many fields of one response.

## JsonPath and GPath

```java
JsonPath json = given().baseUri(api.baseUrl()).when().get("/users").jsonPath();

json.getList("data.findAll { it.active }.name");              // filter
json.getString("data.find { it.roles.contains('admin') }.name"); // first match
json.getInt("data.age.sum()");                                // aggregate
json.getString("data.max { it.age }.name");                   // max by field
json.getList("data.findAll { it.age > 30 }.name");            // condition
```

`JsonPath.from(file)` also parses local files (`testdata/lotto.json`). For XML the same syntax works on `XmlPath`, and `.@attr` reads attributes.

## Specifications: write set-up once

```java
public static RequestSpecification requestSpec(String baseUrl, AuthStrategy auth) {
    RequestSpecification spec = new RequestSpecBuilder()
            .setBaseUri(baseUrl)
            .setContentType(ContentType.JSON)
            .setAccept(ContentType.JSON)
            .addFilter(new CorrelationIdFilter())
            .build()
            .log().ifValidationFails();
    return auth.apply(spec);
}
```

A `ResponseSpecification` does the same for expectations (`SpecFactory.jsonOk()`). **Repo:** `Framework/spec/SpecFactory.java`.

## Filters

A filter wraps every request: it can change the request, call `ctx.next(...)` to send it, and inspect the response. This is the **Chain of Responsibility** pattern.

| Filter in the repo | What it does |
| ------ | ------------ |
| `Framework/filters/CorrelationIdFilter` | Adds `X-Correlation-Id` so one failing call can be traced through every service's logs |
| `Filters/TokenRefreshFilter` | On a 401, fetches a new token and replays the request once |
| `AllureRestAssured` (via `Framework/reporting/AllureRestAssuredSetup`) | Attaches each request and response to the Allure report |
| `RequestLoggingFilter`, `ResponseLoggingFilter` | Built-in logging |

The token refresh filter shows a subtle point: `ctx.next` can be called only once per chain, so the replay uses `ctx.send(request)` and a `replaying` flag stops an endless loop.

## Logging safely

- `.log().ifValidationFails()` prints only when a test fails, so green runs do not leak tokens.
- `.log().all()` for debugging only.
- Mask secrets: `LogConfig.logConfig().blacklistHeader("Authorization")` replaces the value with `[ BLACKLISTED ]` (`Filters/CustomFiltersTest`).

## Authentication

| Scheme | Rest Assured | Repo |
| --- | --- | --- |
| Basic | `.auth().preemptive().basic(user, pass)` | `Advanced/`, `Framework/auth/BasicAuth` |
| Bearer token | `.auth().oauth2(token)` or `Authorization: Bearer ...` header | `Framework/auth/BearerTokenAuth` |
| API key | `.header("X-API-Key", key)` | `Framework/auth/ApiKeyAuth` |
| OAuth 2.0 client credentials | POST to the token URL with `grant_type=client_credentials`, cache the token until shortly before `expires_in` | `Auth/OAuth2ClientCredentialsTest`, `Framework/auth/OAuth2ClientCredentialsAuth` |
| JWT | Decode header and claims (Base64URL), verify the HMAC signature, check `exp` | `Security/Jwt`, `Security/JwtTokenTest` |
| Session cookie | Read `Set-Cookie`, send `.cookie(...)` | `Advanced/` |

**Preemptive** Basic sends credentials on the first request; non-preemptive waits for a 401 challenge, which costs an extra round trip.

## Contracts: JSON Schema, XSD and OpenAPI

```java
.body(matchesJsonSchemaInClasspath("schemas/user.json"));
```

- `Advanced/AdvancedApiTest` validates a JSON Schema.
- `Protocols/SoapAndXmlTest` validates XML against `xsd/user.xsd`.
- `Contract/OpenApiContractTest` validates bodies against schemas inside `openapi/learning-api.yaml`, so the API documentation and the tests share one source of truth.

## Files

- **Upload:** `.multiPart("file", file)`; a JSON part and a file part together in `Files/FileTransferTest`.
- **Download:** `extract().asByteArray()`, then check `Content-Type`, the file name in `Content-Disposition`, and a SHA-256 checksum, so you prove the bytes are right, not just that something came back.

## XML, SOAP and GraphQL

- **SOAP:** POST an XML envelope with `Content-Type: text/xml` and a `SOAPAction` header; read the response with GPath, or with XPath plus declared namespaces when prefixes matter. Faults usually come with HTTP 500 and a `faultcode`/`faultstring`.
- **GraphQL:** one endpoint, POST `{"query": "...", "variables": {...}}`. Errors often arrive with **HTTP 200** and an `errors` array, so always assert `errors` is absent. **Repo:** `Protocols/GraphQlTest`.

## Configuration: timeouts and HTTPS

```java
RestAssuredConfig config = RestAssuredConfig.config()
        .httpClient(HttpClientConfig.httpClientConfig()
        .connectTimeout(Duration.ofSeconds(2))
        .readTimeout(Duration.ofMillis(300)));
```

- A read timeout shorter than the server delay fails fast instead of hanging the suite (`HttpConfig/TimeoutsAndHttpsTest`).
- HTTPS with a self-signed certificate is rejected by default. `relaxedHTTPSValidation()` trusts any certificate: test environments only, never production. Better: import the corporate CA into a truststore.

## Async, pagination, caching and rate limits (`Resilience/ResiliencePatternsTest`)

| Pattern | How the repo tests it |
| ------ | ------------ |
| Pagination | Follow `next` until null, with an upper bound so a looping server cannot hang the test |
| Async job | POST returns 202 plus `Location`; poll with Awaitility (`await().atMost(5s).pollInterval(100ms).until(...)`), never `Thread.sleep` |
| ETag / 304 | Send the `ETag` back as `If-None-Match`; expect 304 with an empty body |
| Idempotency key | Same `Idempotency-Key` twice: same payment id, `Idempotent-Replayed: true`, no duplicate |
| 429 rate limit | Read `Retry-After`, wait (capped), retry a limited number of times (`RetryAfterHandler`) |

## Mocking with WireMock (`Mocking/WireMockStubbingTest`)

```java
wireMock.stubFor(WireMock.get(urlEqualTo("/accounts/123"))
        .willReturn(okJson("{\"currency\":\"INR\",\"balance\":2500.75}")));
wireMock.stubFor(WireMock.get(urlEqualTo("/slow"))
        .willReturn(okJson("{}").withFixedDelay(300)));
wireMock.stubFor(WireMock.get(urlEqualTo("/broken"))
        .willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));
wireMock.verify(1, getRequestedFor(urlPathEqualTo("/accounts/123")));
```

Use mocks to test your client and framework against behaviour that is hard to trigger for real: errors, latency, dropped connections, flaky first calls. Mocks can drift from reality, so pair them with contract tests (Part 7) and a small live suite.

## Live public APIs (`Live/PublicApiLiveTest`)

Group `live`, run with `./mvnw verify -Plive` and on a weekly schedule. They call JSONPlaceholder and Restful-Booker. Kept out of pull-request CI because a free public service going down must not block a merge.
