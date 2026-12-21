# Security policy

## Reporting a problem

If you find a security issue in this repository (for example a committed secret or a vulnerable dependency), please use GitHub's **Report a vulnerability** button on the Security tab rather than opening a public issue.

## What this project does

- No real credentials are stored. The fake values in `LearningApiFixture` and the published Restful-Booker demo login are for practice only; examples read real secrets from environment variables (`LEARNING_CLIENT_SECRET`, `RESTFUL_BOOKER_USERNAME`, `RESTFUL_BOOKER_PASSWORD`).
- Request/response logging is enabled only on failure, to avoid printing tokens in CI logs.
- Dependabot and the dependency-review workflow watch for vulnerable dependencies.

## Supported versions

Only the latest commit on `master` is maintained.
