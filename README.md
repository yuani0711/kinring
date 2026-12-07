<h1 align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/kinring-logo-dark.svg">
    <img src="docs/images/kinring-logo-light.svg" width="560" alt="Kinring: one key, held together">
  </picture>
</h1>

<p align="center">
  <b>A family digital-legacy kit, held together by the people you trust.</b><br>
  Built with Kotlin Multiplatform for desktop, Android and iOS.
</p>

<p align="center">
  🧭 <a href="#try-it-in-three-minutes"><b>Try it in three minutes</b></a>
  &nbsp;·&nbsp; 📸 <a href="#screenshots"><b>Screenshots</b></a>
  &nbsp;·&nbsp; 🔐 <a href="#how-it-works"><b>How it works</b></a>
  &nbsp;·&nbsp; 🎙️ <a href="#why-a-voice-message"><b>Why a voice message</b></a>
  &nbsp;·&nbsp; 👪 <a href="#for-the-family"><b>For the family</b></a>
  &nbsp;·&nbsp; 🛠️ <a href="#running"><b>Run it</b></a>
</p>

<p align="center">
  <a href="#try-it-in-three-minutes"><img alt="Quick start: 3 min" src="https://img.shields.io/badge/Quick%20start-3%20min-3F5E50?style=for-the-badge&labelColor=3A3F3C"></a>
  <a href="#running"><img alt="Platforms: Desktop · Android · iOS" src="https://img.shields.io/badge/Platforms-Desktop%20%C2%B7%20Android%20%C2%B7%20iOS-B0832F?style=for-the-badge&labelColor=3A3F3C"></a>
  <a href="#why-kotlin-multiplatform"><img alt="Shared code: 96% common" src="https://img.shields.io/badge/Shared%20code-96%25%20common-7F52FF?style=for-the-badge&labelColor=3A3F3C"></a>
  <a href="#what-it-protects-against-and-what-it-does-not"><img alt="Server: none · works offline" src="https://img.shields.io/badge/Server-none%20%C2%B7%20works%20offline-A0582F?style=for-the-badge&labelColor=3A3F3C"></a>
  <br>
  <a href="#how-it-works"><img alt="Encryption: AES-256-GCM" src="https://img.shields.io/badge/Encryption-AES--256--GCM-5B6B66?style=for-the-badge&labelColor=3A3F3C"></a>
  <a href="#how-it-works"><img alt="Cards: Shamir k-of-n" src="https://img.shields.io/badge/Cards-Shamir%20k--of--n-3F5E50?style=for-the-badge&labelColor=3A3F3C"></a>
  <a href="#why-a-voice-message"><img alt="Voice: up to 10 min" src="https://img.shields.io/badge/Voice-up%20to%2010%20min-B0832F?style=for-the-badge&labelColor=3A3F3C"></a>
  <a href="LICENSE"><img alt="License: Apache 2.0" src="https://img.shields.io/badge/License-Apache%202.0-8A6A2A?style=for-the-badge&labelColor=3A3F3C"></a>
</p>

<p align="center">
  <a href="https://gitlab.com/yuani/kinring/-/pipelines"><img alt="GitLab CI" src="https://img.shields.io/gitlab/pipeline-status/yuani%2Fkinring?branch=main&label=GitLab%20CI&logo=gitlab"></a>
  <a href="https://github.com/yuani0711/kinring/actions/workflows/ci.yml"><img alt="GitHub CI" src="https://img.shields.io/github/actions/workflow/status/yuani0711/kinring/ci.yml?branch=main&label=GitHub%20CI&logo=github&logoColor=white"></a>
  <a href="https://kotlinlang.org/docs/multiplatform.html"><img alt="Kotlin Multiplatform" src="https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?logo=kotlin&logoColor=white"></a>
  <a href="https://www.jetbrains.com/compose-multiplatform/"><img alt="Compose Multiplatform" src="https://img.shields.io/badge/Compose_Multiplatform-1.12.2-4285F4?logo=jetpackcompose&logoColor=white"></a>
  <img alt="Android" src="https://img.shields.io/badge/Android-3DDC84?logo=android&logoColor=white">
  <img alt="iOS" src="https://img.shields.io/badge/iOS-000000?logo=apple&logoColor=white">
  <img alt="Desktop" src="https://img.shields.io/badge/Desktop-JVM-437291?logo=openjdk&logoColor=white">
  <a href="https://kotlinconf.com/contest/"><img alt="Kotlin Multiplatform Contest" src="https://img.shields.io/badge/KotlinConf-Multiplatform_Contest-7F52FF?logo=kotlin&logoColor=white"></a>
