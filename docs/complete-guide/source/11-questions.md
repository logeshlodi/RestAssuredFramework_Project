# Part 11. Interview question bank

Short answers you can say out loud. Expand with an example from the repo whenever you can; that is what makes an answer convincing.

## A. API and HTTP basics

1. **What is the difference between REST and SOAP?** REST is an architectural style using HTTP methods on resources, usually JSON; SOAP is a protocol with XML envelopes, WSDL contracts and its own fault format.
2. **PUT vs PATCH?** PUT replaces the whole resource and is idempotent; PATCH changes part of it and is not guaranteed idempotent.
3. **POST vs PUT?** POST creates or triggers an action (server picks the id); PUT replaces at a known URL.
4. **What does idempotent mean?** Repeating the request has the same effect as doing it once (GET, PUT, DELETE).
5. **401 vs 403?** 401: not authenticated. 403: authenticated but not allowed.
6. **400 vs 422?** 400: malformed or invalid shape. 422: well-formed but refused by a business rule.
7. **What is a 202?** Accepted for processing; result comes later, often via a `Location` to poll.
8. **What does 304 mean?** Not Modified: the client's cached copy (ETag or date) is still valid.
9. **What is `Content-Type` vs `Accept`?** What I am sending vs what I want back.
10. **What are query vs path parameters?** Path identifies a resource (`/users/42`); query filters or modifies (`?status=active`).
11. **What is CORS?** A browser rule; servers allow other origins with `Access-Control-*` headers. Not relevant to server-side API tests, but OPTIONS preflights are.
12. **What is statelessness?** Each request carries everything needed; the server keeps no client session between requests.
13. **What is an API gateway?** A front door that handles routing, auth, rate limits and logging for many services.
14. **What is HATEOAS?** Responses include links to related actions (for example `next` in pagination).
15. **How do you version APIs?** URL (`/v2/`), header, or media type; agree a deprecation policy.

## B. Rest Assured

16. **What is Rest Assured?** A Java DSL for testing HTTP APIs with given/when/then syntax, JSON/XML path assertions and serialization built in.
17. **Explain given/when/then.** Given builds the request, when sends it, then validates the response.
18. **How do you send a JSON body?** String, Map, org.json, POJO, builder, record or file; Jackson serializes objects (`Payloads/PayloadStylesTest`).
19. **How do you deserialize a response?** `response.as(Friend.class)`; for generics `as(new TypeRef<Page<UserSummary>>(){})`.
20. **What is JsonPath / GPath?** A path syntax to read JSON; GPath adds Groovy expressions like `findAll`, `find`, `sum`, `max`.
21. **How do you find all active users' names?** `jsonPath().getList("data.findAll { it.active }.name")`.
22. **RequestSpecification vs ResponseSpecification?** Shared request defaults vs shared expectations (`Framework/spec/SpecFactory`).
23. **What is a filter?** Code that wraps every request and response: logging, auth refresh, correlation ids, reporting.
24. **How do you log only on failure?** `.log().ifValidationFails()`.
25. **How do you hide a token in logs?** `LogConfig.logConfig().blacklistHeader("Authorization")`.
26. **How do you handle Basic auth?** `.auth().preemptive().basic(user, pass)`; preemptive avoids the 401 round trip.
27. **How do you handle OAuth 2.0?** Get a token from the token endpoint (client credentials), cache it until near expiry, send it as Bearer.
28. **How do you validate a JSON schema?** `.body(matchesJsonSchemaInClasspath("schemas/user.json"))`.
29. **How do you validate XML?** XmlPath/GPath assertions, XPath with namespaces, XSD validation.
30. **How do you upload a file?** `.multiPart("file", file, "text/csv")`.
31. **How do you verify a downloaded file?** Content type, `Content-Disposition`, size, SHA-256 checksum.
32. **How do you set timeouts?** `HttpClientConfig.httpClientConfig().connectTimeout(...).readTimeout(...)` in `RestAssuredConfig`.
33. **How do you test HTTPS with a self-signed certificate?** Use a truststore with the CA; `relaxedHTTPSValidation()` only in test environments.
34. **How do you extract a value for the next request?** `extract().path("id")` or `extract().response()`.
35. **How do you check response time?** `.time(lessThan(1000L))`.
36. **How do you test GraphQL?** POST `query` and `variables`; assert `data` and that `errors` is absent, since errors often come with 200.
37. **What is RestAssuredMockMvc?** Rest Assured syntax on Spring MockMvc: tests controllers without an HTTP server.
38. **How do you send cookies and read them?** `.cookie(name, value)`; `extract().cookie(name)`.
39. **Static `RestAssured.baseURI` vs per-request?** Static is global state, risky in parallel runs; prefer specs passed per request.
40. **What changed in Rest Assured 7?** It uses the JDK HTTP client, with `Duration`-based timeouts in `HttpClientConfig`.

