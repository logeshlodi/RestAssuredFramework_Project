# Part 4. API performance testing

Functional tests answer "does it work?". Performance tests answer "does it still work when 2,000 people use it at once, and for how long?". Senior roles expect you to plan these tests and read the results, even if a specialist runs them.

## Kinds of performance test

| Test | Load pattern | Question it answers |
| --- | --- | --- |
| Smoke (baseline) | 1 to 5 users for a minute | Does the script work? What is normal response time? |
| Load | Expected peak traffic for 30 to 60 minutes | Does it meet the targets at normal peak? |
| Stress | Increase until it breaks | Where is the limit and how does it fail? |
| Spike | Sudden jump (10x in seconds) | Does it survive a burst, and recover? |
| Soak (endurance) | Normal load for hours | Memory leaks, connection leaks, slow degradation |
| Capacity | Steps of load | How many users per server before targets are missed? |

## The numbers that matter

- **Response time percentiles.** p50 (median), p95, p99. The average hides the slow requests users feel. Targets are written as "p95 under 300 ms".
- **Throughput.** Requests per second (RPS) the system handles.
- **Error rate.** Percent of failed requests (5xx, timeouts, wrong body). A fast error is still a failure.
- **Concurrency.** Requests in progress at the same moment.
- **Resource use.** CPU, memory, database connections, thread pools, garbage collection on the server.

**Little's law** links them: `concurrency = throughput x response time`. At 200 RPS and 0.25 s per request, about 50 requests are in flight. Use it to check that your test can actually create the load you planned.

## Open and closed workload models

- **Closed model:** a fixed number of virtual users, each waits for a response before the next request. Good for systems with a fixed number of clients (a call centre app).
- **Open model:** new requests arrive at a set rate whatever happens. Matches public APIs and websites, where users do not wait for each other.
- A common mistake is testing a public API with a closed model: when the server slows down, the test slows down too and hides the problem.

## Where Rest Assured fits (and does not)

Rest Assured is a functional testing library. It is not built for load: one thread per request, no rate control, no percentile reports. Do not loop Rest Assured calls in threads and call it a load test. Use a load tool, and reuse from your framework what makes sense: endpoints, payload builders, test data and auth.

## Tool choice

| Tool | Language | Strengths | Watch out for |
| --- | --- | --- | --- |
| Gatling | Java, Scala, Kotlin, JavaScript | Code-based, efficient, good HTML reports, fits a Java team | Learning the DSL |
| JMeter | GUI, XML plans | Widely known, many plugins, protocol support | XML in Git is hard to review; heavier per user |
| k6 | JavaScript | Simple scripts, good for CI, thresholds built in | JavaScript, not Java |
| Locust | Python | Easy to write, distributed | Python team needed |

For a Java team using this repository, **Gatling with the Java DSL** is the natural choice. Gatling is not part of the repository today; the example below shows how a simulation would look against the same `/users` and `/friends` endpoints that `UsersApiClient` and `FriendsApiClient` call.

## A Gatling simulation in Java

```java
public class UsersApiSimulation extends Simulation {

  HttpProtocolBuilder http = HttpDsl.http
      .baseUrl(System.getProperty("baseUrl", "http://localhost:8080"))
      .acceptHeader("application/json")
      .contentTypeHeader("application/json");

  ScenarioBuilder browseAndCreate = scenario("Browse users and add a friend")
      .exec(HttpDsl.http("list users")
          .get("/users")
          .check(HttpDsl.status().is(200)))
      .pause(1, 3)
      .exec(HttpDsl.http("create friend")
          .post("/friends")
          .body(StringBody("{\"firstName\":\"load-#{randomUuid()}\","
              + "\"lastName\":\"user\",\"profession\":\"tester\"}"))
          .check(HttpDsl.status().is(201),
                 jsonPath("$.id").saveAs("friendId")))
      .exec(HttpDsl.http("get created friend")
          .get("/friends/#{friendId}")
          .check(HttpDsl.status().is(200)));

  {
    setUp(browseAndCreate.injectOpen(
            rampUsersPerSec(1).to(50).during(Duration.ofMinutes(2)),
            constantUsersPerSec(50).during(Duration.ofMinutes(10))))
        .protocols(http)
        .assertions(
            global().responseTime().percentile(95.0).lt(300),
            global().failedRequests().percent().lt(1.0));
  }
}
```

