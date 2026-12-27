# Rest Assured cheatsheet

One page of syntax for daily work and interview revision. Every pattern here runs somewhere in this repository; the last column says where. Static imports assumed: `io.restassured.RestAssured.*`, `org.hamcrest.Matchers.*`.

New to APIs? Read [start-here.md](start-here.md) first.

## The shape of every test

```java
given()                     // set up: where, headers, auth, body
.when()  .get("/path")      // send
.then()  .statusCode(200)   // check
         .body("field", equalTo("value"));
```

## Request set-up (`given()`)

| Need | Code | Seen in |
| --- | --- | --- |
| Base URL and port | `.baseUri("http://localhost").port(8080).basePath("/api")` | `basics/HttpVerbsTest` |
| Path parameter | `.get("/friends/{id}", "999")` or `.pathParam("id", "999")` | `basics/` |
| Query parameter | `.queryParam("page", 2)` | `advanced/AdvancedApiTest` |
| Header | `.header("X-Correlation-Id", "abc")` | `filters/` |
| Content type | `.contentType(ContentType.JSON)` | everywhere |
| Accept | `.accept(ContentType.JSON)` | `basics/` |
| Cookie | `.cookie("sessionId", "abc")` | `advanced/` |
| Form fields | `.formParam("user", "a").formParam("pass", "b")` | `payloads/PayloadStylesTest` |
| File upload | `.multiPart("file", new File("a.csv"))` | `files/FileTransferTest` |
| Basic auth | `.auth().preemptive().basic("user", "pass")` | `advanced/`, `framework/auth` |
| Bearer token | `.auth().oauth2(token)` or `.header("Authorization", "Bearer " + token)` | `auth/` |
| Reuse settings | `.spec(requestSpec)` | `framework/spec/SpecFactory` |
| Add a filter | `.filter(new CorrelationIdFilter())` | `filters/` |
| Log on failure only | `.log().ifValidationFails()` | `advanced/` |

## Request bodies, seven ways

```java
.body("{\"firstName\":\"Asha\"}")                                  // 1. raw string (quick, easy to break)
.body(Map.of("firstName", "Asha"))                                  // 2. Map
.body(new JSONObject().put("firstName", "Asha").toString())         // 3. org.json
.body(pojo)                                                         // 4. POJO with getters and setters
.body(FriendBuilder.aFriend().withFirstName("Asha").build())        // 5. Builder
.body(new File("src/test/resources/payloads/create-friend.json"))   // 6. external file
.body(new UserProfile("1", "Asha", address, List.of("tester")))     // 7. Java record
```

All seven are in `payloads/PayloadStylesTest` (plus form fields). In a framework, prefer records plus a builder or Object Mother.

## HTTP methods

```java
.get("/friends/999")
.post("/friends")                 // create        -> 201
.put("/friends/999")              // replace whole -> 200
.patch("/friends/999")            // change part   -> 200
.delete("/friends/999")           // remove        -> 200 or 204
.head("/friends/999")             // headers only, no body
.options("/friends")              // which methods are allowed
```

## Checking the response (`then()`)

| Check | Code |
| --- | --- |
| Status | `.statusCode(201)` |
| Status range | `.statusCode(both(greaterThanOrEqualTo(200)).and(lessThan(300)))` |
| Header | `.header("Location", startsWith("/api/payments/"))` |
| Content type | `.contentType(ContentType.JSON)` |
| One field | `.body("status", equalTo("AUTHORISED"))` |
| Nested field | `.body("address.city", equalTo("Chennai"))` |
| List item | `.body("roles[0]", equalTo("admin"))` |
| List contains | `.body("roles", hasItem("tester"))` |
| List size | `.body("data", hasSize(3))` |
| Field absent | `.body("$", not(hasKey("cardNumber")))` |
| Several at once | `.body("id", notNullValue(), "age", greaterThan(18))` |
| Response time | `.time(lessThan(2000L))` |
| JSON Schema | `.body(matchesJsonSchemaInClasspath("schemas/user.json"))` |
| XML | `.body("user.name", equalTo("Ada"))` (same syntax, XmlPath) |

## GPath queries on lists

```java
JsonPath json = response.jsonPath();
json.getList("data.findAll { it.active }.name");                   // every active user's name
json.getString("data.find { it.roles.contains('admin') }.name");   // the first admin
json.getList("data.findAll { it.age > 30 }.name");                 // filter by a value
json.getInt("data.age.sum()");                                     // add up a field
json.getString("data.max { it.age }.name");                        // name of the oldest user
```

The same expressions work inside `.body(...)`: `.body("data.findAll { it.active }.name", hasItem("Ada Lovelace"))`.

More in `assertions/AssertionStylesTest`.

## Getting values out (`extract()`)

```java
String id     = ...then().extract().path("id");
Response r    = ...then().extract().response();
int status    = r.statusCode();
String header = r.header("Location");
JsonPath json = r.jsonPath();          json.getString("firstName"); json.getList("roles");
Friend f      = r.as(Friend.class);                                      // whole body to a record
Page<UserSummary> page = r.as(new TypeRef<Page<UserSummary>>() {});      // generic types
```

## Specifications: write it once

```java
RequestSpecification spec = new RequestSpecBuilder()
        .setBaseUri(baseUrl).setContentType(ContentType.JSON)
        .addFilter(new CorrelationIdFilter()).build();
ResponseSpecification ok = new ResponseSpecBuilder()
        .expectStatusCode(200).expectContentType(ContentType.JSON).build();

given().spec(spec).get("/users").then().spec(ok);
```

