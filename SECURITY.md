# Security policy

## Supported versions

1billion-kotlin is pre-release (`v0.x`). Only the latest release gets security fixes.

## Report a problem

Please do not open a public issue for a security problem.

Use [GitHub private vulnerability reporting](https://github.com/clowk-in/1billion-kotlin/security/advisories/new) for this repository. Say what you found, how to reproduce it, and which version you used.

You can expect an answer in a few days. We fix the problem, publish a release, and then say what happened. We credit you if you want.

A problem in the 1billion service itself (the API, the console, delivery) goes to the same place: we move it to the right team.

## Know before you use it

- **The API key never goes in an app.** This SDK does not take it: your backend registers the token.
- **A token is personal data.** Who has it and your API key can send to that phone. Do not log it.
- **The `.p8` key** goes only in the 1billion console, never in the app or in a repository.