## C. Java and OOP

41. **Four pillars of OOP with framework examples?** Encapsulation (`ConfigManager` private state), inheritance (`BaseApiClient`), polymorphism (`AuthStrategy` implementations), abstraction (`AuthStrategy` interface).
42. **Interface vs abstract class?** Interface defines a capability, multiple allowed, no instance state; abstract class shares code and state, single inheritance.
43. **Where did you use polymorphism?** Auth strategies chosen at runtime by a factory.
44. **Overloading vs overriding?** Same name different parameters (compile time) vs subclass replaces parent method (runtime).
45. **Why make a class final?** To prevent extension when behaviour must not change (`ConfigManager`, utility classes).
46. **What is a record?** An immutable data carrier with generated constructor, accessors, equals, hashCode and toString.
47. **How do you make an object immutable?** Final class, private final fields, no setters, defensive copies.
48. **What is type erasure, and how does Rest Assured work around it?** Generic types vanish at runtime; `TypeRef`'s anonymous subclass keeps the full type.
49. **What is the Singleton pattern, and how did you make it thread-safe?** One instance; the initialization-on-demand holder idiom gives lazy, thread-safe creation.
50. **Composition vs inheritance?** Has-a vs is-a; prefer composition to avoid deep, brittle hierarchies.
51. **What is dependency injection?** Passing dependencies in rather than creating them inside (`Clock` into the OAuth strategy, `ScenarioContext` into Cucumber steps).
52. **Checked vs unchecked exceptions?** Must be handled or declared vs not; wrap checked ones you cannot recover from.
53. **What is `Optional` for?** Making a missing value explicit (`ConfigManager.find`).
54. **HashMap vs LinkedHashMap vs TreeMap?** No order vs insertion order vs sorted.
55. **How does `HashMap` work?** Buckets by `hashCode`, `equals` to find the key, collisions become lists then trees.
56. **What is `ThreadLocal`?** A variable with one value per thread; used for per-test state in parallel runs.
57. **What is a functional interface?** One abstract method; lambdas implement it (`AuthStrategy`, `Supplier`).
58. **Streams example from your framework?** Mapping generated cases to data-provider rows: `CASES.stream().map(c -> new Object[]{c})`.
59. **SOLID in your framework?** Single responsibility (`SpecFactory`), open/closed (new `AuthStrategy`), Liskov (any strategy works), interface segregation (one-method interface), dependency inversion (clients depend on `RequestSpecification`).
60. **What design patterns did you use?** Singleton, Factory, Strategy, Builder, Object Mother, Template Method, Chain of Responsibility, Observer, Null Object, Facade, DI.

## D. TestNG, Cucumber and Maven

61. **TestNG annotation order?** BeforeSuite, BeforeTest, BeforeClass, BeforeMethod, Test, then the After methods in reverse.
62. **How do you run tests in parallel in TestNG?** `parallel="methods|classes|tests"` with `thread-count`, or `threadPoolSize` on a test; `@DataProvider(parallel = true)`.
63. **What is a DataProvider?** A method returning `Object[][]` rows; each row runs the test once.
64. **Groups vs dependencies?** Labels to include or exclude vs ordering where a failure skips dependants.
65. **How do you retry failed tests?** `IRetryAnalyzer`, applied per test or by a transformer; retry only transient failures.
66. **Hard vs soft assertions?** Stop at first failure vs collect all and report at `assertAll()`.
67. **What is a listener?** A hook on test events (`ITestListener`), used for logging and reporting.
68. **Cucumber Background vs Hooks?** Background is visible steps before each scenario; hooks are code before or after.
69. **Scenario Outline?** One scenario run once per Examples row.
70. **How do step classes share data?** Dependency injection (PicoContainer) of a scenario context object.
71. **How do you run by tag?** `-Dcucumber.filter.tags="@smoke and not @wip"`.
72. **What does Maven Surefire do?** Runs tests in the `test` phase; here on the JUnit Platform for TestNG, Cucumber and JUnit 5.
73. **What is the Maven wrapper?** `mvnw` downloads a fixed Maven version so every machine builds the same way.
74. **Maven lifecycle?** validate, compile, test, package, verify, install, deploy.
75. **How do you exclude live tests by default?** `<excludedGroups>` with a property, and a profile that switches it.

## E. Framework design and strategy

