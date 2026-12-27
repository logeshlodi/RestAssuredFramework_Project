# Setup, execution and troubleshooting

## 1. Install

| Tool | Version | Notes |
| --- | --- | --- |
| JDK | 25 (Temurin recommended) | Download from [adoptium.net](https://adoptium.net/). Set `JAVA_HOME`. |
| Maven | not needed | `./mvnw` (Linux/macOS/Git Bash) or `mvnw.cmd` (Windows) downloads Maven 3.10.3. |
| Git | any recent | |
| Node.js | optional | Only for running the CRUD flow against json-server. |
| Docker | optional | Only for the PostgreSQL Testcontainers tests: `./mvnw verify -Pcontainers` (Docker Desktop on Windows/macOS). |

Check:

```bash
java -version      # should say 25
./mvnw -version    # should say Apache Maven 3.10.3
```

## 2. Build and run

```bash
./mvnw clean verify                        # compile + all default tests + reports
./mvnw test -Dtest=AssertionStylesTest     # one class
./mvnw test -Dtest=WireMockStubbingTest#stubAndVerify   # one method
./mvnw test -Dtest=CucumberRunner -Dcucumber.filter.tags="@negative"
./mvnw verify -Plive                       # only tests that call real public APIs
```

`suites/all-modules.xml` is kept for running the original suite from the IDE ("Run as TestNG Suite"). Maven does not use it: since Surefire 3.6 the build runs TestNG through the JUnit Platform and picks classes by name (`*Test` plus `CrudFlowTest`).

## 3. IDE configuration

**IntelliJ IDEA**
1. File > Open > select `pom.xml` > Open as Project.
2. File > Project Structure > SDK: 25. Language level: 25.
3. Install the *Cucumber for Java* plugin to run `.feature` files and jump to step definitions.
4. Run a class with the gutter icon; right-click `suites/all-modules.xml` to run the original suite.

**Eclipse**
1. Install the TestNG plugin from the Eclipse Marketplace.
2. File > Import > Maven > Existing Maven Projects. Eclipse (m2e) creates `.classpath`, `.project` and `.settings` from `pom.xml`; they are no longer committed.
3. Window > Preferences > Java > Installed JREs: add JDK 25.
4. Right-click a class > Run As > TestNG Test.

**VS Code**
1. Accept the recommended extensions (Java Extension Pack, Cucumber, EditorConfig) from `.vscode/extensions.json`.
2. Open the folder; the Java extension imports `pom.xml`.
3. Use the Testing view to run classes or methods.

## 4. Docker (no local JDK needed)

```bash
docker run --rm -v "$PWD":/workspace -w /workspace maven:3.9-eclipse-temurin-25 mvn -B verify
```

On Windows PowerShell replace `"$PWD"` with `"${PWD}"`. This uses the official Maven image; no Dockerfile is needed for a test-only project. (This command was not run during the December 2026 modernization: Docker was not available in that environment.)

## 5. CI/CD

| Workflow | When | What |
| --- | --- | --- |
| API test suite (`ci.yml`) | push to main/feature/**, pull requests, manual | `./mvnw verify` on Ubuntu and Windows, plus `./mvnw verify -Pcontainers` (PostgreSQL in Docker) on Ubuntu; uploads reports |
| OWASP dependency scan (`dependency-scan.yml`) | Mondays 04:00 UTC, manual | `./mvnw verify -Psecurity -DskipTests`; add an `NVD_API_KEY` secret to make it fast |
| Live API smoke (`live-api-smoke.yml`) | Mondays 03:30 UTC, manual, PRs touching `src/test/` or `pom.xml` | `./mvnw verify -Plive`: every live twin against its public API (docs/live-api-examples.md) |
| Dependency review | pull requests | Flags vulnerable or risky new dependencies |
| Dependabot | weekly | Grouped Maven and GitHub Actions updates |

Jenkins or Azure DevOps: the same single command works: install JDK 25 on the agent, run `./mvnw -B verify`, and publish `target/surefire-reports/*.xml` with the JUnit report step.

## 6. Troubleshooting

| Symptom | Cause | Fix |
| --- | --- | --- |
| `RequireJavaVersion ... failed` | JDK older than 25 | Install JDK 25; check `JAVA_HOME` and `java -version`. |
| `release version 25 not supported` | IDE or Maven running on an older JDK | Point the IDE/Maven runner at JDK 25. |
| `./mvnw: Permission denied` | Execute bit lost (e.g. ZIP download) | `chmod +x mvnw` or `sh mvnw verify`. |
| `Tests run: 0` | Class name does not end in `Test` | Rename it, or add it to the Surefire `<includes>` in `pom.xml`. |
| Cucumber "Undefined step" | No matching step definition | Check the glue package `io.github.logeshlodi.apiframework.cucumber` and the exact step text. |
| `Connection refused` to localhost:3000 | `-Dapi.base.url` set but json-server not running | Start json-server or drop the property to use the local fixture. |
| Live tests fail / time out | Public API down, rate-limited or blocked by a proxy | Expected occasionally; the default build never depends on them. |
| `PKIX path building failed` | Corporate TLS inspection | Import the corporate CA into the JDK truststore or set `-Djavax.net.ssl.trustStore`. |
| `You have N Checkstyle violations` | A new rule-breaking line (unused import, `1l`, empty catch) | Fix the line shown; only suppress with `// CHECKSTYLE.OFF: Rule - reason`. |
| `BugInstance size is N` / SpotBugs fails | SpotBugs found a bug pattern | Read `target/spotbugsXml.xml`; fix it, or add a reasoned entry to `config/spotbugs/exclude.xml`. |
| `ArchitectureRulesTest` fails | A class depends on a layer it should not | The message names the class and line; move the dependency. |
| Dependency-Check is very slow or fails with `NVD Returned Status Code: 429` | No NVD API key, so the NVD rate-limits the download | Set `NVD_API_KEY` locally or as a repository secret, or slow down: `-DnvdApiDelay=12000`. |
| Tests fail only with `-Pparallel` | Shared state between test classes | Look for static fields and shared data; use `TestContext` and unique data. |
| `Could not find a valid Docker environment` | Docker not running, or `-Pcontainers` on a machine without Docker | Start Docker Desktop (or `dockerd`); the default build does not need Docker. |
| `Port ... already in use` in service tests | Something fixed a port | The service tests use random ports; check for a `server.port` you added. |
| Pact provider test fails after a consumer change | The committed contract is out of date | Copy `target/pacts/checkout-web-payments-service.json` to `src/test/resources/pacts/`. |
| `HTTP Status: 429` from repo.maven.apache.org | Maven Central is rate-limiting your machine or CI runner | `.mvn/maven.config` already retries 5 times with growing waits; if it still fails, run again later or use an internal mirror. |
| Maven cannot download | Proxy/firewall | Add your proxy or internal mirror to `~/.m2/settings.xml`. |
| One retry test shows as skipped | By design | The first failed attempt of `retryRecoversFromTransientFailure` is reported as skipped; the retry passes. |
| Git shows every line changed on Windows | Line-ending conversion | `.gitattributes` normalizes to LF; run `git add --renormalize .` once. |
