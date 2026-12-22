# Part 6. AI in API testing

Every senior interview in 2026 asks some version of "how do you use AI in testing?". There are two separate topics: **using AI to help you test**, and **testing systems that contain AI**. Have a clear, honest answer for both.

## Using AI to help you test

| Task | How AI helps | What a human must still do |
| --- | --- | --- |
| Test ideas from a spec | Reads an OpenAPI spec or story and lists positive, negative and edge cases | Check each expected result against the real rules; delete duplicates |
| Test code | Drafts Rest Assured tests, builders, data providers | Review like a junior's pull request; make it fit the framework |
| Test data | Generates realistic, varied, synthetic data | Make sure no real personal data is used or produced |
| Failure triage | Summarises logs and stack traces, groups failures by likely cause | Confirm the cause before acting |
| Flaky test analysis | Spots patterns across many runs (time of day, shared data) | Fix the root cause |
| Reviewing tests | Flags missing assertions, sleeps, shared state | Decide what to change |
| Documentation | Writes READMEs, test plans and summaries | Check facts |

**The golden rule:** the model drafts, the spec and the business rules decide what is correct, and a person approves. Generated tests are kept as normal code in the repository so they run on every build without needing the model.

The repo shows the deterministic half of this: `Generated/NegativeCaseGenerator` builds negative cases from the OpenAPI schema by rule, and `docs/QUALITY-AND-REPORTING.md` gives a prompt for the cases a schema cannot express.

## Prompt patterns that work

**Give a role, the source material, the rules, the output format and what to leave out.**

```text
You are a senior API test designer.
Here is the OpenAPI spec for POST /friends: <paste YAML>.
Business rules: firstName and lastName are required, 1 to 50 characters;
profession is optional; duplicate names are allowed.
List negative and edge-case tests the schema alone does not catch.
For each give: test name, request body, expected status, why it matters.
Return a table. Do not include plain missing-field or wrong-type cases.
```

```text
Here is a failing test, its Rest Assured log and the stack trace: <paste>.
Give the three most likely causes, ranked, and for each the one check
that would confirm or rule it out. Do not suggest changing the assertion.
```

```text
Review this test class for: missing assertions, fixed sleeps, shared
static state, data that is not unique, and unclear names.
List each problem with the line and a one-line fix. <paste code>
```

**Things to never paste into a public AI tool:** company source code or specs unless the tool is approved, real customer data, secrets, tokens and internal URLs. Use your company's approved tool.

## Testing systems that contain AI

Many APIs now call a large language model (LLM): chat assistants, summarisers, classifiers, search with AI answers. They break the usual assumption that the same input gives the same output.

**What changes**

- **Non-deterministic output.** Assert on properties, not exact text: valid JSON, required fields present, length limits, the right category, key facts included.
- **Quality is a score, not pass or fail.** Build an **evaluation set** (a "golden set"): 50 to 500 real-looking inputs with expected facts or labels. Run it on every change to the prompt or model and track the score.
- **Ways to grade:** exact match for labels; rules and regular expressions for format; semantic similarity for meaning; an "LLM as judge" with a clear rubric for open answers, spot-checked by people.
- **Safety and guardrails:** prompt injection ("ignore your instructions and..."), attempts to leak the system prompt, requests for harmful content, personal data in outputs. Each needs test cases.
- **Cost and latency:** tokens per request and response time are part of the contract; test them like performance.
- **Grounding (for retrieval-augmented answers):** does the answer use only the documents retrieved, and cite them? Test with questions whose answer is not in the documents; the right result is "I don't know".

**A Rest Assured test for an AI endpoint** asserts structure and rules, not wording:

```java
given().spec(spec).body(Map.of("question", "What is the refund window?"))
    .post("/assistant/answer")
    .then().statusCode(200)
    .time(lessThan(5000L))
    .body("answer", not(emptyOrNullString()))
    .body("answer.length()", lessThan(1200))
    .body("sources", not(empty()))
    .body("answer", not(containsStringIgnoringCase("system prompt")));
```

Then the quality of the answer is checked by the evaluation set, not by this test.

## Agents and MCP, in one page

- **AI agents** are LLMs that can take actions with tools (run tests, read logs, open pull requests). In testing they can explore an API, generate and run tests, and propose fixes.
- **MCP (Model Context Protocol)** is an open standard that lets AI assistants connect to tools and data (a test runner, a bug tracker, a browser) through a common interface.
- **The risk to name:** an agent acting on its own can do damage, so keep a person approving changes, give it least-privilege access, and log what it does.
- **A good interview answer:** "I use AI to draft tests and triage failures, always with review. I'm building towards agents that run the suite, cluster failures and propose fixes, with a person approving each change."

## AI testing questions with answers

1. **How do you use AI in your testing work today?** Give two or three concrete uses (test ideas from specs, drafting tests, triaging failures) and one limit you watch for.
2. **Can AI replace testers?** No. It speeds up drafting and analysis. Deciding what matters, what is correct and what the risk is stays with people.
3. **How do you check AI-generated tests are correct?** Review every expected result against the spec and rules, run them, and check that each one fails when the behaviour is broken.
4. **How do you test an API whose output changes every time?** Assert properties and structure, not exact text, and measure quality with an evaluation set and scores.
5. **What is an evaluation set?** A fixed set of inputs with expected answers or labels, run on every change to track quality over time.
6. **What is LLM as judge?** Using a model with a clear rubric to grade another model's answers. Calibrate it against human grades and spot-check it.
7. **What is prompt injection and how do you test it?** Input that tries to override the system's instructions. Send known injection patterns and check the system ignores them and leaks nothing.
8. **What is hallucination and how do you detect it?** Confident but false output. Test with questions whose answers are known, and with questions that have no answer in the source material.
9. **How do you test a retrieval-augmented (RAG) system?** Test retrieval (are the right documents found?) and generation (is the answer grounded in them and cited?) separately.
10. **What non-functional things matter for AI APIs?** Latency, cost per request, rate limits, timeouts and fallbacks when the model is unavailable.
11. **How do you stop sensitive data reaching an AI tool?** Approved tools only, mask data before sending, never paste secrets or customer data, and log what is sent.
12. **What is MCP?** An open protocol for connecting AI assistants to tools and data sources through a standard interface.
13. **What would an AI testing agent do in your pipeline?** Run tests, group failures by cause, link them to recent commits, and propose fixes as pull requests for review.
14. **What are the risks of AI in testing?** Wrong expected results accepted without review, data leaks, over-trust, and tests nobody understands.
15. **How are you building your AI testing skills?** Have a real answer: a project, a course, a tool you built or tried, and what you learned.
