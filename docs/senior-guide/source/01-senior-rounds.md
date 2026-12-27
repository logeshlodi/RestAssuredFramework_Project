# Part 1. Senior and lead rounds

## What changes at senior level

A mid-level interview asks *can you automate this?* A senior or lead interview asks *should we automate this, how much, who does it, and how will we know it worked?* Three habits make an answer sound senior:

1. **Start from risk and the business**, not from tools. "The checkout flow loses money when it breaks, so it gets contract tests and a live smoke test. The admin reports page gets one happy path."
2. **Name the trade-off.** Every choice costs something: speed, money, people, maintenance. Say what you give up.
3. **Close with how you would measure it.** "I'd know it worked when escaped defects drop and the pipeline stays under 15 minutes."

A simple frame for any open question is **Context, Options, Decision, Measure (COD-M)**: what is the situation, what are two or three ways, which one you pick and why, and what number tells you it worked.

## Designing a test strategy for a whole programme

**The question:** "You join a company with 50 microservices, little automation and weekly releases that often break. What do you do in your first 90 days?"

**A worked answer**

*Days 1 to 30: learn and stop the bleeding.*

- Map the services: who owns each, how they talk (REST, events), which ones carry revenue or customer data. A one-page dependency map.
- Read the last 3 months of incidents and escaped defects. Group them by cause: contract break, data, config, performance, missing tests. This tells you where tests pay off first.
- Add a smoke suite for the 5 most critical user journeys, running after every deploy. Small, fast, owned.

*Days 31 to 60: build the foundation.*