76. **Explain your framework in two minutes.** Use the script in Part 5.
77. **How do you handle multiple environments?** Per-environment config, selected by `-Denv`, overridden by system properties and environment variables.
78. **How do you manage test data?** Builders and Object Mothers, unique per test, created in set-up and cleaned up; files for data-driven cases.
79. **How do you keep tests independent?** Own data, no order, no shared static state, random ports.
80. **How do you decide what to automate?** Risk, frequency, stability and cost; critical business flows and regressions first.
81. **What is the test pyramid?** Many fast low-level tests, fewer integration tests, very few end-to-end tests.
82. **Mocks vs real services?** Mocks for speed, control and failure cases; real services in a smaller integration and live layer; contracts keep mocks honest.
83. **How do you test a third-party dependency?** Mock it for functional tests, contract-test the parts you use, run a scheduled check against the sandbox.
84. **How do you handle flaky tests?** Measure, find root cause, fix; quarantine with an owner only as a last resort.
85. **How do you report results?** Allure for people, Surefire XML for CI, Cucumber HTML for business readers.
86. **What do you put in a bug report for an API defect?** Request (method, URL, headers, body), response, expected vs actual, environment, correlation id, steps, impact.
87. **How do you test backward compatibility?** Contract tests per consumer, schema diffing, versioned endpoints, tolerant readers.
88. **How do you measure coverage for APIs?** Endpoints and rules covered, status codes covered, contract coverage; not just line coverage.
89. **Where do you run tests in CI?** Pull-request suite (fast, offline), main-branch suite with reports, scheduled live and security scans.
90. **How do you keep quality in the framework code?** Code review, Checkstyle, SpotBugs, ArchUnit rules, the same standards as production code.

## F. Advanced and service-level

91. **What is contract testing?** Verifying that a provider meets consumers' expectations; Pact records them, the provider replays them.
92. **Consumer vs provider test in Pact?** Consumer writes the contract against a mock; provider verifies it against the real service with provider states.
93. **What are provider states?** Set-up hooks (`@State`) that create the data an interaction needs.
94. **What is Testcontainers?** A library that starts throwaway Docker containers (databases, Kafka) for tests.
95. **Why not just use H2?** It differs from production databases in dialect, types and constraints.
96. **How do you test Kafka events?** Subscribe first, trigger, poll for one record with a timeout, assert key and payload.
97. **How do you test idempotency?** Same key twice: same response, one record; same key, different body: rejected.
98. **How do you test rate limiting?** Exceed the limit and expect 429 with `Retry-After`; check the client backs off.
99. **What is eventual consistency and how do you test it?** Data becomes consistent after a delay; poll for the end state with a timeout.
100. **How do you test authorisation thoroughly?** Role-by-endpoint matrix, cross-tenant access, id tampering.
101. **What is the OWASP API Top 10's number one risk?** Broken object-level authorisation: accessing others' objects by changing an id.
102. **How do you test JWT handling?** Decode claims, check `exp`, `iss`, `aud`, roles; verify the signature; tamper and expect rejection.
103. **How do you sign requests (HMAC) in Rest Assured?** A filter that computes the signature over the final request and adds the header.
104. **How do you test webhooks?** Point the callback at WireMock, trigger, poll `verify` for the call, check the signature.
105. **What is a correlation id and why add it?** A unique id per request so logs across services can be joined to one failure.
106. **What is mutation testing?** Changing code on purpose to see if tests fail; measures test strength (PIT for Java).
107. **How did generated tests find bugs in your service?** One rule broken per case found a 500 on a null card number and silent acceptance of wrong types and unknown fields.
108. **How do you use AI in test design safely?** Let it draft business edge cases from the spec and rules; a human decides expected results; keep the cases as code.
109. **What does ArchUnit check?** Dependencies between packages and classes, naming and banned calls, as unit tests.
110. **Why run the dependency scan on a schedule?** New CVEs are published for libraries you already use.

## G. Payments-domain questions (your edge)

111. **What does ISO 8583 field 39 hold?** The response code: `00` approved, `05` do not honour, `51` insufficient funds, `54` expired card, `91` issuer unavailable.
112. **How do you detect duplicate transactions?** STAN plus RRN, or an idempotency key; test retries and timeouts.
113. **What is a reversal and when is it sent?** It undoes an authorisation, often after a timeout; test timeout then reversal flows.
114. **What is the Luhn check?** A checksum on card numbers that catches typing mistakes; test valid, one-digit-off and swapped-digit numbers.
115. **How do you handle currency minor units?** Store integers in the smallest unit; respect zero-decimal (JPY) and three-decimal (KWD) currencies.
116. **What is PCI DSS's rule on card data in tests?** Never store or log the full PAN; use test cards; assert masking.
117. **How does ISO 20022 differ from ISO 8583?** XML (or JSON) rich messages for payments and transfers, vs compact bitmap-based card messages.
118. **How do you test a payment switch's routing?** Data-driven tests by BIN range, currency and channel, with mocked downstream issuers returning each response code.
119. **What are your negative cases for a card authorisation API?** Invalid Luhn, expired card, unsupported currency, amount zero or above limit, duplicate key, missing CVV where required, issuer timeout.
120. **How would you test settlement or end-of-day batches?** Freeze the clock, create transactions around the cut-off, run the batch, check totals and records, re-run for idempotency.
