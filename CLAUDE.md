# 1billion-kotlin — guide for AI agents

Read this file first. It tells you what this repo is, how to test it, and its rules.

## What it is

The push SDK of [1billion](https://1billion.clowk.in) for Android: the library `in.clowk:onebillion-push`, over Firebase
Messaging. It gives the token, the pushes and the taps. It never calls the API of 1billion: the backend of the app does
that. `1billion-tauri` uses this library, so a change of a public name breaks it.

The package is `clowk.onebillion.push`, because `in` is a word of Kotlin.

| Path | What |
|---|---|
| `push/.../Types.kt` | the types, `Mailbox`, and `Extras`: how a push is written in an intent |
| `push/.../OneBillionPush.kt` | the SDK. `PushInitializer` starts it before the first activity |
| `push/.../PushService.kt` | what Google calls, and the push that shows with the app open |
| `example/` | the smallest app, with a Firebase project that does not exist |
| `example-tests/` | the tests in the emulator. They are an app of their own, so they can close the example |
| `scripts/emulator.sh` | runs them, and gives pushes with adb. `APP` tests another installed app |

## Run and test

```bash
make test        # some seconds: Robolectric, on Android 7 and 16
make emulator    # half a minute, with an emulator open (CONTRIBUTING.md, "Set up")
```

## Rules

- **Test first.** After a change of the permission, the pushes or the taps, run `make emulator`.
- **Only the libraries of Google.** They connect to Google; we do not.
- **Old Kotlin must read this library:** Kotlin 2.0 (`languageVersion`) and Firebase 25, because Firebase 26 needs Kotlin 2.1.
- **`getToken` is deprecated** in Firebase 26 for an installation id. Our server sends to the token (`pkg/push/fcm`), so change both
  sides together.
- **`PushService.handleIntent`** copies the title and the body, because Google leaves them out of a tap. Google hides this method in
  its docs: after an update of Firebase, run `make emulator`.
- **A "no" of the person is `null`**, never an error.
- **The tap that opened the app is never lost:** `Mailbox` keeps it until somebody listens.
- **Blank lines:** one before `return`, `if`, `for` and `when`, after a `}`, and between groups of lines that do different
  jobs.
- **Docs change with behavior**, in the same commit (`README.md`, `Unreleased` of `CHANGELOG.md`). Simple English.

## Release

- **Bump with a tag commit, always:** a commit on `main` whose subject is `tag(patch|minor|major): ...`.
  When CI passes, `tag.yml` runs `scripts/release.sh`, which makes the commit `release: X.Y.Z` and the tag.
  Do not run `make tag` from an agent session: the session can not push the tag (403), and a release commit
  without its tag leaves the version and `CHANGELOG.md` out of step. Bump only when the maintainer asks.
- `make tag patch|minor|major` (`scripts/release.sh`) bumps the version in `gradle.properties`, closes the `Unreleased` section of `CHANGELOG.md`, commits `release: X.Y.Z`, tags `vX.Y.Z` and
  asks before the push. `YES=1` pushes without asking. `make tag X.Y.Z` sets an exact version (higher than the latest tag), when needed. `make -n tag minor` is a dry run.
- A commit `tag(patch|minor|major): ...` on `main` does the same through `tag.yml`, after CI passes.
- CI tests the release commit, then `release.yml` makes the GitHub release and `publish.yml` publishes to the branch `gh-pages`, a Maven repository that GitHub Pages serves. Never change a version that is there.
- After a release, change the version of this library in `android/build.gradle.kts` of `1billion-tauri`.
- Never push a `v*` tag by hand: the version in the code must match it.

## Git

- **Conventional Commits** for every commit and PR title: `type(scope): summary`, lower case type, summary in
  the imperative, no period at the end. Types: `feat`, `fix`, `docs`, `refactor`, `perf`, `test`, `build`,
  `ci`, `chore`.
- Commit only when the maintainer asks. Do not watch CI: the maintainer follows it.
- Never credit Claude in a commit or a PR: no `Co-Authored-By: Claude` trailer, no "Generated with Claude Code"
  line. The author is always the maintainer.
