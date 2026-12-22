# Part 3. Your own stories

At ten years of experience, the behavioural round often decides the offer. Interviewers want proof that you have done the things you describe. Stories are that proof. This part gives you the method and the prompts; **the details must be yours**, because a made-up story falls apart at the second follow-up question.

## The STAR method

| Letter | What to say | Share of the answer |
| --- | --- | --- |
| **S**ituation | Where, when, what was at stake, in two sentences | 15 percent |
| **T**ask | What *you* were responsible for | 10 percent |
| **A**ction | What *you* did, step by step, with your reasons | 50 percent |
| **R**esult | The outcome with a number, and what you learned | 25 percent |

Rules that make STAR work:

- Say **"I"** for your actions, not "we". Interviewers are hiring you.
- Put a **number** in the result: minutes saved, defects caught, percent faster, releases unblocked.
- Keep it to **two minutes**. Stop and let them ask.
- End with **what you learned or would do differently**. It shows judgement.

## A worksheet for each story

Copy this for each of your stories and fill it in from memory:

```text
Title (3 words):
Company / project / year:
Situation (2 sentences):
My task:
Actions (3 to 5 steps, each with "because..."):
  1.
  2.
  3.
Result (with a number):
What I learned / would do differently:
Which questions this story answers:
```

## Twelve stories to prepare

Prepare these before any senior interview. One good story can answer several questions.

1. **A framework you built or rebuilt.** Why it was needed, the design choices, how teams adopted it, what it saved. *Answers:* "Tell me about your biggest achievement", "Describe a technical decision".
2. **A critical bug you caught before production.** How you found it (a test idea, exploratory session, log), how you convinced people it mattered. *Answers:* "Tell me about a time you added value".
3. **A bug that escaped to production.** What happened, how you helped fix it, what test or process you added. Own your part without blame. *Answers:* "Tell me about a failure".
4. **Disagreeing with a developer or manager.** The disagreement, the evidence you brought, how it ended. *Answers:* "Describe a conflict".
5. **Pushing back on a release.** The risk, how you explained it, the decision and the outcome. *Answers:* "When did you say no?"
6. **Cutting suite time or fixing flaky tests.** Before and after numbers. *Answers:* "Describe an improvement you led".
7. **Learning something new fast.** A new tool, language or domain, how you learned it, how fast you were productive. A move to a new UI tool or language fits here. *Answers:* "How do you learn?"
8. **Mentoring someone.** Who, what they struggled with, what you did, where they are now. *Answers:* "Tell me about leadership".
9. **A deadline under pressure.** What you cut, what you protected, how you communicated. *Answers:* "How do you handle pressure?"
10. **Introducing automation to a manual team.** Resistance, how you won people over, results. *Answers:* "Describe a change you drove".
11. **Working with a difficult stakeholder.** What made it hard and how you built trust. *Answers:* "Tell me about a difficult person".
12. **Using AI or a new idea to solve a testing problem.** What you tried, what worked, what did not. *Answers:* "How do you stay current?"

## A worked example (to show the shape only)

*Q: Tell me about a time you improved a test suite.*

**S:** "On my last project, the API regression suite took 55 minutes and failed randomly about one run in five, so developers had stopped waiting for it before merging."
**T:** "I owned the framework, so I took on making it fast and trusted again."
**A:** "First I measured: I tagged every failure for two weeks and found three causes, shared test accounts, fixed sleeps, and tests that depended on run order. I replaced shared accounts with data created per test through builders, replaced sleeps with polling with a time limit, and made each test set up its own state. Then I moved independent classes to parallel runs with a thread-local context, and added an architecture rule that fails the build if anyone adds shared static state."
**R:** "The suite dropped to 12 minutes and the flaky rate went from about 20 percent to under 2. Developers started running it on every pull request again. What I'd do earlier next time is publish the flaky rate weekly from day one, because once people saw the number, they helped."

Replace every detail with your own numbers. If you do not remember the exact figure, say "roughly" rather than invent one.

## The 2-minute "tell me about yourself"

Use four parts: **present, past, proof, future**.

```text
Present: "I'm a QA automation engineer with over ten years of experience,
          currently working on <domain / product> at <company>, where I
          <main responsibility>."
Past:    "Before that I <one or two earlier roles, each with one line on
          what you owned>."
Proof:   "Something I'm proud of: <one result with a number>."
Future:  "I'm now looking for a <senior SDET / lead> role where I can
          <what you want to do>, which is why this role interests me:
          <one thing from their job description>."
```

Keep the skills list short (three to five you want them to ask about). Practise it until it sounds like talking, not reading.

## Behavioural questions to practise

Map each to one of your twelve stories:

1. Tell me about yourself.
2. What is your biggest achievement in testing?
3. Tell me about a time you failed.
4. Describe a conflict with a team member and how you resolved it.
5. Tell me about a time you had to say no to a manager.
6. How do you handle tight deadlines?
7. Describe a time you influenced a decision without authority.
8. Tell me about a time you mentored someone.
9. How do you handle feedback you disagree with?
10. Describe a time you made a mistake in a test or framework.
11. Tell me about a process you improved.
12. How do you prioritise when everything is urgent?
13. Describe a time you had to learn a new technology quickly.
14. Tell me about a time a release went badly.
15. How do you build trust with developers?
16. Describe working with a remote or distributed team.
17. What do you do when requirements change late?
18. Why are you leaving your current role?
19. Where do you see yourself in three years?
20. Why do you want to work here?

## Questions to ask them

Always have three ready. Good ones show you think like a lead:

- "What does your test pyramid look like today, and what would you like it to look like?"
- "How long does your pipeline take, and how often is the main branch red?"
- "Who owns test automation: testers, developers, or both?"
- "What is the biggest quality problem you'd want this person to fix in the first six months?"
- "How do you measure success for this role?"
- "How are teams using AI in testing today?"

**Avoid** asking about salary or leave in the first technical round, unless they raise it.
