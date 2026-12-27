# The complete learning and interview guide

One book that teaches API test automation with Rest Assured from the first idea to enterprise level.
Every example comes from this repository. For senior and lead interviews, continue with Book 2, the [Senior SDET interview guide](../senior-guide/README.md).

| Format | File |
| --- | --- |
| Word | [rest-assured-complete-learning-guide.docx](rest-assured-complete-learning-guide.docx) |
| PDF (57 pages) | [rest-assured-complete-learning-guide.pdf](rest-assured-complete-learning-guide.pdf) |

## What is inside

| Part | Topic | Source |
| --- | --- | --- |
| How to use | Map of the guide and how each topic is laid out | [00-front.md](source/00-front.md) |
| 1 | Foundations: APIs, HTTP methods, status codes, REST, JSON and XML, what to test | [01-foundations.md](source/01-foundations.md) |
| 2 | Java and OOP for automation engineers: the four pillars, SOLID, generics, collections, records | [02-java-oop.md](source/02-java-oop.md) |
| 3 | Rest Assured in full: requests, bodies, assertions, JsonPath, specs, filters, auth, schemas, WireMock | [03-rest-assured.md](source/03-rest-assured.md) |
| 4 | TestNG and Cucumber: annotations, data providers, groups, listeners, retry, parallel runs, BDD | [04-testng-cucumber.md](source/04-testng-cucumber.md) |
| 5 | Framework design: layers, patterns, config, secrets, test data, logging, reporting, anti-patterns | [05-framework.md](source/05-framework.md) |
| 6 | Test strategy: the pyramid, test design techniques, mocking, contracts, CI, flaky tests, metrics | [06-strategy.md](source/06-strategy.md) |
| 7 | Testing a real service: the Spring Boot payments service, database, Kafka, generated tests | [07-real-service.md](source/07-real-service.md) |
| 8 | Quality, reporting and CI/CD: Allure, quality gates, OWASP, the workflows | [08-quality-ci.md](source/08-quality-ci.md) |
| 9 | 30 real-time scenarios and how to answer them | [09-scenarios.md](source/09-scenarios.md) |
| 10 | 18 hard things to automate and how teams solve them | [10-hard-problems.md](source/10-hard-problems.md) |
| 11 | 120 interview questions with answers | [11-questions.md](source/11-questions.md) |
| 12 | 10 coding exercises with solutions | [12-exercises.md](source/12-exercises.md) |
| Appendix | Cheatsheet, Maven commands, repo map, glossary, 30-day plan | [13-appendix.md](source/13-appendix.md) |

The Markdown parts read well on GitHub, so you can also study straight from the `source` folder.

## Rebuilding the Word file and the PDF

Edit the parts in `source`, then run:

```bash
docs/complete-guide/build/build.sh
```

It needs pandoc, LibreOffice and python3. `ref-custom.docx` holds the fonts, colours and page layout.
