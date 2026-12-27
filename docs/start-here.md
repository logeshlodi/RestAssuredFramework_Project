# Start here: API testing from scratch

This page is for someone who has never tested an API. By the end you will have run the whole project, read your first test line by line, and know which page to open next. No experience with Rest Assured, TestNG or Maven is needed. A little Java helps; you can learn it alongside.

**Other pages for quick learning:** [cheatsheet.md](cheatsheet.md) (syntax on one page), [mind-map.md](mind-map.md) (the whole subject as pictures), [learning-roadmap.md](learning-roadmap.md) (15 modules with exercises).

---

## 1. The five ideas you need first

### What is an API?

An API is a way for one program to ask another program for something. A banking app asks the bank's server "what is my balance?"; the server answers with data. On the web, that conversation uses **HTTP**: the same protocol your browser uses, but the answer is data (usually JSON) instead of a web page.

### A request and a response

Every call is one **request** and one **response**.

```text
REQUEST                                    RESPONSE
POST /api/payments            ───────►     201 Created
Content-Type: application/json             Location: /api/payments/pay_1a2b
Idempotency-Key: order-1001                Content-Type: application/json

{ "merchantId": "M-1",                     { "id": "pay_1a2b",
  "amountMinor": 4999,                       "status": "AUTHORISED",
  "currency": "INR",                         "responseCode": "00",
  "cardNumber": "4111111111111111" }         "maskedPan": "411111******1111" }
```

| Part | Request | Response |
| --- | --- | --- |
| What to do | **Method**: GET (read), POST (create), PUT (replace), PATCH (change part), DELETE (remove) | **Status code**: did it work? |
| Where | **URL / path**: `/api/payments` | |
| Extra information | **Headers**: `Content-Type`, `Authorization` | **Headers**: `Location`, `Content-Type` |
| The data | **Body** (for POST, PUT, PATCH) | **Body** |

### Status codes in one minute

| Range | Means | Common ones |
| --- | --- | --- |
| 2xx | It worked | 200 OK, 201 Created, 204 No Content |
| 3xx | Look somewhere else | 304 Not Modified |
| 4xx | The **client** sent something wrong | 400 Bad Request, 401 not logged in, 403 not allowed, 404 Not Found, 409 Conflict, 422 valid but refused, 429 too many requests |
| 5xx | The **server** broke | 500 Internal Server Error, 503 Service Unavailable |

A 500 is always a bug worth reporting, even when the request was wrong. A good API answers a wrong request with a 4xx and a clear message.

### JSON

JSON is how most APIs send data: names and values, lists in `[ ]`, objects in `{ }`.

```json
{ "id": "999", "firstName": "Arshbir", "roles": ["admin", "tester"], "address": { "city": "Chennai" } }
```

To read a value you give its **path**: `firstName`, `roles[0]`, `address.city`. Rest Assured calls this **JsonPath** (or GPath).

### What does testing an API mean?

You send a request and check the response, automatically, every time code changes. A good API test checks four things:

1. **Status code:** 201, not 200 or 500.
2. **Body:** the right values (`status` is `AUTHORISED`), and the right shape (every field present and the right type).
3. **Headers:** `Content-Type`, `Location`, no secret leaked.
4. **Side effects:** the row in the database, the event on Kafka, the email sent.

And the unhappy paths: missing fields, wrong types, no login, duplicates, too many requests. Most real bugs live there.

---

## 2. Run the project (10 minutes)

