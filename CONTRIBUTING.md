# Contributing

This is a personal learning repository, but issues and pull requests are welcome.

## Workflow

1. Create a branch: `git switch -c feature/short-description`.
2. Make the change and run `./mvnw verify`.
3. Open a pull request into `master`; the template lists the checks. CI must pass on Linux and Windows.

## Adding a learning example

- Put it in the package for its module (see the folder structure in the README), in a class ending with `Test`.
- Use `LearningApiFixture` or WireMock so it runs offline. If it must call a real public API, put it in `Live/` with `groups = "live"`.
- Add a one-line `description` to each `@Test` and a short Javadoc explaining *why* the technique is used.
- Mention the new topic in `docs/REST-ASSURED-LEARNING-GUIDE.md` and, if useful, add questions to `docs/INTERVIEW-PREP.md`.

## Style

- Java naming conventions (lowerCamelCase methods and fields), 4-space indentation (`.editorconfig`).
- No real credentials, tokens or customer data anywhere, including test data and logs.
- Keep examples small: one concept per test.
