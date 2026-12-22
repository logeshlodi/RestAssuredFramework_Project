# Part 8. Quality, reporting and CI/CD

## Allure reports

- `./mvnw verify` writes results to `target/allure-results`; `./mvnw allure:report` (or `allure:serve`) builds the HTML. CI builds it with `npx allure generate` and uploads the `allure-report` artifact.
- One listener for all engines: `allure-jupiter` brings the JUnit Platform listener, which reports TestNG and JUnit 5 tests once each; Cucumber scenarios come from the Cucumber Allure plugin. `allure-testng` is deliberately not used: `testng-engine` also runs TestNG during discovery, and that listener recorded every test three times.
- Every HTTP call is attached automatically: `AllureRestAssuredSetup` is a JUnit Platform `LauncherSessionListener` that adds the `AllureRestAssured` filter once.
- `Reporting/AllureReportingTest` shows `@Epic`, `@Feature`, `@Story`, `@Severity`, `@Owner`, `@Description`, `Allure.step(...)` and `Allure.attachment(...)`.

## Safe parallel runs

```java
public final class TestContext {
    private static final ThreadLocal<Map<String, Object>> VALUES =
            ThreadLocal.withInitial(HashMap::new);
    public static void put(String key, Object value) { VALUES.get().put(key, value); }
    public static <T> T get(String key) { return (T) VALUES.get().get(key); }
    // call clear() in @AfterMethod(alwaysRun = true)
    public static void clear() { VALUES.remove(); }
}
```

Rules: no static mutable fields; per-test state in `ThreadLocal`; always clear (pool threads are reused); thread-safe collections for shared results; unique data; random ports. `Parallel/ParallelSafetyTest` runs 12 invocations on 4 threads and proves each thread got its own correlation id back. `./mvnw verify -Pparallel` runs the whole suite on four threads.

## Quality gates in every build

| Tool | Looks at | Catches | Example from the repo |
| --- | --- | --- | --- |
| Checkstyle | Source text | Unused and star imports, `1l`, string `==`, empty catch, missing `default` | `config/checkstyle/checkstyle.xml` (small, real-bug rules) |
| SpotBugs | Bytecode | Null risks, mutable data leaking out, inconsistent locking | Fixed: records copy lists; synchronized fixture getter; null unboxing |
| ArchUnit | Class dependencies | Layer violations, naming rules, banned calls | Found the payments service layer depending on the web layer |

## OWASP Dependency-Check

Compares every library with the National Vulnerability Database and fails on CVSS 9 or higher. It runs weekly and on demand (`.github/workflows/dependency-scan.yml`), not on pull requests, because new CVEs appear without code changes. Without an API key the NVD answers 429 if asked too fast, so the job waits 12 seconds between pages (about 45 minutes for the first download); with an `NVD_API_KEY` secret it takes minutes. False positives go in `config/dependency-check/suppressions.xml`, each with a reason and an expiry date.

## GitHub Actions in this repo

| Workflow | When | What |
| --- | --- | --- |
| `ci.yml` | Push, pull request | `./mvnw verify` on Ubuntu and Windows; a separate Linux job for Postgres tests; Allure, Surefire, Cucumber, Checkstyle and SpotBugs reports as artifacts |
| `live-api-smoke.yml` | Mondays and on demand | Live public API tests |
| `dependency-scan.yml` | Mondays and on demand | OWASP scan |
| Dependency review | Pull requests | Flags risky new dependencies |
| Dependabot | Weekly | Grouped dependency update PRs |

Practices shown: a Maven wrapper so every machine uses the same Maven; caching dependencies; a concurrency group so a newer push cancels an older run; `if: always()` so reports upload even on failure; artifacts with retention; reports that cannot turn a green run red (`continue-on-error` on the report steps).

**Real CI failures fixed in this repo, and what they teach:**

- Maven Central answered 429 to a busy runner; the fix was to avoid a second Maven run and generate the report with the npm Allure CLI. Lesson: every network call in a pipeline is a failure point.
- The NVD rate-limited the keyless scan; the fix was to pace the requests. Lesson: read the vendor's rate limit and design for it.
- Surefire 3.6 dropped `suiteXmlFiles`; the fix was the JUnit Platform with `testng-engine`. Lesson: read release notes before upgrading plugins.
