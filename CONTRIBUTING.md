# Contributing to Kinring

Thank you for wanting to help. Kinring keeps what a family will need on
the worst day of their lives, so it changes slowly and carefully. This
page says how to work on it.

## Where the project lives

- **GitLab** (primary): <https://gitlab.com/yuani/kinring>. Merge requests
  and issues go here.
- **GitHub** (mirror): <https://github.com/yuani0711/kinring>. Issues are
  welcome here too; pull requests cannot be merged on a mirror, so they
  are moved to GitLab.

## Reporting a security problem

Please do not open a public issue for anything that could weaken a kit
or a card: a way to learn the key from fewer cards than the threshold, to
read or alter a kit without the cards, or to make two platforms disagree.
Open a **confidential issue** on GitLab instead (tick "This issue is
confidential"), and give enough detail to reproduce it. You will get an
answer, and credit if you want it, once it is fixed.

## Getting set up

You need JDK 21 or newer; the Android SDK for Android; and Xcode with an
iOS simulator, on macOS, for iOS. Then:

```bash
./gradlew :desktopApp:run          # the app on the desktop
./gradlew :shared:jvmTest          # the shared tests on the JVM
```

The README lists every app and test target.

## Before you send a change

1. **Run the tests** for the platforms you touched, and at least
   `./gradlew :shared:jvmTest`. CI runs the JVM, Android and iOS tests on
   every push.
2. **Add a test** for any change to behaviour. A change to the secret
   sharing, card codes, kit format or cipher needs a test that would have
   failed before it, and, where a standard exists, the standard's own test
   vectors.
3. **Keep the formats stable.** A kit or a card made today must open in
   every later version. Changing a format means a new version number in
   it, and code that still reads the old one, with a test for both.
4. **Format the code** with IntelliJ IDEA's Kotlin formatter (the official
   Kotlin style) and follow the
   [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html).

## How the code is written

- **Shared first.** Anything two platforms must agree on lives in
  `commonMain`. A platform supplies only what it alone should: its AES,
  its random generator, its dialogs, its microphone and speaker.
- **No new third-party libraries.** Kinring depends on Kotlin, Compose,
  AndroidX and each platform's own SDK, and nothing else; the codecs, the
  QR encoder and the secret sharing are written here so they can be read
  and checked in one place. If a change seems to need a library, open an
  issue first.
- **Never implement AES.** Use the platform's. The GCM mode used on iOS is
  the one exception, and it is tested against the specification.
- **Explain why, not what.** A comment says why the code is the way it
  is: the decision, the trade-off, the thing that went wrong before.
- **Plain words in the interface.** The people who open a kit may be old,
  grieving and new to all of this. Say what a button does ("Save kit
  file", not "Export"), and never blame the person in an error.
- **English** for code, comments, documentation and the interface;
  translations are planned and will come as resources.

## Commit messages

Use [Conventional Commits](https://www.conventionalcommits.org/):

```
feat(android): open and save files with the system picker
fix(ui): stop narrow phones cutting off a column of the code
```

Common types are `feat`, `fix`, `docs`, `test`, `refactor`, `ci` and
`chore`. Write the subject in the imperative, without a full stop, and
add a body when the reason is not obvious. Note user-facing changes in
[CHANGELOG.md](CHANGELOG.md) under **Unreleased**.

## Licence

By contributing, you agree that your contribution is licensed under the
[Apache License 2.0](LICENSE), like the rest of the project.