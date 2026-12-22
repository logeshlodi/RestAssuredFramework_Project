# Appendix

## A. Rest Assured cheatsheet

| Task | Code |
| ------ | ------------ |
| Request skeleton | `given().spec(spec).when().get("/path").then().statusCode(200)` |
| Path / query parameter | `.get("/users/{id}", 42)`, `.queryParam("page", 2)` |
| Header, cookie | `.header("X-Id", v)`, `.cookie("sessionId", v)` |
| JSON body from an object | `.contentType(ContentType.JSON).body(record)` |
| Form fields | `.formParam("username", "learner")` |
| File upload | `.multiPart("file", file, "text/csv")` |
| Basic / Bearer / API key | `.auth().preemptive().basic(u, p)` / `.auth().oauth2(t)` / `.header("X-API-Key", k)` |
| Field equals | `.body("status", equalTo("AUTHORISED"))` |
| List contains / size | `.body("roles", hasItem("tester"))`, `.body("data", hasSize(3))` |
| Field absent | `.body("$", not(hasKey("cardNumber")))` |
| Header check | `.header("Location", startsWith("/api/payments/"))` |
| Response time | `.time(lessThan(1000L))` |
| JSON Schema | `.body(matchesJsonSchemaInClasspath("schemas/user.json"))` |
| Extract a value | `.extract().path("id")` |
| Deserialize | `.extract().as(Friend.class)`, `as(new TypeRef<Page<UserSummary>>(){})` |
| GPath filter | `jsonPath().getList("data.findAll { it.active }.name")` |
| Log on failure | `.log().ifValidationFails()` |
| Mask a header in logs | `LogConfig.logConfig().blacklistHeader("Authorization")` |
| Timeouts | `HttpClientConfig.httpClientConfig().connectTimeout(Duration.ofSeconds(2)).readTimeout(Duration.ofSeconds(5))` |
| Self-signed HTTPS (tests only) | `.relaxedHTTPSValidation()` |
| MockMvc mode | `RestAssuredMockMvc.mockMvc(mockMvc)` |

## B. Maven commands for this repo

| Goal | Command |
| ------ | ------------ |
| Everything (default, offline) | `./mvnw verify` |
| One class | `./mvnw test -Dtest=HttpVerbsTest` |
| One method | `./mvnw test -Dtest=HttpVerbsTest#patchIsAPartialUpdate` |
| One folder | `./mvnw test -Dtest='Org/Testing/Service/**/*'` |
| Cucumber by tag | `./mvnw test -Dtest=RunCucumberTest -Dcucumber.filter.tags="@smoke"` |
| Live internet tests | `./mvnw verify -Plive` |
| PostgreSQL in Docker | `./mvnw verify -Pcontainers` |
| Parallel, 4 threads | `./mvnw verify -Pparallel` |
| Allure report | `./mvnw verify allure:report` or `allure:serve` |
| OWASP scan | `./mvnw verify -Psecurity -DskipTests` (set `NVD_API_KEY`) |
| Another environment | add `-Denv=qa` |

## C. Repo map: where each topic lives

| Topic | Folder (under src/test/java/Org/Testing) | Guide in the docs folder |
| --- | --- | --- |
| Original CRUD flow | `TestTrigger`, `TestCases`, `TestSteps` | REST-ASSURED-LEARNING-GUIDE |
| HTTP methods | `Basics` | START-HERE |
| Request bodies | `Payloads` | CHEATSHEET |
| Assertions, GPath | `Assertions` | CHEATSHEET |
| Specs, auth, cookies, XML, schema | `Advanced`, `Auth` | REST-ASSURED-LEARNING-GUIDE |
| Data-driven | `DataDriven` | LEARNING-ROADMAP |
| Mocking, retry | `Mocking`, `Support` | LEARNING-ROADMAP |
| Live APIs | `Live` | LEARNING-ROADMAP |
| Cucumber | `Cucumber`, `resources/features` | LEARNING-ROADMAP |
| Framework and patterns | `Framework`, `DesignPatterns` | DESIGN-PATTERNS |
| Filters, resilience, HTTPS, JWT, files, protocols, OpenAPI | `Filters`, `Resilience`, `HttpConfig`, `Security`, `Files`, `Protocols`, `Contract` | REST-ASSURED-IN-DEPTH |
| Real service, Kafka, Testcontainers, Pact | `Service`, `src/main/java/com/logesh/payments` | TESTING-A-REAL-SERVICE |
| Reporting, parallel, quality, generated tests | `Reporting`, `Parallel`, `Quality`, `Generated` | QUALITY-AND-REPORTING |

## D. Glossary

| Term | Meaning |
| ------ | ------------ |
| Assertion | A check that fails the test when false |
| BOM | Bill of materials: a Maven POM that pins versions of a library family |
| Contract | The agreed shape of requests and responses (OpenAPI, JSON Schema, Pact) |
| Correlation id | A unique id sent with a request to join logs across services |
| CVE / CVSS | A published vulnerability / its severity score (0 to 10) |
| Deserialize | Turn JSON or XML into a Java object |
| Flaky test | Passes and fails without a code change |
| Idempotency key | Header that makes a POST safe to retry |
| JsonPath / GPath | Path syntax for reading JSON / XML values |
| Matcher | Hamcrest object that describes an expectation (`equalTo`, `hasItem`) |
| Mock / stub | A fake dependency that answers as you configure |
| Pact broker | A server that stores contracts and verification results |
| POJO / record | Plain Java class / immutable data class that mirrors a body |
| Provider state | Set-up a provider performs before replaying a contract interaction |
| Serialize | Turn a Java object into JSON or XML |
| Specification | Reusable request or response settings in Rest Assured |
| ThreadLocal | Variable with one value per thread |
| Testcontainers | Library that runs throwaway Docker containers in tests |
| Tolerant reader | A client that ignores fields it does not need |

## E. A 30-day study plan

| Days | Focus | Done when |
| --- | --- | --- |
| 1 to 3 | Parts 1 and 2; run the repo; `Basics`, `Payloads` | You can send every method and five body styles from memory |
| 4 to 7 | Part 3 first half; `Assertions`, `Advanced`, `Auth` | You can write GPath queries and explain specs and filters |
| 8 to 10 | Part 4; `DataDriven`, `Mocking`, Cucumber | You can build a data-driven test and a feature file |
| 11 to 14 | Part 5; `Framework`, `DesignPatterns` | You can explain your framework in two minutes |
| 15 to 18 | Part 3 second half; `Filters`, `Resilience`, `Security`, `Protocols`, `Contract` | You can test async jobs, idempotency, JWT and SOAP |
| 19 to 22 | Part 7; `Service` | You can explain the six service tests and what each catches |
| 23 to 25 | Parts 6 and 8 | You can describe a test strategy and a CI pipeline |
| 26 to 28 | Parts 9 and 10 | You can answer any scenario in three beats |
| 29 to 30 | Parts 11 and 12 out loud | You answer 100 of 120 questions without notes |
