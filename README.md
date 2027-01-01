# Lapacho

[![Rust 1.85+, edition 2024](https://img.shields.io/badge/Rust-1.85%2B%20%C2%B7%202024-000000?logo=rust&logoColor=white)](https://www.rust-lang.org/)
![Desktop and Android](https://img.shields.io/badge/platforms-desktop%20%C2%B7%20Android-3DDC84?logo=android&logoColor=white)
![Status: active](https://img.shields.io/badge/status-active-2EA44F)
[![License: GPL-3.0-or-later](https://img.shields.io/badge/license-GPL--3.0--or--later-blue)](LICENSING.md)

A **secure** clipboard manager for the desktop and Android. It classifies, sanitizes, and masks
content before it reaches the UI: credentials and secrets are never shown in
plain text, and the original content is only released when you explicitly paste
it back.

- **A keyboard that fits your fingers** (Android). Choose the height of the keys
  and the gap between them. If you let it, it measures for 7 days where your
  finger lands and moves the invisible borders to match, without keeping what you type.
- **Extensible with plugins** that transform what you copied. Search and replace
  is built in. On Android a plugin that needs the network or the microphone is an
  app of its own: *Lapacho Terms* has your AI server analyse terms and conditions,
  and *Lapacho Voice* takes dictation on the phone. There, a masked clip is never offered to
  a plugin. On the desktop a plugin can be any command, and it gets the clip in full.
- **Passwords and keys you copy are recognized and masked** on screen.
- **Your clips stay on your device.** The Android app and its keyboard have no
  internet permission. Sync between devices is not in any app yet.
- **Several languages.** Spanish and English come with the keyboard; six more,
  or your own word list, are imported from a file.
- **On your phone and your computer:** Android, Linux, Windows and macOS.

Part of the **Quebracho Digital** ecosystem. Replaces the prototypes
`quebracho-client` and `RustyBoard`.

> **Status:** advanced development. 100+ tests across the workspace. The desktop
> app (Tauri 2 + Leptos/WASM) has a complete backend, native tray, global
> shortcut Ctrl+Shift+Alt+L (Lapacho-exclusive), image support, rich rendering
> (MD/SVG/Mermaid), and a raw-first security model.
>
> **Sync** between devices works end to end in `lapacho-sync` (encrypted
> envelopes over a WebDAV folder, tested), but no app uses it yet.
>
> A copy shows up in ~15 ms, from the clipboard event to the item stored and
> the tray rebuilt (measured 2026-08-31; see [Diagnostics](#diagnostics) to
> measure it yourself). Builds for Linux, Windows and macOS (Apple Silicon).
>
> **Android** is an early spike, usable day to day: a keyboard with a paste
> strip, encrypted history, swipe typing, search and replace on a held clip, word suggestions and spelling corrections from
> on-device dictionaries (Spanish and English bundled, either removable; Italian, French, German, Brazilian Portuguese, Russian, Hebrew and your own imported), a layout per language with 🌐 to switch, and the
> same sensitivity classifier as desktop (`lapacho-core` compiled for Android).
> The app and the keyboard speak English and Spanish. Dictation, on the phone,
> through a separate app with the microphone (*Lapacho Voice*).
> See [Mobile](#mobile).
>
> **Downloads:** [GitHub Releases](https://github.com/quebracho-digital/lapacho/releases)
> — the Android APK and the desktop installers (`.deb`, `.rpm`, `.AppImage`,
> `.msi`, `.exe`, `.dmg`), each with its `.sha256`, and the official keyboard
> dictionaries (`lapacho-dict-<lang>-<hash>.dict`; see [Mobile](#mobile)), with
> their licence notices. The desktop installers are
> unsigned: Windows shows SmartScreen, and macOS needs right-click → Open the
> first time. [Obtainium](#android-without-googles-permission) installs the APK
> from GitHub and keeps it updated.

## Android without Google's permission

Lapacho is for people who care about their privacy enough to pay a small price
for it. Its keyboard has no internet permission, asks for no account, and needs
nothing from Google; the one plugin that talks to a server is a separate app
you install knowing it does.

In 2027 Google will require every app installed on a certified Android phone —
from Play or not — to come from a developer who has handed Google an ID, a fee
and the app's signing key details. **Lapacho will not register.** Installing it
will still work, and stay yours to decide:

- **[Obtainium](https://obtainium.imranr.dev/)** installs and updates straight
  from this repo's GitHub Releases, with no store in between:
  [add Lapacho](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22digital.quebracho.lapacho%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fquebracho-digital%2Flapacho%22%2C%22author%22%3A%22Quebracho%20Digital%22%2C%22name%22%3A%22Lapacho%22%2C%22additionalSettings%22%3A%22%7B%5C%22apkFilterRegEx%5C%22%3A%20%5C%22%5Elapacho-%5B0-9%5D.%2A%5B.%5Dapk%24%5C%22%7D%22%7D),
  and, if you want it,
  [add Lapacho Terms](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22digital.quebracho.lapacho.plugin.terms%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fquebracho-digital%2Flapacho%22%2C%22author%22%3A%22Quebracho%20Digital%22%2C%22name%22%3A%22Lapacho%20Terms%22%2C%22additionalSettings%22%3A%22%7B%5C%22apkFilterRegEx%5C%22%3A%20%5C%22%5Elapacho-terms-plugin-.%2A%5B.%5Dapk%24%5C%22%7D%22%7D)
  and [add Lapacho Voice](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22digital.quebracho.lapacho.plugin.voice%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fquebracho-digital%2Flapacho%22%2C%22author%22%3A%22Quebracho%20Digital%22%2C%22name%22%3A%22Lapacho%20Voice%22%2C%22additionalSettings%22%3A%22%7B%5C%22apkFilterRegEx%5C%22%3A%20%5C%22%5Elapacho-voice-plugin-.%2A%5B.%5Dapk%24%5C%22%7D%22%7D)
  (the plugins; all come out of the same release).
- **The APK by hand**, from [Releases](https://github.com/quebracho-digital/lapacho/releases/latest),
  checked against its `.sha256`.
- **Phones without Google's certification** — GrapheneOS, LineageOS without
  Google apps, /e/OS — are not affected at all.
- **On a certified phone, after the change:** Android's "advanced flow" for
  apps from unregistered developers, once per phone (developer options, a
  restart and a 24-hour wait), or `adb install`. That is the price.

Every APK since 0.1.42 is signed with the Quebracho Digital release key
(SHA-256 of the certificate: `9979b925a4a522d2dfeb60d9784a161b792994b4be7d24329ef16c0af007489a`), so an update installs only if it really
comes from here. Earlier APKs carried a debug key: going from one of those to
0.1.42 means uninstalling first, which wipes the history and the learned words. Details:
[`docs/USAGE_MOBILE.md`](docs/USAGE_MOBILE.md#install).

## Usage

- **Desktop:** [`docs/USAGE_DESKTOP.md`](docs/USAGE_DESKTOP.md) — shortcuts,
  tray, per-item actions, persistence modes, plugins.
- **Android:** [`docs/USAGE_MOBILE.md`](docs/USAGE_MOBILE.md) — install,
  enabling the keyboard, capture and paste, how passwords are handled,
  suggestions and corrections. Dictionaries — format, mixing, making your own:
  [`docs/DICTIONARIES.md`](docs/DICTIONARIES.md).
- Plugins — writing your own, the built-ins, and examples:
  [`docs/PLUGINS.md`](docs/PLUGINS.md), [`plugins/examples/`](plugins/examples/).

## Features

- **Automatic capture** of the clipboard via a background monitor.
- **Type classification:** text, URL, JSON, SVG, Mermaid, Markdown, image.
- **Sensitivity classification:** `None` / `Personal` / `Credential` / `Secret`,
  using regex + Shannon entropy (private keys, API tokens, credit cards, emails,
  etc.).
- **Masking:** credentials and secrets are shown redacted — `••••last4` for a
  secret, `first3…last4` for a credential — so two of them are still
  distinguishable in a list without revealing the value or its length. The
  `raw_content` is never sent to the UI layer. See
  [Security Model](#security-model) for what that trade does and does not buy.
- **Persistence policies:**
  - `Paranoia` (default): only stores non-sensitive content.
  - `Balanced`: stores everything except secrets, with TTL for credentials.
  - `All`: stores everything.
- **SVG sanitization:** removes XSS vectors (scripts, `on*` handlers,
  `javascript:`).
- **Advanced XSS detection:** 3 detectors for advanced attack vectors:
  - **DataUrlScript:** detects `data:text/html,<script>...` and base64-encoded SVG with `<script>`
  - **SvgEventHandler:** detects `<svg>` with `onload`, `onerror`, or other event handlers
  - **ImgOnError:** detects `<img>` with `onerror` handler (classic XSS vector)
- **Transformation plugins:** external commands that receive content via
  `stdin` and the values they ask for via the environment (no command
  injection), with timeout, and whose output is sanitized before display.
  Two ship built in: search and replace (literal or regex) and *Analyse
  terms*, which turns terms and conditions into a request for an AI assistant.
- **SQLite history** (WAL mode) with size limit and TTL-based cleanup.
- **Dictation on the desktop:** hold Ctrl+Shift+Alt+D and speak; recognized
  on the computer (Parakeet, 25 languages), the text lands on the clipboard.
  The model is imported, not downloaded: [this file](https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8.tar.bz2)
  (487 MB), for the desktop ([`docs/USAGE_DESKTOP.md`](docs/USAGE_DESKTOP.md#dictation))
  and for Lapacho Voice on the phone ([`docs/USAGE_MOBILE.md`](docs/USAGE_MOBILE.md)).

## Architecture

Cargo workspace (Rust 2024 edition):

```
lapacho/
├─ crates/lapacho-predict/ # Word completion over a dictionary (lib, no I/O)
├─ crates/lapacho-voice/   # Dictation: speech to text on the device (sherpa-onnx + Parakeet)
├─ crates/lapacho-sync/    # Device chain + sealed envelopes over WebDAV (lib, no app uses it yet)
├─ crates/lapacho-core/    # Pure logic, no UI (lib)
│  ├─ types        # ClipboardItem, UIClipboardItem (safe projection), enums
│  ├─ detectors    # content type classification
│  ├─ security     # sanitization + sensitivity classification
│  ├─ storage      # encrypted SQLite: history, persistence levels, TTL
│  ├─ plugins      # external plugin execution + built-ins (replace, terms)
│  └─ ingest       # pipeline that composes everything + masking
├─ apps/desktop/
│  ├─ src-tauri/   # Tauri 2 backend (clipboard monitor + commands)
│  ├─ ui/          # Leptos/WASM frontend (standalone crate, built with Trunk)
│  └─ legacy-ui/   # Original vanilla UI, kept as reference
└─ apps/mobile/android/
   ├─ app/          # companion app + keyboard (IME), Kotlin
   │  └─ assets/dict/   # bundled word lists (es, en)
   ├─ dictionaries/ # official importable lists (en, it, fr, de, pt-br, ru, he) + NOTICEs
   ├─ plugin-terms/ # Lapacho Terms, the first plugin app (separate APK)
   ├─ plugin-voice/ # Lapacho Voice, dictation (separate APK)
   └─ rust-bridge/  # lapacho-core + lapacho-predict for Android via uniffi
```

`lapacho-core` does not depend on Tauri or any UI framework: it is reusable
from any frontend.

## Mobile

On Android, Lapacho is a keyboard (IME) rather than a background monitor:
Android only lets the active keyboard read the clipboard, so a clip is
captured when the keyboard opens and pasted by tapping it in the strip above
the keys. The app has no internet permission, and the history is encrypted
with a key in the Android Keystore and excluded from backups.

Secrets are never stored there: a clip is a secret if the password manager
flagged it or if `lapacho-core`'s classifier recognizes it. It can still be
pasted, from the clipboard itself, through a masked 🔑 chip. In password
fields and incognito tabs the history is hidden.

The keyboard itself is deliberately small: QWERTY with a ñ key while Spanish is
in use, accents, `@` and `¿ ? ¡ !` on long press, keys in three heights (46, 50
or 54 dp) and with three gaps between them (4, 8 or 12 dp), a numbers/symbols
layer — opened by itself in numeric fields (amounts, PINs, phone numbers,
dates), kept while you type in it, back to the letters in the next text field —
every emoji, with a search in Spanish or English — **swipe typing** (draw a word
across the letters; the runners-up wait in the strip), and no autocorrect that
rewrites a word behind your back. From the second letter of a word the strip
offers up to three completions from a bundled dictionary (`lapacho-predict` over
49 526 Spanish words, accent- and case-insensitive), and gives the clips back
when the word ends. When nothing completes the word, it offers **corrections**
instead (`graicas` → gracias, `thnaks` → thanks) — offered in the strip, applied
only if tapped. A suggestion comes with its space, and a `, . ? ! : ;` typed
right after takes that space's place (`hola, ` rather than `hola ,`). Other
languages and custom word lists are imported from a file and **mixed** with
Spanish when they type on the same keys; one with its own letter rows (Hebrew)
is a second layout, and a 🌐 key appears to switch
([`docs/DICTIONARIES.md`](docs/DICTIONARIES.md)).

**A tap near an edge is read, not guessed blindly.** If no word can follow with
the key touched, it counts as the neighbour or the space bar that fits. After a
short word ("no", "la") a tap low on the last row can also be the space. What is
already typed is never changed. On the line between two keys the commoner letter
wins. *Learn my taps*, off by default, fits the borders to your own fingers. The
drawn keys never move, the middle of a key is always that key, and password
fields get none of this: there, a tap on the line between keys types nothing and
lights the keys it was between. ↵ searches, sends or goes on, as the field asks.
Vibration and sound have a switch each. A tap a little over the top row types
its key: a gap keeps it from pasting the clip above. What each decision rests
on: [`docs/DECISIONS.md`](docs/DECISIONS.md#how-a-tap-is-read-and-the-evidence).

**Importing a dictionary on the phone.** Download the `.dict` file from the
[release](https://github.com/quebracho-digital/lapacho/releases) with the
phone's browser, then **LANGUAGES → ADD** in the app and pick it in the
Download folder. Official ones (English, Italian, French, German, Brazilian
Portuguese, Russian, Hebrew) go straight in;
anything else asks first. The picker is Android's own: the app chooses only
the folder it opens on, not the order, and on some phones it goes back to
sorting by name every time even after you pick "date modified". The files
all start with `lapacho-dict-`, so they sit together; releases up to 0.1.37
also carry a `.dict.sha256` next to each one, which is not a dictionary and
is refused with *Not a Lapacho dictionary*.

**It only learns what it is handed.** The dictionary is fixed and identical
for everyone who has it; nothing typed is stored, counted or modelled, with two
exceptions, both deliberate. The first: hold a word the dictionary does not know and a chip
offers to learn it, one word per press. What is kept is that word and nothing
around it, in an encrypted list the app shows in full and can forget entry by
entry. The second, off by default and off again after 7 days: *Learn my taps*
measures where your finger lands on each key, corrected words included, as
counts and averages per key, never the text. There is no background language model, and dictionaries for other
languages are imported from a file rather than downloaded — the keyboard has
no network permission and is not getting one. The reasoning is
in [`docs/DECISIONS.md`](docs/DECISIONS.md).

**The interface is in English and Spanish**, separately from the dictionaries:
the app and the keyboard's labels follow the phone's language (Spanish if it is
any Spanish, English otherwise), and on Android 13+ Lapacho alone can be set in
Settings → Apps → Lapacho → Language. The texts live in
`res/values/strings.xml` and `res/values-es/strings.xml`; another language is
one more `values-xx/` folder and a line in `res/xml/locales_config.xml`.

Build notes and known gaps: [`apps/mobile/android/README.md`](apps/mobile/android/README.md).

## Security Model

- The `raw_content` (original content) lives **only in the backend**; the UI
  receives a `UIClipboardItem` that never includes it.
- Credentials and secrets are masked before display. The mask is **not** fully
  opaque, deliberately: a secret shows as `••••last4` and a credential as
  `first3…last4`, so you can tell two of them apart in a list of twenty. The
  full value and its length are never shown, but those few characters are. If
  that trade is wrong for your threat model, it is one function —
  `ingest::sensitive_display`.
- Plugins receive their input via `stdin` and the values they ask for via
  environment variables (never arguments → no injection), run with a timeout,
  and their output is sanitized before reaching the UI. Only parameters a
  plugin declares are passed.

### Content at rest, and content in memory

These are different problems and it is worth being precise about which is
solved.

**At rest** — history is encrypted with AES-256-GCM in SQLite. The key lives in
the OS keyring (file fallback) and is `mlock`-ed so it cannot be swapped. The
encryption boundary is the storage layer: `save` encrypts, `load` decrypts, and
everything above that line works with plaintext.

**In memory** — the live session buffer necessarily holds plaintext. It has to:
the app searches it, renders it, and pastes it back. Encrypting it in RAM with
the key sitting next to it would be theatre. What can be done, and is:

- The payload is **scrubbed on eviction** (`zeroize`) across every field that
  carries it — not just `raw_content`, but `display_content` (which *is* the
  payload for non-sensitive items) and any user-set `title`.
- The payload is held in a **page-locked arena** (`LockedRing`) that the kernel
  may not swap: 25 slots of 32 KB, 800 KB locked once at startup and never
  grown. Scrubbing RAM accomplishes nothing if a copy reached the swap device
  first, and swap is very often not encrypted.

What that does **not** cover, stated plainly:

- **Images are not locked.** A 32 KB slot is sized for text (across a real
  history, the largest text item was 10.7 KB); images average ~1 MB and would
  require locking >100 MB permanently. Oversized items stay in the buffer
  unlocked rather than being dropped.
- **Copies handed to the UI are not locked.** Rendering a list or a tray menu
  builds ordinary `String`s. Those are short-lived; the copy the arena protects
  is the one that sits idle for hours, which is the one the kernel picks to
  swap.
- **The lock is best-effort.** If `RLIMIT_MEMLOCK` forbids it the app starts
  anyway and says so in the log — a clipboard manager that refuses to start is
  worse than one that reports it could not lock. Check the startup line rather
  than assuming.

Locking the *whole process* with `mlockall` was tried and reverted: under
WebKit it kills the app. The measurement and the conditions under which it
would be worth revisiting are in [`docs/DECISIONS.md`](docs/DECISIONS.md).

### Quantum computers

Nothing in Lapacho's own encryption falls to a quantum computer, and here is
why rather than a promise:

- **History at rest and synced clips use only symmetric crypto**: AES-256-GCM,
  keys derived with BLAKE3, the sync chain's seed handed over by QR or 24
  words, never over the network. Shor's algorithm breaks public-key crypto
  (RSA, X25519, Ed25519); there is none on these paths. Grover's halves a
  symmetric key's strength, and AES-256 keeps about 128 bits, which is enough.
- So **"harvest now, decrypt later" doesn't apply**: a sync envelope copied
  off the server today can't be opened by tomorrow's machine without the
  chain's seed.

What is *not* post-quantum yet, all carrying clips that are already sealed:

- **TLS to a WebDAV server** — `ureq` uses rustls with the `ring` provider,
  which offers classical X25519 only (checked in rustls 0.23.45; the hybrid
  X25519MLKEM768 needs the `aws-lc-rs` provider). It protects the folder's
  password and the envelopes' headers.
- **Bluetooth pairing and Google's Data Layer** (watches, not built yet):
  classical ECDH.

The rule for anything added later — per-device keys, device revocation,
signatures — is hybrid: X25519 + ML-KEM-768 (FIPS 203) and Ed25519 + ML-DSA
(FIPS 204), never classical alone. Detail in
[`docs/ARQUITECTURA_MOBILE_ANDROID.md` §5.9b](docs/ARQUITECTURA_MOBILE_ANDROID.md).

### Keyring path

The encryption key lives in the OS keyring:

- **Linux:** D-Bus Secret Service (`org.freedesktop.secrets`) in the `default`
  keyring, path `~/.local/share/keyrings/`. The service name is
  `digital.quebracho.lapacho`, entry name `history-encryption-key`.
- **macOS:** Keychain (Apple-native backend).
- **Windows:** Credential Manager (Windows-native backend).
- **Fallback:** If no keyring is available (headless, server, CI), the key is
  stored in `history.key` (0600 permissions) in the app data directory.

The keyring path is not testable headless; verify on a machine with a desktop
session. The key is never plaintext on disk (except in the fallback file, which
is 0600).

## Development

Requirements: Rust ≥ 1.85. For the desktop app, the Tauri 2 toolchain
(on Linux: `gtk3`, `webkit2gtk-4.1`, `libsoup-3.0`).

```bash
# Core tests
cargo test -p lapacho-core

# Build the entire workspace
cargo build --workspace

# Run the desktop app
cd apps/desktop/src-tauri
# trunk rejects NO_COLOR=1 (it wants true/false); if your shell exports it, drop it:
env -u NO_COLOR -u CARGO_TERM_COLOR TRUNK_COLOR=always CARGO_TERM_COLOR=never \
  cargo tauri dev
```

To install it for real on Linux from source (binary, icons and desktop entry
under `~/.local`, no root) — or use an installer from the releases:

```bash
./install.sh
```

### Diagnostics

Launched from autostart there is no terminal, so `install.sh` writes a desktop
entry that redirects output to a log. The previous run is kept, because the run
you need to read is usually the one that just died:

```
~/.local/state/lapacho/lapacho.log      # current run
~/.local/state/lapacho/lapacho.log.1    # previous run
```

The log is quiet by default: startup state (including whether the session
buffer actually got locked) and anything that went wrong. No clipboard content
is ever written to it — only errors, content types and timings. Keep it that
way if you add a diagnostic; the file is unencrypted, which is precisely what
the session buffer is not allowed to be.

Per-capture timings are off by default, since they fire on every copy. Turn
them on for a session:

```bash
LAPACHO_TRACE=1 lapacho
```

or add `LAPACHO_TRACE=1` to the `Exec` line in
`~/.local/share/applications/lapacho.desktop` to keep them across restarts.

## Roadmap

- [x] `lapacho-core`: classification, sanitization, storage, plugins, ingest
- [x] Desktop backend: monitor + Tauri commands + keyring + hardening
- [x] Reactive UI refresh on live capture
- [x] At-rest encryption (AES-256-GCM) + key in OS keyring + memory hardening
- [x] Session buffer plaintext held in page-locked memory (`LockedRing`, 800 KB)
      + scrubbed on eviction across every field that carries the payload
- [x] Diagnostics that survive autostart (log file + `LAPACHO_TRACE`)
- [x] Tray rebuild latency: 281–308 ms → 0.9–2.9 ms per capture (the rebuild
      reads the session buffer instead of decrypting the history)
- [x] Modular threat scanner + per-item actions (copy/export/plugin)
- [x] Plugins that ask for values (`params`), and a built-in search and
      replace, literal or regex ([`docs/USAGE_DESKTOP.md`](docs/USAGE_DESKTOP.md#plugins))
- [x] Leptos/WASM frontend + rich rendering (Markdown, safe SVG, JSON, Mermaid)
- [x] Native system tray + global shortcut (Ctrl+Shift+Alt+L, Lapacho-exclusive) + launch-to-tray + dynamic tray indicator icon (shows last image thumbnail) + pinned items in their own tray section
- [x] Full image support (capture, tray thumbnails, metadata sanitization)
- [x] Android spike: paste-strip keyboard, encrypted shared history, desktop
      classifier via uniffi, secrets never stored (see [Mobile](#mobile))
- [x] Android: word suggestions from a bundled dictionary, with no user model
      (`crates/lapacho-predict`), and learning one word at a time by an
      explicit press, listed and reversible in the app
- [x] Android: *Learn my taps*, an opt-in week of measuring where taps land
      (counts and averages per key, no text)
- [x] Android: dictionaries for other languages and custom word lists,
      imported from a file and mixed ([`docs/DICTIONARIES.md`](docs/DICTIONARIES.md))
- [x] Android: spell correction, offered in the strip and never applied by
      itself (`Predictor::correct`)
- [x] Android: the built-in plugins (search and replace, analyse terms) on a held clip, in the
      app or from the keyboard's strip — the same Rust code as desktop
- [x] Android: swipe typing, decoded on the phone by `Predictor::swipe`
      (SHARK2 over the same dictionaries; why not a library:
      [`docs/DECISIONS.md`](docs/DECISIONS.md))
- [x] Android: interface in English and Spanish, following the phone or the
      per-app language setting
- [x] Android: GitHub releases, from a pushed tag (Actions) or from the build
      machine, one signing key checked before publishing
- [x] Desktop: Linux, Windows and macOS installers attached to each GitHub
      release (`.github/workflows/desktop-build.yml`, unsigned)
- [ ] Desktop: signed installers (Windows code signing, Apple notarization)
- [x] Android: history storage and keyed ids in Rust, the same code as desktop
      (the Kotlin `storage` module is gone)
- [ ] Android: persistence levels and TTL settings
- [x] Android: plugin apps — *Lapacho Terms*, a separate APK with its own
      network permission ([`docs/PLUGINS.md`](docs/PLUGINS.md#plugin-apps-android))
- [ ] Multi-client sync: core done (`lapacho-sync`), no app uses it yet
- [x] Custom app icon (artistic design: Argentine blue halo + dark green hexagon + lapacho leaf as circuit with golden nodes; source in `icons/lapacho-source.svg`)

Full details and minor pending items: see [`ROADMAP.md`](ROADMAP.md). What was
evaluated and rejected, with the evidence: [`docs/DECISIONS.md`](docs/DECISIONS.md).

## Thanks

Ideas, not code, unless a line says otherwise.

- [Diodon](https://github.com/diodon-dev/diodon): the reason Lapacho exists. Learning how it handles the privacy of what you copy is what made us start a clipboard manager built around privacy. Its recent clips in the tray menu are still our model for speed.
- Claude, by Anthropic: design, code, tests and reviews, side by side with Leo from idea to release. Claude is named as co-author in most of the commits.
- [SHARK2](https://pokristensson.com/pubs/KristenssonUIST2004.pdf), by Per Ola Kristensson and Shumin Zhai: how swipe typing matches the path of a finger to a word.
- [Brave Sync](https://github.com/brave/go-sync): a chain of devices paired with a QR code or 24 words, with no account.
- [KeePassDX](https://github.com/Kunzisoft/KeePassDX): its Magikeyboard, a keyboard that types a secret so it never goes through the clipboard.
- [HeliBoard](https://github.com/Helium314/HeliBoard): a reference for how an Android keyboard should live and stay accessible.
- [Spotlighting](https://arxiv.org/abs/2403.14720), by Keegan Hines and others at Microsoft: marking copied text as data before a language model reads it.
- [Key-target resizing](https://microsoft.com/en-us/research/wp-content/uploads/2016/02/paper-final.pdf), by Asela Gunawardana, Tim Paek and Christopher Meek: the centre of a key always types that key.
- Studies of how fingers land on a touchscreen, by [Findlater and Wobbrock](https://doi.org/10.1145/2207676.2208520), [Henze, Rukzio and Boll](https://www.uni-ulm.de/fileadmin/website_uni_ulm/iui.inst.100/1-hci/hci-paper/2012/2012-henze_observational.pdf), [Holz and Baudisch](https://siplab.org/projects/Understanding_Touch), and [Sivek and Riley](https://arxiv.org/pdf/2209.11311): the evidence behind Learn my taps.
- [Fabric](https://github.com/danielmiessler/fabric), by Daniel Miessler: the prompt patterns our example plugins run.
- [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx): the engine that turns speech into text on the device.
- [Parakeet TDT 0.6B v3](https://huggingface.co/nvidia/parakeet-tdt-0.6b-v3), by NVIDIA (CC BY 4.0): the speech model Lapacho Voice runs.
- [FrequencyWords](https://github.com/hermitdave/FrequencyWords), by Hermit Dave ([CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)), counted over [OpenSubtitles](http://www.opensubtitles.org/): the word lists, which we filtered and changed. Our versions keep that license.

## License

The core (`lapacho-core`), the apps and the plugins in this repository are free
software under **GPL-3.0-or-later**. Versions up to `0.1.59` were published
under MIT OR Apache-2.0 and stay under it. The dictionaries are CC BY-SA 4.0.
The third-party code inside each build is listed in its release
(`third-party-*.txt`).
See [`LICENSING.md`](LICENSING.md).
