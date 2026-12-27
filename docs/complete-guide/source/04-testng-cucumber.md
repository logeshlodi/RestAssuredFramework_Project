# Part 4. TestNG and Cucumber

## How tests run in this repo

Maven Surefire 3.7 runs everything on the **JUnit Platform**: TestNG through `testng-engine`, Cucumber through `cucumber-junit-platform-engine`, and JUnit 5 (Pact tests) natively. One command, one report folder. `suites/all-modules.xml` is kept for running suites from the IDE.

## TestNG annotations and their order

```text
@BeforeSuite -> @BeforeTest -> @BeforeClass -> @BeforeMethod -> @Test
@AfterMethod -> @AfterClass -> @AfterTest -> @AfterSuite
```

| Annotation | Typical use in the repo |
| ------ | ------------ |
| `@BeforeClass` / `@AfterClass(alwaysRun = true)` | Start and stop `LearningApiFixture` or WireMock once per class |
| `@BeforeMethod` / `@AfterMethod(alwaysRun = true)` | Per-test clean-up, `TestContext.clear()` in `ParallelSafetyTest` |
| `@Test(description = "...")` | Every test; the description reads like a requirement |
| `@Test(dependsOnMethods = ...)` | The original CRUD order in `crudflow/CrudFlowTest` |
| `@Test(groups = "live")` | Opt-in internet tests, excluded by default |
| `@Test(retryAnalyzer = RetryAnalyzer.class)` | One known-flaky call in `WireMockStubbingTest` |
| `@Test(threadPoolSize = 4, invocationCount = 12)` | Concurrency check in `ParallelSafetyTest` |
| `@Listeners(ApiTestListener.class)` | Logs START/PASS/FAIL/SKIP with timings (`BaseApiTest`) |

`alwaysRun = true` on teardown matters: without it, a failed set-up skips the teardown and leaves servers or data behind.

## Data-driven testing (`datadriven/DataDrivenTest.java`)

```java
@DataProvider(name = "usersFromCsv", parallel = true)
public Object[][] usersFromCsv() throws IOException {
    return TestDataReaders.fromCsv("/testdata/users.csv");
}

@Test(dataProvider = "usersFromCsv", description = "Rows from a CSV file (run in parallel)")
public void userNameFromCsv(String userId, String expectedName) {
    verifyUser(userId, expectedName);   // GET /users/{id}, then check "name"
}
```

The same test runs from JSON, CSV and Excel (Apache POI). Each row appears as its own result in reports. Keep data next to the test (`src/test/resources/testdata`), never in a shared spreadsheet on someone's desktop.

## Groups, priority and dependencies

- **Groups** label tests (`smoke`, `regression`, `live`, `containers`). Maven excludes `live,containers` by default through `<excludedGroups>`.
- **Priority** orders tests inside a class; prefer independence instead.
- **Dependencies** (`dependsOnMethods`) skip dependants when the parent fails, which beats ten cascading failures. Use sparingly: independent tests can run in parallel and in any order.

## Listeners

`ITestListener` (`framework/listeners/ApiTestListener`) is the **Observer** pattern: TestNG notifies it of every test event. Use listeners for logging, screenshots in UI suites, pushing results to a dashboard, or tagging failures. Other hooks: `ISuiteListener`, `IInvokedMethodListener`, `IRetryAnalyzer`, `IAnnotationTransformer` (e.g. apply a retry analyzer to every test).

## Retry: when and when not

`support/RetryAnalyzer` retries a test at most twice and logs why. The first failed attempt shows as **skipped**. Rules:

- Retry only failures you understand to be transient (a 503 from a shared environment).
- Never retry assertion failures on business logic; that hides real bugs.
- Track retried tests: a test that needs retries every week is a defect in the test or the environment.

## Parallel execution

TestNG can run `methods`, `classes`, `tests` or `instances` in parallel. This repo runs classes in parallel with `./mvnw verify -Pparallel` (four threads). Each class starts its own local API on a random port, and per-test state lives in a `ThreadLocal` (Part 8).

## Assertions: hard and soft

- `Assert.assertEquals(actual, expected, message)`: stops at the first failure. Note TestNG's argument order is actual first.
- `SoftAssert`: `soft.assertEquals(...)` many times, then `soft.assertAll()`. Forgetting `assertAll()` makes the test always pass, a classic bug.

## Cucumber BDD

```gherkin
@api
Feature: Users API
  Background:
    Given the users API is available

  Scenario Outline: Look up a user by id
    When I request user "<id>"
    Then the response status is 200
    And the response field "name" equals "<name>"
    Examples:
      | id | name           |
      | 1  | Ada Lovelace   |
      | 42 | Interview User |

  @negative
  Scenario: Unknown route returns 404
    When I request the path "/does-not-exist"
    Then the response status is 404
```

| Concept | In the repo |
| ------ | ------------ |
| Feature files | `src/test/resources/features/friends.feature`, `users.feature` |
| Step definitions split by domain | `cucumber/FriendsSteps`, `UsersSteps`, `CommonSteps` |
| Shared state between step classes | `cucumber/ScenarioContext`, injected by PicoContainer (dependency injection; a new instance per scenario) |
| Hooks | `cucumber/LocalApiHooks` (`@BeforeAll` / `@AfterAll` start and stop the local API once for all scenarios) |
| Runner | `cucumber/CucumberRunner` (`@Suite`, `@SelectPackages("features")`) |
| Tags | `./mvnw test -Dtest=CucumberRunner -Dcucumber.filter.tags="@negative"` |
| Reports | `target/cucumber-report.html`, `.json`, and Allure |

**When BDD helps:** business people read or write the scenarios, and the feature files become living documentation. **When it is overhead:** only engineers read them; then plain TestNG tests are simpler and faster to change.

**Good Gherkin:** describe behaviour, not clicks or JSON; one behaviour per scenario; keep steps reusable with parameters (`{string}`, `{int}`); avoid long chains of `And`.