## Filters (run around every request)

```java
public Response filter(FilterableRequestSpecification req, FilterableResponseSpecification res, FilterContext ctx) {
    req.header("X-Correlation-Id", UUID.randomUUID().toString()); // before
    Response response = ctx.next(req, res);                       // send
    return response;                                               // after
}
```

Uses: correlation ids, token refresh, header masking, Allure attachments. See `filters/`.

## Config: timeouts, HTTPS, masking logs

```java
.config(RestAssuredConfig.config().httpClient(HttpClientConfig.httpClientConfig()
        .connectTimeout(Duration.ofSeconds(2)).readTimeout(Duration.ofSeconds(5))))
.relaxedHTTPSValidation()          // local self-signed certificates only, never production
.config(RestAssuredConfig.config().logConfig(LogConfig.logConfig().blacklistHeader("Authorization")))
```

## TestNG essentials

| Annotation | Use |
| --- | --- |
| `@Test(description = "...")` | A test |
| `@Test(dataProvider = "users")` | Run once per data row |
| `@DataProvider(name = "users", parallel = true)` | Supplies rows (from JSON, CSV, Excel) |
| `@Test(groups = "live")` | Tag; exclude with `excludedGroups` |
| `@Test(dependsOnMethods = "create")` | Run after another test; skipped if it fails |
| `@Test(retryAnalyzer = RetryAnalyzer.class)` | Retry a known-flaky call |
| `@Test(threadPoolSize = 4, invocationCount = 12)` | Same test on several threads |
| `@BeforeClass` / `@AfterClass(alwaysRun = true)` | Start and stop a server per class |
| `@BeforeMethod` / `@AfterMethod` | Per test set-up and clean-up |

## Cucumber in one glance

```gherkin
Feature: Users
  Scenario Outline: Read a user
    Given the users API is running
    When I request user <id>
    Then the user name is "<name>"
    Examples:
      | id | name         |
      | 1  | Ada Lovelace |
```

```java
@When("I request user {int}")
public void requestUser(int id) { context.response = given().spec(context.spec).get("/users/{id}", id); }
```

Run: `./mvnw test -Dtest=CucumberRunner -Dcucumber.filter.tags="@smoke"`.

## Mocking with WireMock

```java
wireMock.stubFor(get(urlEqualTo("/rates"))
        .willReturn(okJson("{\"INR\":83.1}").withFixedDelay(200)));
wireMock.stubFor(get("/flaky").willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));
wireMock.verify(1, getRequestedFor(urlEqualTo("/rates")));
```

## Testing a Spring Boot service

```java
RestAssuredMockMvc.mockMvc(mockMvc);                          // controller, no server
RestAssuredMockMvc.given().body(json).post("/api/payments").then().statusCode(201);

@SpringBootTest(webEnvironment = RANDOM_PORT)  @LocalServerPort int port;   // real server
jdbc.queryForMap("select * from payments where id = ?", id);                // database check
KafkaTestUtils.getSingleRecord(consumer, "payments.created", Duration.ofSeconds(10)); // event
```

Pact, Testcontainers and the rest: [testing-a-real-service.md](testing-a-real-service.md).

## Async: poll, never sleep

```java
await().atMost(Duration.ofSeconds(5)).pollInterval(Duration.ofMillis(200))
       .until(() -> given().get("/jobs/1").path("status"), equalTo("DONE"));
```

## Reports and quality

```java
Allure.step("Create the payment", () -> given()...post("/api/payments"));
Allure.attachment("Request body", "application/json", json);
```

## Maven commands

| Goal | Command |
| --- | --- |
| Everything (default) | `./mvnw verify` |
| One class / one method | `./mvnw test -Dtest=HttpVerbsTest` / `-Dtest=HttpVerbsTest#patchIsAPartialUpdate` |
| One folder | `./mvnw test -Dtest='io/github/logeshlodi/apiframework/service/**/*'` |
| Live internet APIs | `./mvnw verify -Plive` |
| Postgres in Docker | `./mvnw verify -Pcontainers` |
| Parallel (4 threads) | `./mvnw verify -Pparallel` |
| Allure report | `./mvnw verify allure:report` |
| Vulnerable libraries | `./mvnw verify -Psecurity -DskipTests` |
| Other environment | `-Denv=qa` |

## Status codes to know cold

`200` OK, `201` Created, `204` No Content, `304` Not Modified, `400` Bad Request, `401` Unauthorized (not logged in), `403` Forbidden (logged in, not allowed), `404` Not Found, `405` Method Not Allowed, `409` Conflict, `415` Unsupported Media Type, `422` Unprocessable (valid but refused), `429` Too Many Requests, `500` Internal Server Error, `502` Bad Gateway, `503` Service Unavailable, `504` Gateway Timeout.

## Common mistakes

| Mistake | Fix |
| --- | --- |
| Checking only the status code | Also check the body, the headers and side effects |
| `Thread.sleep(5000)` | Awaitility with a time limit |
| Tests that need a fixed order | Each test creates its own data |
| Hard-coded URLs and secrets | Config files per environment, secrets from environment variables |
| Logging every request | `log().ifValidationFails()` and mask the `Authorization` header |
| Static fields in parallel runs | `ThreadLocal` (`framework/context/TestContext`) |
| Copy-pasted set-up in every test | A request specification or an API client |
