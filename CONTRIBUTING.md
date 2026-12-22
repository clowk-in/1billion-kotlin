# Contributing to 1billion-kotlin

Thank you for your help. Bug reports, docs fixes and pull requests are welcome.

## Before you start

- Search the [issues](https://github.com/clowk-in/1billion-kotlin/issues) first.
- For a large change, open an issue and describe the idea before you write code.
- Security problems: do not open a public issue. See [SECURITY.md](SECURITY.md).
- The push SDKs ([web](https://github.com/clowk-in/1billion-web), [Swift](https://github.com/clowk-in/1billion-swift),
  [Kotlin](https://github.com/clowk-in/1billion-kotlin) and [Tauri](https://github.com/clowk-in/1billion-tauri)) have
  the same calls and the same rules.

## Set up

You need a JDK 21 and the Android SDK (`ANDROID_HOME`).

```bash
git clone https://github.com/clowk-in/1billion-kotlin && cd 1billion-kotlin
make test
make emulator
```

`make emulator` runs the example in the emulator that is open, and gives pushes to it. It needs no Firebase project. The
image of the emulator must be "Google APIs", not "Google Play":

```bash
avdmanager create avd -n onebillion -k "system-images;android-36;google_apis;arm64-v8a" -d pixel_7
emulator -avd onebillion
```

## Rules

- **Test first.** Write the failing test, then the code.
- **Only the libraries of Google.** Firebase Messaging, AndroidX and the coroutines.
- **Blank lines.** One before `return`, `if`, `for` and `when`, and between groups of lines that do
  different jobs.
- **Simple.** Do the minimum that solves the problem. No speculative options.
- **Docs.** A change that alters behavior updates `README.md` and the `Unreleased` section of
  [CHANGELOG.md](CHANGELOG.md) in the same pull request.

## Pull requests

1. Fork, and make a branch from `main`.
2. Make small commits. Use [Conventional Commits](https://www.conventionalcommits.org) for each message and the
   pull request title: `type(scope): summary`, with the types `feat`, `fix`, `docs`, `refactor`, `perf`, `test`,
   `build`, `ci` and `chore`. `release: X.Y.Z` is only for `make tag`.
3. Run `make test emulator`.
4. Open the pull request and fill in the template.

## Releases

The maintainers release from `main`:

- `make tag patch|minor|major` bumps the version in `gradle.properties`, closes the `Unreleased`
  section of `CHANGELOG.md`, makes the commit `release: X.Y.Z` and the tag `vX.Y.Z`, and asks before it pushes.
  `make tag 0.3.0` sets an exact version instead; it must be higher than the latest tag. `make -n tag minor` shows the next version and writes nothing.
- Or merge a commit with the subject `tag(patch): ...`, `tag(minor): ...` or `tag(major): ...`. When CI
  passes on `main`, `tag.yml` runs the same script.

When CI passes on the release commit, `release.yml` makes the GitHub release with the notes of
`CHANGELOG.md`, and `publish.yml` publishes to Maven Central.

## License

By contributing, you agree that your work is licensed under the [MIT license](LICENSE).
