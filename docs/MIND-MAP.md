# Mind map and flows

The whole subject as pictures. Read the mind map to see how the topics fit together, then the flows to see what actually happens when a test runs. GitHub draws these diagrams directly; in an IDE, use a Mermaid preview plugin.

## 1. Mind map: everything in this repository

```mermaid
mindmap
  root((API testing<br/>with Rest Assured))
    HTTP basics
      Methods GET POST PUT PATCH DELETE
      Status codes 2xx 4xx 5xx
      Headers and cookies
      JSON and XML bodies
    Rest Assured
      given when then
      Request bodies seven ways
      JsonPath and GPath
      Hamcrest matchers
      Specifications
      Filters
      Logging and masking
    Test design
      Happy path
      Negative cases
      Boundaries
      Data-driven JSON CSV Excel
      Independent tests
    Authentication
      Basic
      Bearer token
      API key
      OAuth 2.0 client credentials
      JWT checks
    Contracts
      JSON Schema
      OpenAPI
      Pact consumer and provider
      Generated negative tests
    Real-world behaviour
      Pagination
      Async jobs with Awaitility
      Idempotency keys
      Rate limits and retries
      Timeouts and HTTPS
      Files GraphQL SOAP
    Framework design
      Config per environment
      API clients
      Builder and Object Mother
      Strategy and Factory
      Template Method base test
      Listeners
    Real service
      Spring Boot payments API
      MockMvc
      Database checks
      Kafka events
      Testcontainers Postgres
    Running like a team
      Allure reports
      Parallel runs ThreadLocal
      Checkstyle SpotBugs ArchUnit
      OWASP dependency scan
      GitHub Actions CI
    BDD
      Gherkin features
      Step definitions
      Scenario Outline
      Tags
```

## 2. What happens in one Rest Assured call

```mermaid
sequenceDiagram
    participant T as Your test
    participant RA as Rest Assured
    participant F as Filters<br/>(correlation id, token, Allure)
    participant API as API under test
    T->>RA: given().header(...).body(...)
    T->>RA: when().post("/api/payments")
    RA->>F: request passes through each filter
    F->>API: HTTP POST with headers and JSON body
    API-->>F: 201 Created + JSON body
    F-->>RA: response passes back through the filters
    RA-->>T: then().statusCode(201).body("status", equalTo("AUTHORISED"))
    Note over T,RA: Any failed check stops the test<br/>with expected vs actual
```

## 3. How to design the tests for one endpoint

```mermaid
flowchart TD
    A[Pick an endpoint<br/>POST /api/payments] --> B[Read the contract<br/>OpenAPI, business rules]
    B --> C[Happy path<br/>valid request returns 201]
    B --> D[Validation<br/>missing, null, wrong type,<br/>too short, bad pattern: 400]
    B --> E[Business rules<br/>Luhn fails, unsupported<br/>currency: 422]
    B --> F[Security<br/>no token: 401,<br/>card number never returned]
    B --> G[Reliability<br/>retry with the same<br/>idempotency key: no duplicate]
    C --> H[Check side effects<br/>database row, Kafka event]
    D --> I[Generate from the spec<br/>NegativeCaseGenerator]
    H --> J[Add to CI]
    I --> J
    E --> J
    F --> J
    G --> J
```

## 4. The test pyramid in this repository

Faster and cheaper at the bottom, closer to production at the top. Most tests belong low down.

```mermaid
flowchart BT
    U["Unit-level and contract checks<br/>JSON Schema, OpenAPI, ArchUnit, generated cases<br/>(milliseconds, hundreds of them)"]
    M["Component tests<br/>MockMvc, WireMock, local learning API<br/>(fast, no network)"]
    I["Integration tests<br/>real server + database, Kafka, Pact, Testcontainers<br/>(seconds)"]
    E["Live end-to-end<br/>public demo APIs, -Plive<br/>(slow, can be flaky, run on a schedule)"]
    U --> M --> I --> E
```

## 5. From git push to a green tick

```mermaid
flowchart LR
    P[git push or<br/>pull request] --> CI[GitHub Actions]
    CI --> L[Linux job]
    CI --> W[Windows job]
    CI --> D[Docker job<br/>Postgres tests]
    CI --> R[Dependency review]
    L --> V["./mvnw verify<br/>Checkstyle, tests, SpotBugs"]
    W --> V
    V --> A[Reports uploaded<br/>Allure, Surefire, Cucumber]
    D --> A
    A --> G{All green?}
    R --> G
    G -->|yes| M[Ready to merge]
    G -->|no| X[Read the report,<br/>fix, push again]
    S[Schedules] --> LS[Mondays: live API smoke]
    S --> DS[Mondays: OWASP dependency scan]
```

## 6. Your learning journey

```mermaid
journey
    title From zero to job-ready
    section Week 1 Foundations
      Run the project: 5: You
      First GET test: 5: You
      Bodies and assertions: 4: You
    section Week 2 Real projects
      Auth and tokens: 4: You
      Data-driven tests: 4: You
      Mocking with WireMock: 3: You
    section Week 3 Framework
      Cucumber BDD: 4: You
      Design patterns: 3: You
      Filters, async, contracts: 3: You
    section Week 4 Enterprise
      Test a real service: 3: You
      Kafka, Pact, Testcontainers: 2: You
      Reports and quality gates: 4: You
    section Revision
      Interview prep: 5: You
```

The numbers show how hard each step usually feels (5 is easy). The dips are normal: weeks 3 and 4 are where most people slow down, and where the job-ready skills are.

## Where each branch is taught

| Branch of the mind map | Modules | Guide |
| --- | --- | --- |
| HTTP basics, Rest Assured | 1 to 4 | [START-HERE.md](START-HERE.md), [CHEATSHEET.md](CHEATSHEET.md) |
| Test design, authentication, data-driven | 5 to 8 | [REST-ASSURED-LEARNING-GUIDE.md](REST-ASSURED-LEARNING-GUIDE.md) |
| BDD | 9 | [LEARNING-ROADMAP.md](LEARNING-ROADMAP.md) |
| Framework design | 10 | [DESIGN-PATTERNS.md](DESIGN-PATTERNS.md) |
| Real-world behaviour, contracts | 11 | [REST-ASSURED-IN-DEPTH.md](REST-ASSURED-IN-DEPTH.md) |
| Real service | 12 | [TESTING-A-REAL-SERVICE.md](TESTING-A-REAL-SERVICE.md) |
| Running like a team | 13 to 14 | [QUALITY-AND-REPORTING.md](QUALITY-AND-REPORTING.md) |
| All of it, as questions | 15 | [INTERVIEW-PREP.md](INTERVIEW-PREP.md) |
