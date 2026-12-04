# Kinring

**One key, held together by the people you trust.**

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

## Try it in three minutes

1. Run the desktop app: `./gradlew :desktopApp:run`
2. Under **Create**, write a few lines, record a few seconds with
   **Record a voice message** if you like, keep 5 cards with 3 needed, and
   press **Make the cards**. Five cards appear, each with a QR code and a
   code to copy by hand.
3. Press **Copy all codes**, go to **Open**, and paste. Each code becomes
   its own entry and its key lights up in card order. Remove two, so three
   are left, and watch the ring close. Press **Open the kit** and play
   the voice message beside the letter.
4. Now try to break it. Remove one more: it will not open. Paste a code
   with one character changed: it is caught as mistyped and never added.
   Paste a card that is already there: it is marked as added twice.
5. Go to **Practice** and paste three codes. It confirms the cards work
   without showing anything inside.
6. Back under **Create**, turn on **Add a sealed card** and make new
   cards. Now three family cards are not enough without the sealed one.
7. To see the same kit on another platform, press **Copy as text** and
   paste it into the Android app with three codes, or save the kit file
   and open it there. A kit with a voice message is megabytes as text, so
   send that one as a file.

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

Card codes look like `040G-6182-VTPV-XVR0-…`: 72 characters in groups of
four. Look-alike characters such as `O` and `0` are read the same, and a
checksum catches any mistyped or swapped character.

### Why a separate kit and cards

Putting the contents on the cards would make every card as large as the
contents: a short letter would mean thousands of characters per card. It
would also mean reprinting every card whenever a password changes. So
Kinring splits only the small key, and the kit can be updated while the
cards stay the same. This is the usual hybrid design; the alternatives
considered are in the design document(docs/DESIGN.md#7-decision-log).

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
- the printable cards and print sheet,
- the whole interface, in Compose Multiplatform.

Each platform supplies only what it alone should: its audited AES, its
secure random generator, and, where it has them, its file dialogs, its
microphone and its speaker. About
96% of the code is in `commonMain`. The common tests run on every target.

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
| File dialogs | desktop | Done |
| File picker (Storage Access Framework) | Android | Written |
| Cipher and secure random | iOS | Done: Apple's AES with a shared, tested GCM mode; runs on the iOS simulator |
| Cipher and secure random | web | Planned |
| QR scanning with the camera | Android, iOS | Planned |
| Traditional Chinese interface | common | Planned |
| Voice message: codec, waveform, storage | common | Done, tested |
| Voice message: record and play | desktop | Done |
| Voice message: play | Android | Done; recording planned |

The tests pass on the JVM with warnings as errors; the shared core also
passes on Android. The reasoning behind every decision, and the roadmap,
are in docs/DESIGN.md(docs/DESIGN.md).

## Running

### Requirements

- JDK 21 or newer
- Android SDK, for the Android app
- Xcode on macOS, for the iOS app

### Apps

| Target | Command |
|---|---|
| Desktop | `./gradlew :desktopApp:run` |
| Desktop, with hot reload | `./gradlew :desktopApp:hotRun --auto` |
| Android | `./gradlew :androidApp:installDebug` with an emulator or device connected |
| Web, Wasm | `./gradlew :webApp:wasmJsBrowserDevelopmentRun` |
| iOS | Open `iosApp` in Xcode and run it there |

On the web the interface runs, but encryption is not wired up yet, so
the app says so instead of making kits. On iOS, kits work; saving files
and voice messages come later.

### Tests

| Target | Command |
|---|---|
| Desktop (JVM) | `./gradlew :shared:jvmTest` |
| Android | `./gradlew :shared:testAndroidHostTest` |
| Web, Wasm | `./gradlew :shared:wasmJsTest` (needs Chrome) |
| iOS simulator | `./gradlew :shared:iosSimulatorArm64Test` |

## Project layout

```
shared/src/
  commonMain/     everything shared by every platform
    sharing/      GF(2^8), Shamir's Secret Sharing, key splitting
    encoding/     card codes, Crockford Base32, CRC-32
    crypto/       the cipher contract each platform implements
    kit/          kit content, file format, text form, vault
    qr/           QR code generation and SVG output
    print/        printable cards and print sheet
    flow/         reading pasted card codes
    platform/     what the shared code asks of each platform
    ui/           the Compose Multiplatform interface
  commonTest/     tests that run on every platform
  jvmMain/        desktop cipher, random generator, file dialogs
  androidMain/    Android cipher and random generator
androidApp/  desktopApp/  webApp/  iosApp/    entry points
docs/DESIGN.md    design decisions, architecture, roadmap
ESSAY.md          about the author and the idea
```

## Security notes

- Kinring implements no AES of its own. Encryption is AES-256-GCM from
  each platform's standard library; on iOS, whose AES-GCM only Swift can
  reach, Apple's AES runs inside a shared GCM mode that is checked
  against the GCM specification's test vectors and the JDK's AES-GCM.
- The secret sharing is checked against an independent implementation,
  the cipher wrapper against the GCM specification's test cases, and the
  QR codes against two other libraries.
- This project has not been independently audited. Do not make it your
  only copy of anything irreplaceable.

## License

[Apache License 2.0](LICENSE).