1. Install **JDK 25** from [adoptium.net](https://adoptium.net/) and check: `java -version`.
2. Install **Git** and an IDE (IntelliJ IDEA Community is free and the easiest).
3. Get the code and run everything:

```bash
git clone https://github.com/logeshlodi/project-rest-assured-api-framework.git
cd project-rest-assured-api-framework
./mvnw verify          # Windows: mvnw.cmd verify
```

You do not need to install Maven: `mvnw` downloads the right version. The first run downloads libraries and takes a few minutes. The end of the output should say `BUILD SUCCESS` and roughly `Tests run: 169, Failures: 0`.

Nothing here needs the internet after the first download: every test starts its own small API on your machine. Stuck? See [setup-and-troubleshooting.md](setup-and-troubleshooting.md).

---

## 3. Your first test, line by line

Open `src/test/java/io/github/logeshlodi/apiframework/basics/HttpVerbsTest.java`. Here is its first test:

```java
@Test(description = "GET with given/when/then: the BDD-style Rest Assured DSL")
public void getWithGivenWhenThen() {
    given().baseUri(api.baseUrl()).accept(ContentType.JSON)   // 1. set up the request
    .when()
            .get("/friends/{id}", "999")                       // 2. send it
    .then()
            .statusCode(200)                                   // 3. check the response
            .contentType(ContentType.JSON)
            .body("firstName", equalTo("Arshbir"));
}
```

| Line | What it does |
| --- | --- |
| `@Test` | TestNG: "this method is a test". `description` is shown in reports. |
| `given()` | Start building a request. Everything up to `when()` is set-up. |
| `.baseUri(api.baseUrl())` | Which server. `api` is the small local API this class started. |
| `.accept(ContentType.JSON)` | Header `Accept: application/json`: "please answer in JSON". |
| `.when().get("/friends/{id}", "999")` | Send `GET /friends/999`. `{id}` is filled in safely. |
| `.then().statusCode(200)` | Fail the test unless the status is 200. |
| `.body("firstName", equalTo("Arshbir"))` | Read `firstName` from the JSON and compare it. |

Run only this class from a terminal:

```bash
./mvnw test -Dtest=HttpVerbsTest
```

Or click the green arrow next to the class in your IDE.

**Now break it on purpose.** Change `"Arshbir"` to `"Bob"` and run again. Read the failure: it tells you the path, what it expected and what it got. Learning to read failures is half of the job. Change it back.

---

## 4. How the project is put together

```mermaid
flowchart LR
    You[You run ./mvnw verify] --> M[Maven]
    M --> S[Surefire runs every test]
    S --> T[TestNG tests]
    S --> C[Cucumber scenarios]
    S --> J[JUnit 5 Pact tests]
    T --> L[Local learning API]
    T --> W[WireMock fake APIs]
    T --> P[Payments service<br/>Spring Boot]
    C --> L
    J --> P
    S --> R[Reports: Allure,<br/>Cucumber HTML]
```

| Folder | What lives there |
| --- | --- |
| `src/test/java/io/github/logeshlodi/apiframework/<module>/` | The tests, one folder per topic (`basics`, `payloads`, `auth` ...) |
| `src/test/java/io/github/logeshlodi/apiframework/support/LearningApiFixture.java` | The small local API most tests call |
| `src/test/java/io/github/logeshlodi/apiframework/framework/` | Reusable framework code: config, auth, API clients |
| `src/main/java/io/github/logeshlodi/apiframework/payments/` | A real Spring Boot payments service, tested in Module 12 |
| `src/test/resources/` | Test data (JSON, CSV, Excel), Cucumber features, schemas |
| `docs/` | Every guide, including this one |
| `pom.xml` | The list of libraries and how to build |

---

## 5. Learning path: from zero to job-ready

Do these in order. One module per sitting is a good pace. Each has a runnable class, an exercise and a "done when" check in [learning-roadmap.md](learning-roadmap.md).

```mermaid
flowchart TD
    A[Week 1: Foundations<br/>Modules 1-4<br/>CRUD, HTTP methods,<br/>request bodies, assertions] --> B[Week 2: Real projects<br/>Modules 5-8<br/>auth, data-driven,<br/>mocking, live APIs]
    B --> C[Week 3: Framework<br/>Modules 9-11<br/>Cucumber, design patterns,<br/>Rest Assured in depth]
    C --> D[Week 4: Enterprise<br/>Modules 12-13<br/>real service, Kafka, Pact,<br/>reports, quality gates]
    D --> E[Revision<br/>Modules 14-15<br/>CI/CD and interview prep]
```

| Week | You will be able to | Read alongside |
| --- | --- | --- |
| 1 | Send any request and check any response | [cheatsheet.md](cheatsheet.md) |
| 2 | Log in with tokens, drive tests from files, fake an API | [rest-assured-learning-guide.md](rest-assured-learning-guide.md) |
| 3 | Build a framework other people can use | [design-patterns.md](design-patterns.md), [rest-assured-in-depth.md](rest-assured-in-depth.md) |
| 4 | Test a real service with its database, events and consumers, and run it like a team | [testing-a-real-service.md](testing-a-real-service.md), [quality-and-reporting.md](quality-and-reporting.md) |
| After | Explain all of it in an interview | [interview-prep.md](interview-prep.md) |

---

## 6. Habits that make you good at this

- **Run, then break.** After every new test, break one expectation and read the failure.
- **One reason to fail.** A test should check one behaviour, so a red test tells you exactly what broke.
- **Tests do not depend on each other.** Each test creates its own data. Order should not matter.
- **Never wait with `Thread.sleep`.** Poll for the condition with a time limit (Module 11, Awaitility).
- **No secrets in code.** Read tokens and passwords from environment variables.
- **Check the unhappy path.** Missing field, wrong type, no auth, duplicate request: that is where bugs hide.
- **Check what the user cannot see.** The database row, the event, the log line with a card number that should not be there.

---

## 7. Words you will meet

| Word | Plain meaning |
| --- | --- |
| Endpoint | One URL plus method, like `POST /api/payments` |
| Payload | The body of a request or response |
| Assertion | A check that fails the test when it is false |
| Matcher | A readable check from Hamcrest: `equalTo`, `hasItem`, `greaterThan` |
| Specification | Shared request settings (base URL, headers, auth) reused by many tests |
| Filter | Code that runs around every request: logging, adding a token, reporting |
| POJO / record | A Java class that mirrors a JSON body, so you work with objects, not strings |
| Serialize / deserialize | Java object to JSON, and JSON back to a Java object |
| Mock / stub | A fake API that answers the way you tell it (WireMock) |
| Idempotent | Doing it twice has the same effect as once (GET, PUT, DELETE) |
| Idempotency key | A header that makes a POST safe to retry: the server returns the first result again |
| Contract | The agreement on what requests and responses look like (OpenAPI, JSON Schema, Pact) |
| Flaky test | A test that sometimes passes and sometimes fails with no code change |
| CI | A server that builds and tests every change automatically (GitHub Actions here) |

---

## What next

Open [learning-roadmap.md](learning-roadmap.md), start at Module 1, and keep [cheatsheet.md](cheatsheet.md) open in a second tab.
