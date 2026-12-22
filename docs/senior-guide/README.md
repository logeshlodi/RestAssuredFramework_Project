# Senior SDET Interview Guide (Book 2)

For interviews at senior, lead and architect level, where they assume you can already write a Rest Assured test.
Book 1, the [complete learning guide](../complete-guide/README.md), teaches the fundamentals.

| Format | File |
| --- | --- |
| Word | [Senior-SDET-Interview-Guide.docx](Senior-SDET-Interview-Guide.docx) |
| PDF (37 pages) | [Senior-SDET-Interview-Guide.pdf](Senior-SDET-Interview-Guide.pdf) |

## What is inside

| Part | Topic | Source |
| --- | --- | --- |
| How to use | Map of the guide and how to practise | [00-front.md](source/00-front.md) |
| 1 | Senior and lead rounds: strategy for a whole programme, framework architecture, estimating, metrics, release calls, leading people, 30 questions | [01-senior-rounds.md](source/01-senior-rounds.md) |
| 2 | Test automation design questions: 6 whiteboard problems with worked answers | [02-design-questions.md](source/02-design-questions.md) |
| 3 | Your own stories: STAR method, 12 story prompts, the 2-minute pitch, 20 behavioural questions | [03-stories.md](source/03-stories.md) |
| 4 | API performance testing: load models, percentiles, Gatling in Java, bottlenecks, 15 questions | [04-performance.md](source/04-performance.md) |
| 5 | API security testing: OWASP API Security Top 10 with a test for each, JWT, headers, tools, 15 questions | [05-security.md](source/05-security.md) |
| 6 | AI in API testing: where AI helps, prompt patterns, testing AI APIs, agents and MCP, 15 questions | [06-ai-testing.md](source/06-ai-testing.md) |
| 7 | The coding round: 12 Java problems with solutions, the 20-minute live API test | [07-coding-round.md](source/07-coding-round.md) |
| 8 | The last 30 days: study plan, mock interview script, interview-day checklist | [08-last-30-days.md](source/08-last-30-days.md) |

## Rebuilding the Word file and the PDF

Edit the parts in `source`, then run `docs/senior-guide/build/build.sh`. It uses the same layout files as Book 1, in `docs/complete-guide/build`.