</p>

When someone dies, the people they leave behind are often locked out of
everything. The phone will not unlock. The phone number is cancelled, so
verification codes never arrive. Accounts close one by one. The family is
left with regret, or with the choice of breaking in.

Kinring lets you decide in advance who can open what you leave behind.
You write down what your family will need, Kinring locks it, and the key
is split into printed cards for the people you trust. Any three of five,
say, can open it together. No one can open it alone.

The name is *kin* plus *ring*, as in a key ring: everyone you trust holds
one key on the ring.

Built with Kotlin Multiplatform and Compose Multiplatform for the
[Kotlin Multiplatform Contest](https://kotlinconf.com/contest/).

## Screenshots

<p align="center">
  <img src="docs/screenshots/opened-kit.png" width="900" alt="An opened kit on the desktop: practical entries with copy buttons, where to start, the voice message and a letter">
  <br><sub><b>What the family sees.</b> Opened with three cards and the sealed card: what to unlock first, the letter, and the voice.</sub>
</p>

<table>
  <tr>
    <th colspan="3">✍️ Make a kit</th>
  </tr>
  <tr>
    <td width="34%"><img src="docs/screenshots/write.png" alt="Writing the kit: your name, how to unlock the phone, the main email account, a letter and a voice message"></td>
    <td width="33%"><img src="docs/screenshots/choose-holders.png" alt="Choosing how many cards, how many open it, and adding a sealed card"></td>
    <td width="33%"><img src="docs/screenshots/cards.png" alt="A family card and the sealed card, each with a QR code and a code to copy"></td>
  </tr>
  <tr>
    <td align="center"><sub>What your family will need: accounts, a letter, your voice</sub></td>
    <td align="center"><sub>Choose who holds a card, and add a sealed one</sub></td>
    <td align="center"><sub>Cards to print and hand out</sub></td>
  </tr>
  <tr>
    <th colspan="3">🔑 Open it together</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/open-1-of-3.png" alt="One card added: one key lit on the ring"></td>
    <td><img src="docs/screenshots/open-sealed-needed.png" alt="Three family cards added: the sealed card is still needed"></td>
    <td><img src="docs/screenshots/open-ready.png" alt="The sealed card added: the ring closes, ready to open"></td>
  </tr>
  <tr>
    <td align="center"><sub>Each card lights a key</sub></td>
    <td align="center"><sub>Enough family cards, but not the sealed one</sub></td>
    <td align="center"><sub>The ring closes: ready to open</sub></td>
  </tr>
</table>

<table>
  <tr>
    <th colspan="4">📱 The same kit on every device</th>
  </tr>
  <tr>
    <td width="25%"><img src="docs/screenshots/android-create.png" alt="Kinring on Android: making a kit"></td>
    <td width="25%"><img src="docs/screenshots/android-open.png" alt="Kinring on Android: opening a kit from a file or text"></td>
    <td width="25%"><img src="docs/screenshots/ios-paste-kit.png" alt="Kinring on iOS: pasting a kit made on the desktop"></td>
    <td width="25%"><img src="docs/screenshots/ios-ready.png" alt="Kinring on iOS: three cards and the sealed card, ready to open"></td>
  </tr>
  <tr>
    <td align="center"><sub>Android: make a kit</sub></td>
    <td align="center"><sub>Android: open a file or text</sub></td>
    <td align="center"><sub>iOS: paste a desktop kit</sub></td>
    <td align="center"><sub>iOS: ready to open</sub></td>
  </tr>
</table>

## What it does

- **Cards for the people you trust.** The key is split k-of-n with
  Shamir's Secret Sharing: any k cards open the kit, fewer reveal nothing.
  Each card has a QR code and a 72-character code to copy by hand.
- **A sealed card, if you want one.** Kept by a bank or a lawyer, it is
  needed as well, so even the whole family cannot open the kit early.
- **Practice without opening.** Card holders check every year that their
  cards still work; nothing inside is shown.
- **Up to ten minutes in your own voice,** next to a letter, recorded in
  the app and kept inside the kit.
- **A guide for the family,** two printable pages that say, in plain
  words, what the kit is, how to open it and who holds a card.
- **A keepsake that outlasts the app.** Once a kit is open, the letter and
  the voice can be saved as one web page that any browser opens.
- **No server, no account, no subscription.** A kit is a file, or the same
  thing as text; it can be copied anywhere, because without the cards it
  is unreadable.

## Try it in three minutes

You need JDK 21 or newer and the Android SDK. Gradle needs the SDK to
set up the project, even for the desktop app. IntelliJ IDEA and Android
Studio come with both.

```shell
git clone https://github.com/yuani0711/kinring.git
cd kinring
./gradlew :desktopApp:run
```

The first run downloads Gradle and the libraries, which takes a few
minutes; after that the app starts in seconds. On Windows, run
`gradlew.bat :desktopApp:run`. If Gradle says it cannot find the SDK, set
`ANDROID_HOME`, or add `sdk.dir=/path/to/Android/sdk` to a file named
`local.properties` in the project folder. On macOS, allow microphone
access for your terminal when asked, or the voice message is silent.

Then, in the window that opens:

1. Under **Create**, write a few lines, record a few seconds with
   **Record a voice message** if you like, keep 5 cards with 3 needed, and
   press **Make the cards**. Five cards appear, each with a QR code and a
   code to copy by hand.
2. Press **Copy all codes**, go to **Open**, and paste. Each code becomes
   its own entry and its key lights up in card order. Remove two, so three
   are left, and watch the ring close. Press **Open the kit** and play
   the voice message beside the letter.
3. Now try to break it. Remove one more: it will not open. Paste a code
   with one character changed: it is caught as mistyped and never added.
   Paste a card that is already there: it is marked as added twice.
4. Go to **Practice** and paste three codes. It confirms the cards work
   without showing anything inside.
5. Back under **Create**, turn on **Add a sealed card** and make new
   cards. Now three family cards are not enough without the sealed one.
6. To see the same kit on another platform, press **Copy as text** and
   paste it into the Android or iOS app with three codes, or save the kit
   file and open it on Android. A kit with a voice message is megabytes as
   text, so send that one as a file.

More to try:

- **Save a family guide** under the cards, and open it in a browser: it
  says what the kit holds, and leaves lines to fill in by hand.
- **Print the cards** to get an A4 sheet of cards to cut out; the QR codes
  scan back to the same codes.
- After opening a kit, **Save the letter and voice** writes a page you can
  keep, play and print without Kinring.

## How it works

1. **Write a kit.** How to unlock your phone, your main email account,
   a letter to the people you love, and, if you like, up to ten minutes
   in your own voice.
2. **Kinring encrypts it** with a random 256-bit key, using each
   platform's own AES-256-GCM. The result is the kit: a `.kinring` file,
   or the same thing as text. It is safe to copy and send anywhere,
   because without the cards it is unreadable.
3. **The key is split** with Shamir's Secret Sharing into one card per
   person. Fewer cards than the threshold reveal nothing about the key.
4. **Optionally, a sealed card** goes to a bank box or a lawyer, to be
   released on proof of death. With it, even the whole family cannot open
   the kit early.
5. **When the time comes,** enough people bring their cards together and
   the kit opens.
6. **Practise every year.** The family checks that the cards still work,
   without opening the kit.

```mermaid
flowchart LR
    W["What you write<br/>(entries, letter, voice)"] -->|AES-256-GCM| K["Kit<br/>.kinring file or text"]
    R["Random 256-bit key"] --> W
    R -->|Shamir k-of-n| C1["Card 1"]
    R --> C2["Card 2"]
    R --> C3["Card …n"]
    R -.->|optional XOR mask| S["Sealed card"]
    C1 & C2 & C3 & S -->|any k, plus the sealed card| O["Key again"]
    O --> K2["Kit opens"]
```

Card codes look like `040G-6182-VTPV-XVR0-…`: 72 characters in groups of
four, in Crockford Base32. Look-alike characters such as `O` and `0` are
read the same, and a CRC-32 checksum catches any mistyped or swapped
character. A code says which kit and which card it belongs to, so cards
from two different kits are never mixed up.

### Why a separate kit and cards

Putting the contents on the cards would make every card as large as the
contents: a short letter would mean thousands of characters per card. It
would also mean reprinting every card whenever a password changes. So
Kinring splits only the small key, and the kit can be updated while the
cards stay the same. This is the usual hybrid design.
<!-- The alternatives considered are in the [design document](docs/DESIGN.md#7-decision-log). -->

### Why a voice message

In Taiwan, someone who registers as an organ donor can record a voice
card: up to ten minutes, played to their family at the moment the family
has to decide. I registered at twenty, signing with my father and
brother. A signed form says what the person wanted; their own voice lets
the family hear it, so they do not have to guess. When the recorder asks
what to say, it suggests four things, the "four goodbyes" of Taiwanese
hospice care: *thank you*, *I am sorry*, *I love you*, and *goodbye*.

Kinring borrows both the idea and the ten minutes. The voice is
compressed with IMA ADPCM, written in common Kotlin, and padded so the
size of a kit does not give away how long the message is.

### For the family

A kit may sit untouched for twenty years and be opened by people who
have never heard of Kinring, on a hard day. So Kinring also makes:

- **a family guide:** two A4 pages that say what the kit holds, how to
  open it step by step, and that there is no hurry; with lines to write in
  who holds each card and where the sealed card is, and a line to sign;
- **a print sheet** of the cards, to cut out and hand over;
- **a keepsake page** once the kit is open: the letter and the voice as
  one HTML file with the recording inside as an ordinary WAV, which needs
  nothing but a browser.

None of these is secret, and none loads anything from the internet.

## Why Kotlin Multiplatform

A family does not share one kind of device. In mine, I am the only one
on Android; everyone else uses an iPhone. A card made on any phone, or
on a laptop, must open a kit on all the others, down to the last bit.

So everything that has to agree is written once, in common Kotlin:

- the field arithmetic and Shamir's Secret Sharing,
- the card code format with its checksum,
- QR code generation, written from the specification,
- the kit file format, its text form, and the open and practice logic,
- the voice message codec (IMA ADPCM), its waveform and its storage,
- the printable cards, print sheet, family guide and keepsake page,
- the whole interface, in Compose Multiplatform.

Each platform supplies only what it alone should:

| | Desktop (JVM) | Android | iOS |
|---|---|---|---|
| AES-256-GCM | `javax.crypto` | `javax.crypto` | Apple's CommonCrypto AES inside a shared, tested GCM mode |
| Secure random | `SecureRandom` | `SecureRandom` | `SecRandomCopyBytes` |
| Files | native save and open dialogs | system file picker (Storage Access Framework) | kit as text for now |
| Voice | record and play (`javax.sound`) | play (`AudioTrack`) | coming later |

About 96% of the code is in `commonMain`, and the common tests run on
every target. A kit made on any of the three platforms opens on the other
two: desktop and iOS, iOS and desktop, desktop and Android, Android and
desktop have each been tried end to end.

## What it protects against, and what it does not

**It protects against** anyone holding fewer cards than the threshold,
the loss or theft of a single card or device, the loss of some cards, a
leaked copy of the kit, and any company shutting down: there is no
server.

**It does not protect against** enough card holders agreeing to open the
kit while you are alive (the sealed card is for that), malware on the
device used to make or open a kit, or losing more cards than the
threshold allows. Everyone who opens the kit can read every entry in it.

No offline tool can know that a person has died. Kinring replaces that
knowledge with conditions you choose.

Kinring is not a will. Anything about money or property belongs in one.

## Project status

| Part | Where | State |
|---|---|---|
| Secret sharing, sealed card, card codes | common | Done, tested |
| Kit format, open, practice, update | common | Done, tested |
| Kit as text | common | Done, tested |
| QR codes, printable cards, print sheet | common | Done, tested; printed cards scanned back |
| Family guide to keep with the kit | common | Done, tested |
| Keepsake page with the letter and voice | common | Done, tested |
| Interface: create, open, practice | common | Done; run on desktop, the Android emulator and the iOS simulator |
| Cipher and secure random | desktop, Android | Done, tested against GCM test vectors |
| Cipher and secure random | iOS | Done: Apple's AES with a shared, tested GCM mode; runs on the iOS simulator |
| Cipher and secure random | web | Planned |
| File dialogs | desktop | Done |
| File picker (Storage Access Framework) | Android | Done; kits with a voice open and play |
| Voice message: codec, waveform, storage | common | Done, tested |
| Voice message: record and play | desktop | Done |
| Voice message: play | Android | Done; recording planned |
| QR scanning with the camera | Android, iOS | Planned |
| Traditional Chinese interface | common | Planned |

Every push is built and tested by CI (see below).
<!-- The reasoning behind every decision, and the roadmap, are in [docs/DESIGN.md](docs/DESIGN.md). -->

## Running

### Requirements

- JDK 21 or newer
- Android SDK, for the Android app
- Xcode on macOS, for the iOS app, with an iOS simulator installed

### Apps

| Target | Command |
|---|---|
| Desktop | `./gradlew :desktopApp:run` |
| Desktop, with hot reload | `./gradlew :desktopApp:hotRun --auto` |
| Android | `./gradlew :androidApp:installDebug` with an emulator or device connected |
| iOS | Open `iosApp/iosApp.xcodeproj` in Xcode, choose a simulator and press Run |
| Web, Wasm | `./gradlew :webApp:wasmJsBrowserDevelopmentRun` |

On the web the interface runs, but encryption is not wired up yet, so
the app says so instead of making kits. On iOS, kits work; saving files
and voice messages come later, so kits travel there as text.

**Moving a kit between devices.** On the Android emulator, drag a
`.kinring` file onto the emulator window and open it from Downloads. Text
pastes into both simulators from the Mac's clipboard (on Android, long
press and choose Paste); keep to kits without a voice message for that,
as their text is small.

### Tests

| Target | Command |
|---|---|
| Desktop (JVM) | `./gradlew :shared:jvmTest` |
| Android | `./gradlew :shared:testAndroidHostTest` |
| iOS simulator | `./gradlew :shared:iosSimulatorArm64Test` |
| Web, Wasm | `./gradlew :shared:wasmJsTest` (needs Chrome) |

The tests include the GCM specification's test vectors, a comparison of
the shared GCM mode with the JDK's AES-GCM over messages of many sizes,
reference vectors for the voice codec, and round trips through every
file and text format.

### Continuous integration

[GitLab CI](.gitlab-ci.yml) runs the JVM tests on every push to
the primary repository.

[GitHub Actions](.github/workflows/ci.yml) runs the JVM and Android tests
and builds the Android app on Linux, and runs the iOS tests on a macOS
simulator.

## Project layout

```
shared/src/
  commonMain/     everything shared by every platform
    sharing/      GF(2^8), Shamir's Secret Sharing, key splitting
    encoding/     card codes, Crockford Base32, CRC-32
    crypto/       the cipher contract, and the GCM mode used on iOS
    kit/          kit content, file format, text form, vault
    voice/        IMA ADPCM codec, voice notes, WAV
    qr/           QR code generation and SVG output
    print/        cards, print sheet, family guide, keepsake page
    flow/         reading pasted card codes
    platform/     what the shared code asks of each platform
    ui/           the Compose Multiplatform interface
  commonTest/     tests that run on every platform
  jvmMain/        desktop cipher, random generator, dialogs, sound
  androidMain/    Android cipher, random generator, file picker, playback
  iosMain/        CommonCrypto AES, SecRandomCopyBytes
  jsMain/  wasmJsMain/    web placeholders
androidApp/  desktopApp/  webApp/  iosApp/    entry points
.github/workflows/  .gitlab-ci.yml            continuous integration
CHANGELOG.md      what changed, version by version
CONTRIBUTING.md   how to work on Kinring
```
<!--
docs/DESIGN.md    design decisions, architecture, roadmap
ESSAY.md          about the author and the idea
-->

## Security notes

- Kinring implements no AES of its own. Encryption is AES-256-GCM from
  each platform's standard library; on iOS, whose AES-GCM only Swift can
  reach, Apple's AES runs inside a shared GCM mode that is checked
  against the GCM specification's test vectors and the JDK's AES-GCM.
- The secret sharing is checked against an independent implementation,
  the cipher wrapper against the GCM specification's test cases, and the
  QR codes against two other libraries.
- A kit file is checked before it is read: oversized files are refused,
  and every kit is padded so its size reveals little about its contents.
- No third-party libraries beyond Kotlin, Compose, AndroidX and the
  platforms' own SDKs; the codecs, QR encoder and secret sharing are
  written here.
- This project has not been independently audited. Do not make it your
  only copy of anything irreplaceable.

## Changelog

See [CHANGELOG.md](CHANGELOG.md).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Security problems go to a
confidential GitLab issue.

## How it was built

The idea, the design decisions and the testing on every platform are
mine. Much of the code was written with an AI assistant (Claude), which
I directed, reviewed and tested on desktop, Android and iOS.

## License

[Apache License 2.0](LICENSE).