What to point out in an interview:

- **Open model** (`injectOpen`, users per second), a **ramp-up** before the steady state.
- **Checks** on every request, so a fast error page does not count as success.
- **Correlation**: the created `id` is saved and reused, like request chaining in Rest Assured.
- **Unique data** per virtual user, so the database is not testing one hot row.
- **Assertions** turn the run into pass or fail, so it can gate a pipeline.

Run it with the Gatling Maven plugin (`mvn gatling:test -DbaseUrl=...`) against a production-like environment, never against production without permission.

## Planning a load test

1. **Targets from the business**, not guesses: peak requests per minute from production logs or analytics, plus growth (for example 2x for a sale).
2. **Workload mix**: what percent of traffic is each endpoint (70 percent reads, 25 percent searches, 5 percent writes).
3. **Data**: enough unique users and records; caches warmed or cold, on purpose.
4. **Environment**: production-like size, or scale results carefully. Turn off rate limits only if you are testing the app behind them.
5. **Monitoring**: application metrics, database, logs and traces during the run. Without them you see that it is slow but not why.
6. **Pass criteria** agreed before the run: p95, p99, error rate, throughput.

## Reading results and finding bottlenecks

- **Response time rises while throughput stays flat**: something is saturated (thread pool, connection pool, CPU, a lock).
- **Errors start at a load level**: find the first component to fail (timeouts to the database, connection refused, 503 from a gateway).
- **Slow growth over hours**: a leak (memory, connections, file handles). Look at memory after garbage collection.
- **One endpoint slow, others fine**: a slow query or missing index; check the database's slow query log.
- **Results differ run to run**: noisy environment or shared resources; repeat runs and compare.

Always report: the scenario, load, duration, p95 and p99, error rate, throughput, the bottleneck found, and a recommendation.

## Performance in CI

- A short load test (5 minutes, modest load) on every merge to main, with assertions as a gate, catches big regressions early.
- Full load, stress and soak tests before major releases, in a dedicated environment.
- Compare against the last good run, not only fixed targets: a 30 percent slower p95 is worth a look even if it still passes.

## Performance questions with answers

1. **What is the difference between load and stress testing?** Load checks behaviour at expected peak; stress pushes beyond it to find the limit and how the system fails and recovers.
2. **Why p95 and not the average?** The average hides slow requests; p95 tells you what 1 in 20 users experiences, which is what complaints are about.
3. **What is throughput?** Completed requests per second.
4. **What is think time and why add it?** A pause between user actions. Without it, each virtual user is far busier than a real one and the load does not match reality.
5. **What is ramp-up?** Increasing load gradually so the system and its caches warm up, and so you can see at what level problems start.
6. **Open versus closed model?** Open sets the arrival rate; closed sets the number of users. Public APIs are open systems.
7. **How do you decide the target load?** From production data and business events, with a growth margin, agreed with the product owner.
8. **How do you correlate dynamic values?** Extract them from responses (ids, tokens) and reuse them in later requests, like `saveAs` in Gatling.
9. **The test shows high response times. What do you check first?** Whether the load generator itself is the bottleneck (CPU on the test machine), then server metrics, then database.
10. **What is a soak test for?** Finding leaks and slow degradation that only appear after hours.
11. **Can you load test with Rest Assured?** Not properly. It has no rate control or percentile reporting. Use Gatling, JMeter or k6 and reuse the framework's data and endpoints.
12. **How do you handle authentication in a load test?** Get tokens before the main phase (a feeder of pre-generated tokens or a login step per user), and avoid hammering the identity server unless that is what you test.
13. **What is a bottleneck?** The first resource that saturates and limits throughput: CPU, memory, pool size, a lock, a slow query, a downstream service.
14. **How do you put performance tests in a pipeline?** A short, stable test with assertions on p95 and error rate on each merge; trends stored; big tests on a schedule.
15. **What would you include in a performance test report?** Goal, scenario and mix, environment, load profile, results against targets, graphs, bottlenecks found, and recommendations.