- Agree a test pyramid per service type: unit tests owned by developers, component tests with mocks (WireMock) per service, consumer-driven contract tests (Pact) between services, a thin end-to-end layer for journeys.
- One shared framework, as a library (like the repo's `framework` package): config, auth strategies, specs, reporting, test data builders. Teams add their own API clients on top.
- Put tests in the pipeline with clear gates: unit and component on every pull request, contracts before deploy, smoke after deploy, full regression nightly.

*Days 61 to 90: scale and measure.*

- Coach two or three teams to own their tests; pair with them on the first ones.
- Dashboards: pass rate, flaky rate, suite time, escaped defects per release.
- Write the strategy down in four pages: scope, levels, environments, data, tools, ownership, quality gates, metrics.

**Measure:** escaped defects per release, change failure rate, mean time to detect, pipeline duration.

**Trade-off to name:** contract tests need developer buy-in and a Pact broker; if that is not possible yet, start with schema validation against the OpenAPI spec (`contract/OpenApiContractTest`) and move to Pact later.

## What goes in a test strategy document

| Section | What to write |
| --- | --- |
| Scope and risks | What is in and out; the top risks ranked by impact and likelihood |
| Test levels | Unit, component, contract, integration, end-to-end, non-functional, and who owns each |
| Environments | Which tests run where; what is mocked; how environments are created and reset |
| Test data | How data is created, isolated, masked and cleaned up |
| Tools and framework | The stack and why; how teams extend it |
| Quality gates | What blocks a merge, a deploy, a release |
| Defect process | Severity rules, triage, who fixes flaky tests |
| Metrics and reporting | What you report, to whom, how often |
| Entry and exit criteria | When testing starts and when the release is ready |

## Framework architecture decisions

Interviewers ask "why did you design it that way?" more than "what did you build?". Know the reasons behind each layer of the repo's framework:

| Decision | Choice in the repo | Why | What you give up |
| --- | --- | --- | --- |
| Language | Java with Rest Assured | Same language as the services; strong typing; large talent pool | More code than a JavaScript tool |
| Structure | Layers: config, auth, client, spec, test | Tests read like business steps; a URL change touches one class | More classes to learn at first |
| Auth | Strategy pattern (`framework/auth`) | New auth types without touching tests | Small indirection |
| Data | Builders and Object Mother (`FriendMother`) | Readable, unique data per test | Builders need upkeep when models change |
| Config | `ConfigManager` with environment files and overrides | One suite, many environments | Must keep secrets out of files |
| Parallel safety | `ThreadLocal` `TestContext`, ArchUnit rule against static state | Fast runs without random failures | Discipline needed in reviews |
| Reporting | Allure with request and response attached | Failures explain themselves | Report build step in CI |

**Build or buy?** Build when your needs are specific (domain rules, internal auth) and you have people to maintain it. Buy or adopt a standard tool when the problem is generic (reporting, mocking, contract testing). Never build your own reporting or mocking server.

**Monorepo or separate test repo?** Tests next to the service code (same repository) get run and fixed by the people who change the code. A separate repo suits end-to-end journeys that cross many services. Most companies end up with both: component and contract tests in each service repo, a thin journey suite in its own repo.

## Estimating test work

A senior answer never says "two weeks" without showing the working. A simple method:

1. Break the feature into testable pieces: endpoints, rules, states, integrations.
2. Size each piece small, medium or large (for example half a day, one day, three days), including data setup and review.
3. Add framework work if something new is needed (a new auth type, a new mock).
4. Add 20 to 30 percent for unknowns, environment problems and bug retesting.
5. Say what would change the estimate: "This assumes the test environment has the new schema by Tuesday."

Also say what you would *not* test and why. That is the part managers remember.

## Metrics that managers care about

| Metric | What it tells you | Watch out for |
| --- | --- | --- |
| Escaped defects (found in production) | Whether testing catches what matters | Count by severity, not total |
| Change failure rate | How often a release causes an incident | Shared with development and operations |
| Mean time to detect | How fast you notice a break | Smoke tests after deploy cut this |
| Pipeline duration | Developer waiting time | Over 15 minutes and people stop running it |
| Flaky test rate | Trust in the suite | Above 2 percent and failures get ignored |
| Automation coverage of critical journeys | Whether the top risks are covered | Not "percent of test cases automated" |

**Avoid** vanity numbers: number of test cases, lines of test code, or 100 percent code coverage as a goal. Say: "I report a few numbers that drive decisions, with a trend, and one sentence on what we are doing about each."

## The release call (go or no-go)

**The question:** "It's release day. Two medium bugs are open and the product owner wants to ship. What do you do?"

**A worked answer:** "My job is to make the risk clear, not to own the decision alone. I'd check three things: who is affected and how badly, whether there is a workaround or a feature flag, and how fast we can roll back. Then I'd give the product owner a short written summary: 'Bug A affects 3 percent of users on Android when they edit their address; there is a workaround; fix ready Thursday. Bug B is cosmetic.' If both are acceptable with monitoring, we ship and I add a smoke check for each. If one could lose data or money, I recommend we hold, and I say so clearly."

## Shift left and shift right

- **Shift left:** testers join refinement, write acceptance criteria and test ideas before code exists, review the API contract (OpenAPI) before it is built, and pair with developers on component tests.
- **Shift right:** testing in production safely: smoke tests after deploy, synthetic monitoring of key journeys, feature flags, canary releases, and reading logs and dashboards after a release.
- A senior engineer does both: prevent bugs early, detect the rest fast.

## Leading people

**Mentoring.** Pair on real work, not slides. Review pull requests with questions ("what happens if this runs in parallel?") instead of orders. Give juniors a small part of the framework to own.

**Code review standards for tests.** One clear reason to fail per test; no fixed sleeps; unique data; no shared static state; assertion messages that explain the failure; no secrets; readable names (`rejectsMissingToken`, from `auth/OAuth2ClientCredentialsTest`).

**Disagreement with a developer.** Bring evidence (logs, a failing test, the requirement), agree on the expected behaviour first, then on the fix. If you still disagree, take it to the product owner as a question about behaviour, not about who is right.

**Saying no.** "I can't test all of it by Friday. I can cover the three highest-risk flows and give you a written list of what is not covered. Which would you like?"

**Getting developers to write tests.** Make it easy (a framework they can use in minutes, templates, examples), make it visible (coverage of critical journeys on the dashboard), and make it part of done (tests in the pull request, not later).

## Senior and lead questions with answers

1. **What makes a good test strategy?** It is driven by risk, owned by the whole team, cheap to run, fast to give feedback, and measured. It says what is *not* tested and why.
2. **How do you decide what to automate?** Automate what is repeated, stable, high-risk or slow by hand: regression of critical paths, data-heavy checks, contracts. Leave one-off checks, fast-changing UI and exploratory work to people.
3. **How do you handle a suite nobody trusts?** Stop the bleeding: quarantine known flaky tests with an owner and a date, fix the top causes (shared data, sleeps, environment), report the flaky rate weekly until it is under 2 percent.
4. **How do you scale automation across many teams?** A shared framework library, templates, examples, office hours, and teams owning their tests. A small platform team maintains the framework; feature teams write tests.
5. **Who should write API tests, testers or developers?** Both. Developers write unit and component tests; testers design the risk-based scenarios, build the framework and coach. The best teams pair.
6. **How do you test microservices that depend on each other?** Component tests with mocks for neighbours, contract tests between consumer and provider, and a thin end-to-end layer. Avoid needing every service running to test one.
7. **What is your approach to test environments?** As few shared environments as possible. Prefer short-lived environments or containers per pipeline (Testcontainers), mocks for third parties, and one stable staging for end-to-end.
8. **How do you manage test data at scale?** Create data through APIs per test, keep it unique, clean up or let environments expire. Masked production-like data only where needed, never real personal data.
9. **How do you keep the pipeline fast?** Run tests in parallel, push checks down the pyramid, split smoke from regression, cache dependencies, and remove slow end-to-end tests that duplicate lower-level ones.
10. **How do you choose a new tool?** Write down the problem, try two options on a real case for a week, compare on fit, learning curve, community, cost and lock-in, and decide with the team.
11. **How do you measure the value of automation?** Fewer escaped defects, faster releases, shorter feedback time, less manual regression. Not the number of scripts.
12. **What is a quality gate and which do you use?** An automatic rule that blocks progress: tests pass, no critical vulnerabilities, static analysis clean, contract verified. The repo runs Checkstyle, SpotBugs, ArchUnit and OWASP in `verify`.
13. **How do you test a feature with unclear requirements?** Write examples with the product owner (given, when, then), test the agreed examples, and explore the edges. Unclear requirements are a risk to raise early.
14. **How do you onboard a new tester?** A start-here page, a first small task in week one, a buddy, and a review of their first pull requests. The repo's `docs/start-here.md` is an example.
15. **How do you deal with a deadline you cannot meet?** Say so early, offer options with risks (reduce scope, add people, move the date), and put it in writing.
16. **What do you do when production breaks and tests were green?** Join the incident, then add the missing test, find why the gap existed (missing level, missing data, environment difference) and fix the process, without blame.
17. **How do you balance manual and automated testing?** Automation for regression and checks; people for exploration, usability and new features. A good ratio changes over the life of a feature.
18. **How do you review a framework someone else built?** Run it, read a failing report, check how a new test is added, look for shared state, hard-coded values and duplication, then propose changes in small steps.
19. **How do you migrate an old framework?** Strangler approach: new tests in the new structure, move old tests when you touch them, keep both running in CI until the old one is empty. The repo did this with the `crudflow/testcases` classes (TC1-TC4 in the course) kept as the original style beside the new framework.
20. **How do you report quality to senior management?** One page: a status (green, amber, red), three numbers with trends, top risks and what you are doing about them.
21. **What is the role of a QA lead in Agile?** Coach and enabler: makes quality the team's job, owns the strategy, removes blockers, keeps the pipeline healthy, and speaks up about risk.
22. **How do you handle a developer who ignores failing tests?** Make failures impossible to ignore (block the merge), make them easy to read (good reports), and fix flaky tests so a red build means something.
23. **What does "done" mean for a story?** Code reviewed, tests written and passing in the pipeline, acceptance criteria met, documentation updated, no open high-severity bugs.
24. **How do you prioritise test cases when time is short?** By risk: business impact times likelihood of failure. Critical paths and recent changes first.
25. **How do you test a third-party integration you cannot control?** Mock it for most tests, run a few contract or sandbox checks on a schedule, and add monitoring and timeouts for when it fails in production.
26. **How do you keep tests maintainable?** Layers, no duplication, page or client objects, builders for data, clear names, and deleting tests that no longer add value.
27. **What is your view on 100 percent automation?** It is not a goal. Some checks cost more to automate than they save, and exploration finds bugs that scripts cannot.
28. **How do you handle non-functional testing in a team?** Put performance and security checks in the definition of done for risky features, run a small load test in the pipeline and a bigger one before major releases.
29. **What would you change in your current team's process?** Have a real, specific answer: one problem, what you would do, how you would measure it.
30. **Why should we hire you as a lead?** Tie your experience to their problem: "You said releases break weekly. I've done this before: risk map, smoke suite, contracts, pipeline gates, and coaching teams to own their tests."
