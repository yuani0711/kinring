# Changelog

All notable changes to Kinring are written down here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions
follow [Semantic Versioning](https://semver.org/).

## [Unreleased]

The first version, for the Kotlin Multiplatform Contest.

### Added

- **Secret sharing.** Shamir's Secret Sharing over GF(2^8) splits a random
  256-bit key into k-of-n cards; fewer than k reveal nothing.
- **Sealed card.** An optional extra card, kept by a bank or a lawyer,
  without which no number of family cards opens the kit.
- **Card codes.** 72 characters of Crockford Base32 in groups of four,
  with a CRC-32 checksum; look-alike characters read the same, and a code
  knows which kit and which card it belongs to.
- **QR codes**, written from the specification, and printable cards with
  an A4 print sheet.
- **Kits.** AES-256-GCM with each platform's own AES; a versioned file
  format with padding that hides the length of the contents, and an 8 MiB
  size limit.
- **Kit as text**, so a kit can travel by message or clipboard and be
  pasted on any platform.
- **Open and Practice.** Codes can be pasted one by one or all at once;
  each card's key lights up on a ring as it is added, mistakes are caught
  as they are typed, and Practice checks the cards without opening the kit.
- **Voice message** of up to ten minutes, after Taiwan's organ donation
  voice card: recorded and played on the desktop, played on Android,
  compressed with IMA ADPCM in common code.
- **Reading view** for an opened kit: practical entries with copy
  buttons, a guide to where to start, the letters, and the voice.
- **Family guide**: two printable pages that say what the kit holds, how
  to open it, who holds a card and where the sealed card is kept.
- **Keepsake page**: the letter and the voice from an opened kit as one
  HTML page with the recording inside as WAV.
- **Opened with**: an opened kit notes which cards opened it.
- **iOS** cipher: Apple's CommonCrypto AES inside a shared GCM mode,
  checked against the GCM specification's test vectors and the JDK.
- **Android** file picker through the Storage Access Framework.
- **Interface** in Compose Multiplatform on desktop, Android and iOS:
  two columns on wide windows, a step rail for making a kit, a live
  preview of the plan, and copper wax for the sealed card.
- **Continuous integration** on GitHub Actions (JVM, Android, iOS
  simulator) and GitLab CI (JVM).

[Unreleased]: https://gitlab.com/yuani/kinring/-/commits/main
