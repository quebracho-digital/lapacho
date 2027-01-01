# Changelog

All notable changes to Lapacho are recorded here. Newest first.

## Unreleased

### Desktop — diagrams and skins get their colours (`0.1.60`)

Diagrams came out as black shapes with the text cut off, and a `skin.toml` did
nothing. Tauri adds a nonce to the window's style policy, and with one there the
browser ignores the `'unsafe-inline'` that Mermaid and the skin depend on. The
policy for styles is now the one written in `tauri.conf.json`. Scripts keep
their hashes and nonces.

### Plugins — the ones in the repository are under the GPL too (`0.1.60`)

*Lapacho Terms*, the app of *Lapacho Voice* and the example plugins carried no
licence of their own. They are now GPL-3.0-or-later, like the rest.

### Releases — what each build carries, with its licences (`0.1.60`)

Each release now has a `third-party-*.txt` per build: every library inside the
app, the two plugin apps and the installers, with its licence in full. The word
lists' notices go out too, in `NOTICE-dictionaries.txt`.

### README — Thanks (`0.1.60`)

The projects and studies Lapacho learned from, and what it owes each one.

### Desktop — Mermaid 11 (`0.1.60`)

Diagrams are drawn by Mermaid 11.17.2 instead of 10.9.6. The old one carried
ELK, a layout engine whose licence does not mix with the GPL, and had three
published security advisories, all fixed in the new one. A `flowchart-elk`
diagram is now laid out by the ordinary engine.

### Lapacho is now under the GPL (`0.1.60`)

The core and the apps move from MIT OR Apache-2.0 to **GPL-3.0-or-later**:
whoever distributes a modified Lapacho has to share its source under the same
licence. Versions up to `0.1.59` stay under MIT OR Apache-2.0. What covers what,
plugins and dictionaries included, is in `LICENSING.md`.

### Dictionaries — the right licence in their notices (`0.1.60`)

The word lists come from hermitdave/FrequencyWords, whose code is MIT but whose
lists are CC BY-SA 4.0. Our notices said MIT for both. They now name the right
licence, credit the author and say what we changed. The dictionaries themselves
are the same files.

### Keyboard — see where your finger pressed (`0.1.59`)

As a finger lifts, a soft drop marks the exact point it pressed, strongest there
and falling off around it, and fades out in a quarter of a second. It shows how
near a key's edge you are tapping, which the lit key does not. Never in passwords
or private fields, and not on a phone with animations turned off; nothing is
stored. **KEY PRESS** in the app switches it off.

### Keyboard — the key that lights is the one that was typed (`0.1.59`)

When a tap near an edge is read as the key beside it, or as the space, that key
now lights up. Only the one under the finger did, so a word that came out right
looked like a mistake.

### Keyboard — a high tap on the space bar after a short word (`0.1.58`)

"no", "la" or "si" and a space that landed a little high came out as "nob",
"lan", "sib": the letter always won if any word went on that way. After a word
of up to three letters, a tap near the bottom edge of the last row now goes to
the space when the word is used far more than the ones that letter leads to.
The higher the tap, the more it takes. In simulated typing half or more of those
lost spaces come back, for at most one letter in 800.

### Keyboard — vibration no longer slows typing (`0.1.58`)

In `0.1.57` each key waited for the phone's vibrator to answer before typing its
letter, which made the keyboard too slow to use on a real phone. Vibration and
sound now run on their own, and a key pressed while the last buzz is still being
asked for goes without one.

On Android 8 to 12 vibration now follows the phone's touch vibration switch, as
it already did on later ones.

### Keyboard — the key sound is our own (`0.1.58`)

On at least one phone the sound switch did nothing, with nothing muted: the
keyboard asked Android for its key click and Android stayed silent. It now plays
a short click that comes with the app, the same for every key. **KEY PRESS** says
when the phone is muting it, which Do Not Disturb and a system volume of 0 do even
if the ringer looks normal, and ticking a box plays what it turns on.

### Keyboard — *Learn my taps* helps sooner (`0.1.58`)

Each key used to wait for 30 taps of its own, so the ones you seldom use stayed
where they are drawn. Now, after about 100 taps in all, a key with few taps follows
what your other keys have in common, such as tapping high, and its own taps take
over as they come. It uses the numbers already stored; nothing new is kept.

### Keyboard — hold ↵ for the other things it could do (`0.1.58`)

It opens a row with what the key can do in that field: a line break, the field's own
action (search, send, go, done), the previous (⇤) and next (⇥) fields. Lift the
finger and tap one; a long press never sends anything by itself. A small mark on
the key says there is more than the tap does.

### Keyboard — rounder keys (`0.1.58`)

Keys are drawn with round ends instead of nearly square corners. Only the
drawing: what each key catches is the same, corners included.

### Keyboard — small fixes (`0.1.58`)

- The system log no longer gets the length of each word typed or how long its
  suggestions took. It never held the letters, since `0.1.57`.
- *Learn my taps* no longer closes the keyboard when a corrected word has letters
  of two layouts, such as Spanish and Hebrew.

### Keyboard — more room between the keys (`0.1.57`)

Keys are now drawn 8 dp apart instead of 4, and ↔ in the `⋯` row steps
4 → 8 → 12. Only the drawing changes: the keyboard is as tall as before, and a
tap in the gap still types the key it is nearest to.

Changing the key height no longer leaves the bottom row under the system's
navigation bar until the keyboard is closed.

### Keyboard — in a password, a tap between two keys types nothing (`0.1.57`)

Behind the dots you cannot see a wrong letter. In password and PIN fields a tap
on the line between two keys is now refused: the keys it was between,
two or more, light up for a moment, the strip says "Between keys: tap
again", and the phone gives two short ticks if vibration is on. Space, ⌫, ⇧ and ↵ always work.

### Keyboard — vibration and sound have their own switches (`0.1.57`)

**KEY PRESS** in the app turns each on or off; sound no longer depends on
the phone's touch sounds. Vibration starts on, sound off; with touch vibration off
in the phone's settings Android allows none, and the app now says so. No sound with the phone in
silent or vibrate mode, and every key sounds the same.

### Keyboard — ↵ does what the field asks (`0.1.57`)

In a search box ↵ searches; elsewhere it goes, sends, moves to the next field
or finishes, and the key shows which (⌕ → ➤ ⇥ ✓). Before, it only ever typed a
line break. A field of several lines keeps its line breaks.

### Keyboard — fixes from the audit of `0.1.57`

- *Learn my taps* cut a password typed in an ordinary field at its digits and
  symbols and counted the pieces that were words. A word now counts only with
  three letters or more, on its own between spaces and normal punctuation.
- A wrong letter hit in the middle of its key is a spelling mistake, not a slip,
  and no longer moves a border.
- Nothing of Lapacho is copied when moving to a new phone.
- A full disk no longer closes the keyboard while it is learning.

### Keyboard — *Learn my taps* learns from the whole corrected word (`0.1.57`)

Until now only a letter deleted and retyped at once counted as a slip. Now going
back over a finished word, deleting it whole or taking the strip's correction
counts too: the word as it was is compared with the word it became, and each
letter that landed on the key next door teaches that pair of keys. Both words
stay in memory only until the next word starts; the file holds the same numbers per key
as before. Nothing is learned if the new word is not a known one, or is not
the same word better typed.

### Keyboard — a high tap no longer pastes a clip (`0.1.57`)

There is now a 10 dp gap between the paste strip and the row of keys under it.
A tap in the gap types the key below it, where it used to paste a whole clip.

### Keyboard — what you touch is what you type (`0.1.57`)

The middle of a key is now always that key, whatever the word, the language or
*Learn my taps* say: before, a border moved by learning could bring the zone
where the word decides as far as the key's centre. And a password field that
"show password" turns into a plain one stays private, also empty or with the
cursor at the start: no reading of taps, suggestions, history or learning there.

### Keyboard — a doubtful tap goes to the commoner letter (`0.1.57`)

Between two keys there is a strip, up to an eighth of a key wide, where a tap
could be either. It now goes to the letter Spanish and English use more, until
*Learn my taps* knows better. The rest of each key does not change, the drawn
keys do not move, and letters under 1 % (w, k, x, q, z, j, ñ) lose nothing. In
simulated typing, misses drop by 5 to 9 %. Off in private fields, addresses and
emails.

### Keyboard — it can learn where your taps land (`0.1.57`)

**Learn my taps**, in the app: off by default, on for 7 days after a screen
that says what is stored and asks. While it is on, the keyboard measures how
far from each key's centre your finger lands and moves the invisible border
between keys to match; the drawn keys stay put. The angle you see the phone
at and the way your thumb rolls show up as a steady offset per key, so no
camera or sensor is involved. A key starts to move after 30 taps, and never by
more than a quarter of a key.

What is stored, on the phone only: per key, and per pair of keys mixed up, a
count, the average offset and the spread. Never text, words, order or times,
and nothing from password or private fields. The app shows all of it, pauses
it and deletes it; a red bar over the keyboard says it is on. This changes
what Lapacho promises: with the mode on, it does keep how often each letter
was typed. See `docs/DECISIONS.md`.

### Keyboard — "blockchain" keeps its C (`0.1.57`)

A low tap on c after "block" was read as the space bar, because no word in the
dictionaries went on from there. "blockchain" is now in the Spanish one, which is
part of the app. The keyboard never removes a space that is already typed. If it
reads a tap wrong, delete what it typed: the same tap again types the key you
touched.

In a password or private field, a key is now always itself: the word-based
reading of a tap is off there.

### Keyboard — typed letters no longer reach the system log

When a tap near an edge was read as the key beside it, the keyboard wrote both
letters to logcat (since `0.1.56`). It logs neither now, and a test fails when
a log call writes a value nobody has reviewed.

### Desktop — one Lapacho at a time (`0.1.57`)

Opening Lapacho while it is already running shows the running window instead
of starting a second process; before, each launch added one more, all
watching the clipboard and each with its own tray icon. Image icons in the
tray get a 1 px grey frame, so a dark image no longer vanishes into a dark
panel.

### Keyboard — a tap read by the word it continues (`0.1.56`)

A tap near the edge of a letter key that no word can follow is read as the key
across that edge when the word says so: a low tap on b or n right after a
complete word (`hola` + b) is the space bar, a tap on the left edge of p after
`c` is the o. A word that can still go on with the key typed, and any word the
dictionary lacks, is never touched. Keys default to 50 dp — 54 turned out
too tall — and ↕ in the `⋯` row steps 46 → 50 → 54. The `⋯` row also gets ↶,
undo: Ctrl+Z to the app, so the field's own undo takes back what was typed,
pasted or deleted (a field without an undo ignores it).

### Keyboard — taller keys, wider space bar (`0.1.55`)

Keys are taller (54 dp, was 46) and their height is a choice: hold the comma,
now `, ⋯`, and ↕ steps compact (46) → normal (54) → large (62), kept for every
app. ☺, 🌐 and 🎤 moved from the bottom row to that same `⋯` row, so the
space bar grows from 40 % of the row to about half and stops landing on B.

### Keyboard — default phrases (`0.1.54`)

After a finished word, the strip offers up to three phrases that usually
follow it — `buen ` → *día*, `buen día ` → *¿cómo estás?*, `gracias por ` →
*todo* — ahead of the clips, and tapping one chains to the next. They come from
a fixed table, Spanish and English (about 100 and 65 contexts), the same for
everyone: nothing typed is stored, so this changes none of what the keyboard
promises about keystrokes. `PhraseBook` in `lapacho-predict`, a `phrases/<lang>.txt`
asset per bundled language, format in `docs/DICTIONARIES.md`. A mistyped table
line never fails to load, it just never matches, so a test checks the shape of
every shipped line.

Also written down, not built: a *learning mode* for personal phrases
(`docs/DECISIONS.md`, "Learning mode"), awaiting a decision.

### Downloads — GitHub only (`0.1.53`)

The download page on web.fishman.work is retired: the APKs, plugins and
dictionaries are on GitHub Releases, and Obtainium already installed from
there. The app's *Getting started* step for Lapacho Voice now opens the README's
install section instead of that page.

### Desktop — skins (`0.1.53`)

The window takes its colours from the same `skin.toml` as the keyboard,
placed in the data folder; `[layout]` is the keyboard's only. See
`docs/USAGE_DESKTOP.md`.

### Keyboard — skins (`0.1.53`)

A `skin.toml` imported from the app (**Skin**) sets the keyboard's
background, key, text and accent colours and the order of the strip, the
keys and the action row; the strip can be left out, the keys and the action row (space, enter) can't. Parsed
and checked in `lapacho-core`, so desktop will read the same file. Android
only for now. See `docs/USAGE_MOBILE.md`.

### Security — dependency fixes (`0.1.52`)

TLS and HTML-sanitising libraries updated for published advisories:
rustls-webpki 0.103.16 and webpki-roots 1.0.10 (RUSTSEC-2026-0381/0382),
rustls 0.23.46 (RUSTSEC-2026-0346..0349), ammonia 4.2.4 (an XSS in the
sanitiser). No behaviour change (#100).

### Keyboard — opens again (`0.1.51`)

0.1.50 crashed as soon as the keyboard came up: recoloring a key still
expected the old background without the drawn gap. Fixed; checked on the
emulator that it opens and types.

### Keyboard — no more dead strips between keys (`0.1.50`)

Keys were spaced with margins, so the 4 dp between two keys or two rows
belonged to none: a fast tap landing there typed nothing. The gap is now
only drawn, and every point of the keyboard is a key. A second thumb on a
key already held ("ll") was ignored; it types too (#97). Not tried on a
phone yet.

### Keyboard — fast typing keeps up, and holding `.` for `?` stays put (`0.1.49`)

Every key used to refresh the strip right away: ask the app for the text
before the cursor, look the word up, redraw. Between two fast keys that
made the second feel late. The letter is still typed at once; the strip
now follows 80 ms later, once per burst (#94).

Holding `.` (or any key with alternates) opened a popup that took focus
from the field, and some fields hide the keyboard when they lose it: the
keyboard dropped on the way to `?`. The popup no longer takes focus (#93).
Neither tried on a phone yet.

### Plugins — *Fact check with my model* (`0.1.49`)

A new example plugin, `fact-check`: Fabric's `analyze_claims` pattern on
the server `terms-assistant` already points at (same settings file, same
model matching), and the model's report as a new clip: each claim, the
evidence for and against, a rating. The report is in the clip's language,
and ends saying it comes from the model's own knowledge: nothing is looked
up, so a confident detail can still be invented.

### Plugins — a result can replace its clip (`0.1.48`)

A plugin's result was always a new clip. **Replace this clip**, a box next
to Run on desktop and in a built-in's form on Android, puts the result in
the original's place instead, the same way an edit does: classified again,
name and pin kept, copied. Off by default. Android: built-ins only (not
*Analyse terms…*); a result that reads as a password is refused there.
Tried on the emulator (search and replace), not on a phone; desktop
builds and its tests pass, not clicked through.

### Android — edit a clip in place (`0.1.48`)

Holding a clip, in the keyboard's strip or the app's list, now offers
✏️ Edit before the plugins: the text in a box, and Save replaces the clip
with it, as on desktop since 0.1.47. Text that reads as a password is
refused, since the phone never keeps one; empty text too. Tried on the
emulator, not yet on a phone.
### Desktop — plugins show up without a restart, and the terms request says what it is (`0.1.48`)

The plugin list was read once, when the window first loaded, so a plugin
copied into the folder (or an edited one) needed Lapacho restarted. It is
read again every time a clip opens. The built-in *Analyse terms* is now
*Terms: request for my assistant* on desktop: it never analysed anything,
it builds the request to paste, and the name made it look like the
example plugin that does, *Analyse terms with my model*. Android keeps
*Analyse terms…*, which opens the share sheet.

### Plugins — *Analyse terms with my model* without a form (`0.1.47`)

The `terms-assistant` example asked for the endpoint, the model and the
token on every run, and the model had to be the server's exact id
(`Qwen3.6-35B-A3B` failed with "model not found"). It now reads them from
`terms-assistant.local.json`, written once next to the script, and `model`
can be any part of the id: `qwen3.8-27b` finds
`unsloth/Qwen3.8-27B-GGUF:Q4_K_M` in the server's `/v1/models`, and a name
that matches several, or none, gets the list back as the error.

Running a plugin also froze the window until it finished: the command ran
on the main thread, so with a model taking minutes, Run showed nothing and
each extra click queued one more request to the server. It now runs off the
main thread, and Run reads *Running…* and stays disabled until the result
or the error comes back.

### Desktop — edit a clip, and every button says what it did (`0.1.47`)

✏️ Edit in a clip's window turns its text into a box: Ctrl+Enter or Save
keeps the change, Esc or Cancel drops it. The edited clip replaces the
old one, keeps its name, pin and vault, and is classified again — a clip
edited into a password is masked, and leaves the disk under Paranoia.
Masked clips can't be edited.

Copy, delete, pin, vault and 🔒 now show a short line at the bottom of
the window, and an error when they fail instead of nothing. A plugin
shows its name while it runs; its result is copied, shown in the window
and announced. Plugin results also respect the secrets you taught.

### Terms — a verdict first (`0.1.47`)

The request for your assistant now asks for a header before the analysis:
🔴 *Cuidado*, 🟡 *Revisalo* or 🟢 *Nada raro*, and the worst points in a
line each (or why it looks safe), then the full analysis.

### Desktop — dictation shows itself (`0.1.46`)

Holding Ctrl+Shift+Alt+D used to show nothing, with or without Lapacho's
window open. A small window at the bottom of the screen now shows a
waveform of what the microphone hears, then "Copied: …" with the text (or
why nothing was), and closes after a moment. It never takes the focus:
Ctrl+V still pastes where you were typing.

### Android — the plugins carry Lapacho's version: Obtainium stops nagging (`0.1.45`)

Lapacho Terms and Lapacho Voice had versions of their own (0.1.2), so
Obtainium could never match an installed plugin to a release tag and kept
offering the same update; their links had version detection off. They now
take Lapacho's version (`0.1.45-setup`, versionCode 46) and the links
leave version detection on. A plugin already added to Obtainium keeps its
old setting: turn *version detection* on in its settings, or remove it and
add it again from the link.

### Android — a first-run checklist (`0.1.45`)

Lapacho's screen starts with the steps Android won't let an app take by
itself, each ticked when done: turn the keyboard on (opens the right
Settings page), make it the default (opens the keyboard picker), and,
optional, get Lapacho Voice for dictation (opens the download page, or
*Not now*). The ticks are read from the system each time, so turning the
keyboard off brings its step back. Once all are done, it is gone.

### Android — Lapacho Voice 0.1.2: the phone's recognizer, if you want it (`0.1.45`)

When the phone has a recognizer that works offline (Google's, on most
phones; Android 12 or later), Voice offers it instead of downloading
Parakeet — labelled for what it is: on the phone, but another app's code,
not sovereign. Never chosen for you, and Parakeet is one tap away. One
that sends the audio to a server is never offered.

### Android — Lapacho Voice 0.1.1: the model import shows its progress (`0.1.44`)

Unpacking the model takes minutes on a phone, and the window only said
"Importing…": it looked stuck. It now shows a percentage, keeps the screen
on while it runs (with the screen off the phone sleeps and the import
stalls), and leaving the window and coming back shows the import still
running instead of offering it again. A *Download model* button opens the
model file in the browser, so there is no URL to type.

### Desktop — search & replace says where to look (`0.1.44`)

On a Markdown clip, a search that finds nothing now says "No matches in
the raw text — check 📝 Raw": the plugin searches the text, not what the
view draws, and a quote's bar or a list's dots have no character behind
them.

### Android — dictation, Lapacho Voice (`0.1.43`)

A new app beside Lapacho, `lapacho-voice-plugin-0.1.0.apk`: the keyboard
shows 🎤 when it is installed (never in a password field), the 🎤 opens a
small window, you hold its button and speak, and the text comes back first
in the keyboard's strip. The keyboard still has no microphone permission:
Android lets only the app on screen record, so Voice records, puts the text
on the clipboard and closes. Same recognition as the desktop
(`lapacho-voice`, through its own bridge). The model is imported once from
the `.tar.bz2` sherpa-onnx publishes. Tested on the emulator end to end; not
yet on a phone.

### Desktop — dictation (`0.1.43`)

Hold **Ctrl+Shift+Alt+D**, speak, let go: the text is on the clipboard and
in the history. Recognized on the computer by Parakeet TDT 0.6B v3
(sherpa-onnx), the model `speech-eval` chose: 3.6 % word error in Spanish,
25 languages, seven times faster than the next one. The model is imported
by hand (640 MB, `docs/USAGE_DESKTOP.md#dictation`), loaded while you speak
and dropped after; the audio stays in memory and is zeroed. New crate
`lapacho-voice`, the part Android will share. Tested with the laptop's own
microphone, which sits at +0.21 instead of zero: uncorrected, the model
heard nonsense, so every recording is centred first.
### Plugins — Fabric examples (`0.1.43`)

Two example plugins run [Fabric](https://github.com/danielmiessler/fabric)
patterns on a clip with the model set up in `fabric --setup`:
`fabric-summarize.json` (one pattern, fixed) and `fabric-pattern.json` (any
pattern by name). A new test loads every example, since a broken one is
skipped without a word.

### Desktop — a plugin's result is shown (`0.1.43`)

Running a plugin saved its result as a new clip at the top of the list, but
behind the open clip's window, which kept showing the original: it looked as
if nothing had happened. The window now switches to the new clip.

### Sync — envelopes expire (`0.1.43`)

Every envelope carries an expiry, bound to its ciphertext. A clip waits in the
mailbox a week for the other devices; a credential or secret no longer than
it stays on the sending device's disk, counted from when it was copied, and
one already past that doesn't go out. Whoever pulls next deletes what has
expired, so the server is a hand-off, not an archive. Verified against
rclone's WebDAV. The design now states the post-quantum position: sync is
symmetric end to end, and any public-key crypto added later must be hybrid
(ML-KEM, ML-DSA).

### Sync — a WebDAV folder as the mailbox (`0.1.43`)

`lapacho-sync` gains its first network transport, behind the `webdav`
feature so the keyboard app doesn't carry an HTTP client: any WebDAV folder
the user runs (Nextcloud, `rclone serve webdav`) holds one file per sealed
clip, `<chain id>/<sync id>.json`, created on first send. Tested against
rclone 1.68.2 in Docker: two devices exchange a clip, the same clip twice is
one file, a wrong password is an error rather than an empty mailbox, and the
stored files hold only ciphertext. Envelopes don't expire on the server yet.

### Sync — the core, without a network yet (`0.1.43`)

`lapacho-sync` now does the whole round trip in memory: a chain created on
one device and joined on another with 24 words (BIP-39, Brave-style), the
same `PersistLevel` rule that guards the disk deciding what may leave
(`may_sync`), clips sealed with AES-256-GCM under the chain's key with the
header bound to the ciphertext, and the receiver classifying the content again
and keeping the stricter verdict. Tests prove two devices exchange a clip, a
transport never sees plaintext, and a secret passes only at the level that
allows it. No app uses it yet; the WebDAV transport and *Lapacho Sync* on
Android come next.

### Android — the history in lapacho-core (`0.1.43`)

The phone's history, learned words and keyboard preferences now live in
lapacho-core's store (Rust, the same code as desktop) instead of a store
written in Kotlin, which is gone. Items get the keyed content id desktop uses,
so the same clip has the same id on both — what sync will need. The master key
is wrapped by the Android Keystore key, as the rows used to be. On first start
the old store is imported once (items with their times, learned words,
favourite emoji) and deleted. A clip's raw content is no longer held in memory
for the strip: it is read from the store when pasted.

### Android — a release key, and no registration with Google (`0.1.42`)

**The APKs are now signed with a release key** (`CN=Quebracho Digital`,
certificate SHA-256 `9979b925…489a`, full in the README) instead of the debug
key every build carried until now. Android installs an update only over the
same key, so **this one does not install on top of 0.1.41 or earlier:
uninstall first** — which wipes the history and the learned words, once. The
Lapacho Terms plugin changes key too, as 0.1.2: uninstall 0.1.1 first.

The README says why Lapacho won't register with Google's developer
verification (an ID, a fee and the signing key's details, required on
certified phones from 2027), and how to install it anyway: Obtainium, the APK
by hand, phones without Google's certification, or Android's advanced flow.

### Lapacho Terms 0.1.1 — pick the model from the server's list (`0.1.41`)

**Choose from the server**, next to the model field, asks the server for the
models it serves (`/v1/models`, which llama.cpp, Ollama and LM Studio answer)
and puts the one you pick in the field, instead of typing its id.

### Android — plugin apps, and Lapacho Terms (`0.1.40`)

A plugin that needs what Lapacho must not have, the network above all, is now
an app of its own. Lapacho lists installed plugin apps next to the built-ins,
hands them the clip's text and keeps what they return as a new clip; masked
clips never reach them. The first one is *Lapacho Terms*: it sends the
*Analyse terms* request to a model you run (llama.cpp, Ollama, LM Studio) or
the text to a Drupal site with `ai_provider_universal_terms`, and shows its
progress while it works. Releases ship it as a second APK, signed with the
same key. The request's words moved to `lapacho-core/src/terms_request.txt`,
shared by the built-in and the app, unchanged.

### Desktop — analyse terms with your own model (`0.1.40`)

A plugin may now run up to ten minutes (`timeout_secs`, 30 seconds by
default), and gets Lapacho's path in `LAPACHO_BIN` so it can build on a
built-in. The new example `terms-assistant` uses both: it sends the *Analyse
terms* request to a model you run (llama.cpp, Ollama, LM Studio) and keeps
its report, or posts the text to a Drupal site with
`ai_provider_universal_terms`, which checks every quote against the text.

### Analyse terms before accepting them — a built-in plugin (`0.1.39`)

Copy the terms or the privacy policy, run **Analyse terms** on the clip, and
Lapacho builds a request for the AI assistant you already use: 19 kinds of
clause to look for (arbitration, unilateral changes, data sharing, the
licence over your content…), a severity for each, quotes copied verbatim,
and the text fenced with a random token so the assistant is told never to
take instructions from it. On Android the share menu opens to pick the
assistant; on desktop it is a new clip to paste. Lapacho sends nothing
itself. The categories come from a separate evaluation set, `terms-eval`.

### Plugins — a guide, and examples (`0.1.39`)

`docs/PLUGINS.md` explains how to write one (the JSON fields, standard input
and output, parameters as environment variables, the 30-second limit, what
happens to the output) and how to add a built-in. `plugins/examples/` has
three to copy. It also says plainly that `max_chars`, `max_words` and
`applies_to` are read but not enforced.

### Android — ñ next to l, accents on the vowels, no dead key (`0.1.38`)

The ´ key at the end of the middle row is gone. It was a physical Spanish
keyboard's dead key, and it ended up where every phone keyboard puts ñ (AOSP's
Spanish layout, Gboard, SwiftKey, iOS). ñ is a key again, after l, and
accents are on each vowel's long press (á on a, ü with ú on u). The
dictionary decides: Spanish's header says `#keys ñ`, so with Spanish removed
the row goes back to nine keys, and English, Italian and Portuguese still
share the layout with it. Typing a word without its accent still works, and
the strip offers it accented.

### Android — Portuguese, French, German and Russian dictionaries (`0.1.38`)

Four more official dictionaries: Brazilian Portuguese and French
(AZERTY), German (QWERTZ, with ä ö ü as keys and ß on s), and Russian
(ЙЦУКЕН, ё on е). With Hebrew they bring 🌐 into play. Every official list now
comes out of one script, `dictionaries/build.py`, which rebuilds the
existing ones byte for byte. The subtitles' missing accents are mended per
language (`voce` → `você`, `deja` → `déjà`), with a cut set low enough that
real pairs (`e`/`é`, `wurde`/`würde`) survive. The engine folds a capital
accent now (`Á` used to stay accented), and ё as е. A dictionary's long
press can sit on any lowercase letter, not only a–z.

### Releases — no `.sha256` next to the dictionaries (`0.1.38`)

A release carried a `.dict.sha256` beside each dictionary, and the phone's file
picker, which sorts by name, put it right under the `.dict`; picking it gave
*Not a Lapacho dictionary*. The dictionary's name already carries its hash and
the app checks the full one on import, so only the APK keeps its `.sha256`.

### Android — Italian and Hebrew dictionaries (`0.1.37`)

Two new official dictionaries, from the same subtitle frequency lists as
Spanish and English. Import them from the download page under LANGUAGES →
ADD. **Italian** types on QWERTY next to Spanish and English, with è é à ì ò ù
on long press. The list's missing accents are mended: `perche` becomes
`perché`, `piu` becomes `più`. **Hebrew** brings its own layout, the Israeli
standard, so 🌐 shows up. The engine reads a final letter as its regular form
(`שלומ` completes to `שלום`), and swipe treats ם and מ as two different keys.
The strip still reads left to right.

### Android — a keyboard layout per language, and 🌐 to switch (`0.1.37`)

A dictionary can bring its own letter keys: `#rows azertyuiop qsdfghjklm
wxcvbn` in its header makes French type on AZERTY. Languages on the same
keys stay mixed as before (Spanish and English share QWERTY), and when the
active dictionaries need more than one layout a 🌐 key appears next to ?123
to cycle through them. Each layout suggests, corrects and swipes with its
own dictionaries only. Hebrew, Arabic and other scripts are next: their rows
already load, matching and the strip don't handle them yet.

### Android — a third of the memory per language, up to six languages (`0.1.37`)

The keyboard kept two separate strings per dictionary word; it now keeps
every word in one buffer. Spanish and English together went from 6.0 to
2.1 MB of heap on the laptop, and load slightly faster. With that, up to six
languages can be active at once (was three).

### Desktop — "About Lapacho…" in the tray (`0.1.37`)

A tray entry above the version line opens the desktop's own About dialog:
version, licence (MIT OR Apache-2.0), authors, and links to the source and
the releases. It is the toolkit's dialog (GTK on Linux), not a window of ours.
The workspace's `repository` now points at `quebracho-digital/lapacho`.

### Android — fast typing no longer turns into swipes (`0.1.36`)

Since swipe typing, a fast tap whose thumb slid most of a key as it lifted was
taken for a swipe: the key typed nothing and the "swipe" decoded into a stray
word ("hola" typed fast came out as "h op l as"). A press now becomes a swipe
only after 100 ms down, and never within 350 ms of the last key, as on AOSP's
keyboard. A real swipe is unchanged; its trail just starts a moment later.

### Desktop — which version is running (`0.1.36`)

The window's header shows the version on the right (`v0.1.35`), and the
tray menu ends with a greyed-out `Lapacho 0.1.35` under a separator — the
quickest way to tell which of several installs is the one up.

### Desktop — the version follows the release (`0.1.36`)

Desktop stayed at 0.1.0 while Android went through thirty releases, so a new
`.deb` or `.msi` didn't read as an upgrade. Its version is now the workspace's,
the release's numbers without the suffix (`0.1.35-plugins` → `0.1.35`;
semver would sort the suffixed one first, and MSI takes only numbers), and
`tauri.conf.json` no longer carries a second one. The Android release
workflow fails when the two differ, so a bump can't forget either. The
installers attached to v0.1.35 were built before this and say 0.1.0.

### Android — search and replace on a held clip (`0.1.35`)

Holding a clip — in the app's list or in the keyboard's strip — offers the
built-in plugins, the same Rust code desktop runs (`run_builtin_with`, shared
by `lapacho plugin <id>` and the bridge). A form asks for the plugin's values;
the result is saved as a new clip. From the keyboard the hold opens the app on
that form and goes back to the field afterwards, where the result heads the
strip. A refusal ("No matches", a bad regex) says why and reopens the form
with what was typed. Masked clips don't open plugins. Desktop's
external-command plugins stay on desktop: an Android app can't run binaries
of its own. Checked on the emulator: from the list, from the strip (back to
the field with the result first), tap still pastes, no-match and cancel.

### Android — ⌫ above ↵, where every other keyboard has it (`0.1.35`)

⌫ now ends the last row of letters (and of symbols), above ↵, instead of
sitting in the bottom row between `.` and ↵. The ´ key moves to the end of the
middle row, where a Spanish keyboard has ñ, and the space bar takes the room ⌫
left. The emoji layer gets its own ⌫ at the end of the tabs. A swipe no longer
starts on ⇧, ´ or ⌫, so a held ⌫ keeps deleting even if the finger drifts.

### Desktop — search and replace, and plugins that ask for values (`0.1.35`)

Plugins can declare `params`: the window shows a field (or a checkbox) for
each before running, and the command gets the values as `LAPACHO_PARAM_<NAME>`
environment variables — never as arguments, like the clip itself on stdin.
A value for a parameter the plugin does not declare is refused.

The first plugin to use them is built in: **Search and replace**, literal or
with a regular expression whose groups the replacement can use (`$1`). It runs
as `lapacho plugin replace`, the app's own binary, so it goes through the same
process boundary, timeout and sanitizing as any plugin and needs no `sed` or
interpreter on Windows or macOS. A plugin file cannot take a built-in's id.
A failed run now says why next to **Run** (a bad regex, "No matches") instead
of doing nothing.

The clip window (⤢) gets **‹ ›** to step to the previous and next clip without
closing it, and opening or closing it is deferred one frame: swapping the
window from inside its own click dropped handlers that same click was still
bubbling to.

### Desktop — the packages install `lapacho`, like `install.sh` does (`0.1.35`)

The Linux packages installed the binary as `/usr/bin/lapacho-desktop` (the
Cargo crate's name), while `install.sh` installs `~/.local/bin/lapacho` with
an autostart entry. Installing the `.deb` over a script install left both
running, two tray icons on the same history. `mainBinaryName` makes every
bundle install `lapacho`. Upgrading from a script install: remove
`~/.local/bin/lapacho` and `~/.local/share/applications/lapacho.desktop`,
keep the autostart entry (it runs `lapacho`, now the packaged one).

### Android — `abc` on the emoji layer goes straight back to the letters (`0.1.35`)

The key reads `abc` on both the numbers and the emoji layer, but it still
did what `?123` does — numbers, or letters if already on the numbers — so
from the emoji it went to the numbers first. It now goes to the letters
from anywhere that is not the letters.

### Android — swipe typing (`0.1.34`)

Drawing a word across the letters types it: the keyboard follows the finger,
draws the line, and when the finger lifts types the best word with a space
after it — and one before, if it would otherwise stick to the last word. The
two runners-up wait in the strip; tapping one swaps it in. Shift applies to a
swiped word as to a typed one. A press becomes a swipe once the finger moves
0.7 of a key, so a tap that drifts still types its letter, and a second finger
before that is rolled typing, not a swipe.

The decoder is ours, in `lapacho-predict` (see `docs/DECISIONS.md` for why not
a library): the finger's line against the line through each word's keys,
weighed against the word's frequency, among the words that start and end
near where the swipe did. ~4 ms per swipe on the emulator. Nothing about the
line is kept. Off in private fields, while searching and on the other layers.
Checked on the emulator: `hola gracias cuando que` swiped, taps unaffected,
`casa` swapped for `cada` from the strip.

### Desktop — pinned items in their own tray section; the icon shows the latest copy (`0.1.33`)

The panel icon turns into the thumbnail of the last image copied, but it
took the first item of the list as sorted for display, where pinned and
vaulted items come first. With anything pinned, a copied image never reached
the icon. It now follows the item with the newest timestamp.

The tray menu also separates the two groups: pinned and vaulted items on top,
a separator, then the rest in the order they were copied.

### Android — English comes with the app, and any language can be removed (`0.1.32`)

The APK now carries English next to Spanish (+570 KB), both on by default,
so nobody has to download a file to write in English. **IDIOMAS** can remove
either — Spanish included — for someone who writes in only one; **Agregar**
offers a removed one back without a file. A removed bundled language is a
`<lang>.off` mark in the dictionaries folder, which the keyboard already
watches. Importing a bundled language replaces the bundled list instead of
doubling it (a phone that had English imported keeps exactly one English).
Up to three languages at once — the old memory ceiling of one bundled plus
two imported — and at least one. Removing Spanish takes ñ off the `n` with
it: that alternate comes from the Spanish dictionary's header. Checked on
the emulator: remove, add back, refuse the last one, English-only
suggestions (`th` → the, that, this).

### Android — favourite emoji (`0.1.31`)

Hold an emoji and a chip offers to add it to the ⭐ tab; hold one that is
already there and it offers to remove it. Favourites go first, newest first,
then the common 30. Same shape as learning a word — a deliberate hold and a
confirming tap — and nothing is stored that was not asked for, which is why
there are still no "recents". Each group of the grid now starts a row of its
own, so a tab brings its group to the top instead of the tail of the one
before. Checked on the emulator: add, survive a reinstall, remove.

### Desktop — the tray shows your history again after a restart

Since the tray stopped reading the database on every capture (2026-08-05,
below), it started empty on each launch and only listed what was copied in
that session — the bug fixed on 2026-07-20 came back without anyone deciding
it. The session buffer is now seeded once at startup with the 25 most recent
saved items (kept ones first); each capture still rebuilds the tray from
memory only, so the latency measured on 2026-08-31 is unchanged.

### Android — every emoji, and a search for them (`0.1.30`)

The emoji layer had 30 fixed ones. It now has every emoji the phone's font
can draw (1 922 in Unicode 18.0, without skin-tone variants), in a scrolling
grid with a tab per group; the old 30 are the first tab. 🔍 searches them by
name or keyword in Spanish and English, from Unicode's own CLDR annotations:
`mate` gives 🧉, `bandera argentina` 🇦🇷. Whole words rank before parts of
words, so `mate` is not first the `materna` of 🤱. The list ships in the APK
(`emoji.tsv`, 150 KB, built by `tools/gen_emoji.py`) and is read on the first
open of the layer, not on the keyboard's cold start. Checked on the emulator:
the grid, the tabs, and a search typed on the keys that put 🧉 in the field.

### Android — holding backspace deletes words, one at a time (`0.1.29`)

Held ⌫ used to delete a character every 55 ms, which overshoots by the time
the finger lifts. Now, after the same 400 ms, it deletes the word before the
cursor (with the spaces after it) and then waits 400 ms before the next one,
vibrating on each: the pause is the chance to stop. A tap still deletes one
character. Checked on the emulator: held 1.1 s, `uno dos tres cuatro `
became `uno dos `, nothing more on release.

### Android — fast typing no longer drops keys (`0.1.28`)

Fast typing rolls: the next finger lands before the last one lifts, so a
whole word is one touch gesture. Reproduced on the emulator with real
multi-touch events (`sendevent`, each key down before the previous one up):

- `estoyprobando` came out as `estoyprob`, every time. Keys with a long
  press (`a` → `@`, `n` → `ñ`, shift, `.`) stayed down long enough under
  rolling to open their alternates row, which then swallowed the rest of the
  word.
- A word started with shift lost every letter: after the capital the whole
  keyboard was rebuilt, taking the key under the next finger with it.

Keys now type on release or as soon as another key goes down, whichever
comes first — a rolled key is a tap, never a hold, and letters stay in the
order they were pressed. Shift and the dead accent redraw the labels in
place instead of rebuilding the rows, and a key reads shift when it is
typed, not when it was drawn. After the fix all four patterns type intact;
holding `a` still opens `@`, holding ⌫ still repeats, holding shift still
locks.

### Desktop — builds for Windows and macOS in CI

- `.github/workflows/desktop-build.yml` builds and tests the desktop app on
  Linux, Windows and macOS and keeps the installers (`.deb`, `.rpm`,
  AppImage, `.msi`, `.exe`, `.dmg`). Unsigned. On a `v*` tag they are
  attached to that release, next to the APK (first time: `0.1.27-idiomas`).
- `keyring` was declared as a Linux-only dependency while `keystore.rs` uses
  it everywhere, so the app could not compile anywhere else. It is now a
  plain dependency with every platform's backend enabled.
- `tauri.conf.json` ran trunk through `env -u NO_COLOR …`, which does not
  exist on Windows. The prefix only mattered for shells that export
  `NO_COLOR=1` (trunk wants `true`/`false`); `install.sh` and the README
  already drop it at the call site, so the config runs plain `trunk`.
- The first run failed on all three: the tests ran before trunk had built
  `ui/dist`, which `generate_context!` embeds (they now run after the build),
  and the `sigwait` shutdown handling used `libc`, declared for Linux only.
  `libc` is now a unix dependency (macOS has the same calls); Windows, with no
  POSIX signals, gets no-ops and closes through the tray.
- Windows then failed in the tests: page locks are not reference counted, so
  two locked regions sharing a page unlocked each other on drop (a panic
  inside `region` on Windows, silent on Linux). `Cipher` and `LockedRing` now
  own whole pages.

### Releases on GitHub

- Every version is now a GitHub release, tagged `v<versionName>`, with the
  APK, the official dictionaries and their SHA-256. A pushed tag builds it in
  GitHub Actions (`.github/workflows/android-release.yml`); a tag already
  released from the build machine is skipped. Both sign with the same key, so
  either APK installs over the other.
- The first CI build came out signed with a different key: Gradle ignored the
  keystore decoded to `~/.android/`. The debug signing config now takes an
  explicit path (`LAPACHO_DEBUG_KEYSTORE`), and the workflow refuses to
  publish an APK whose certificate is not `beeb0d4c…` (full SHA-256 in
  `apps/mobile/android/README.md`). Verified on a test run: right key, check
  passes. `v0.1.27-idiomas` is not released yet.

### Android — the app speaks English too (`0.1.27`)

- **Every text the app and the keyboard show is a string resource**, in
  English (`values/`) and Spanish (`values-es/`). The app follows the
  phone's language; on Android 13+ it can also be set for Lapacho alone in
  Settings → Apps → Lapacho → Language (`locales_config.xml`). Any language
  other than Spanish falls back to English.
- Dictionary import errors are thrown as `UserError(stringRes, args)`: the
  parser has no Context, so the screen showing the error picks the language.
- **The keyboard follows the per-app setting too.** Android applies it to
  the app's activities but not to the IME service, which kept the phone's
  language: with the emulator in English and Lapacho set to Spanish, the key
  still read `space`. The IME now reads `LocaleManager.applicationLocales`
  when it builds its view and takes its texts from a context in that locale.
- **Counts are plurals** (`1 palabra`, `2 palabras`; "Se borra la palabra
  aprendida" for one), in both languages.
- Checked on the emulator with `cmd locale set-app-locales`: the main screen
  in `en` and in `es`, and the keyboard's space key (`space` / `espacio`, by
  screenshot over Settings' search box) with the phone in English.

### Android — punctuation sits on the word after a suggestion (`0.1.26`)

- **A suggestion's space no longer strands the punctuation.** Tapping a
  suggestion commits the word plus a space, so a comma typed next came out
  as `hola ,`. Now a closing mark (`, . ? ! : ;`) typed right after a
  suggestion replaces that space and puts it back after itself: `hola, `.
  Marks in a row stay together — `hola?! `.
- Only the space the keyboard added moves. One typed by hand, a delete, an
  enter or a new field clears it, and the character before the cursor must
  still be a space, so a moved cursor never loses anything else.

### Android — numeric fields open on the numbers, and stay there (`0.1.25`)

- **A numeric field opens on the numbers layer.** A field that declares
  itself a number, a phone or a date (`TYPE_CLASS_NUMBER`, `_PHONE`,
  `_DATETIME`) — a bank transfer amount, a PIN — no longer makes the user
  find **?123** first. Checked in the emulator on an `<input type=number>`:
  the keyboard came up on the digits and `1234` typed straight through.

- **And it no longer jumps back after every digit.** `0.1.19` made every
  keyboard session start on the letters, and treated
  every call to `onStartInputView` as a new session. Some apps restart the
  input on each change to the field — one that reformats what is typed, a
  search box that re-queries — and Android reports that as `restarting` on
  the same field. On those, each digit typed on **?123** threw the keyboard
  back to the letters. The reset (layer, shift, pending accent) now happens
  only when `restarting` is false: a new field still opens on the letters.
- Reported from a real phone, on a banking app's transfer amount. Neither the
  Settings search box nor Chrome's address bar restart the input, so the
  emulator could only confirm that the numbers layer holds and that a new
  field still resets. Confirmed on the phone, in the banking app, with the
  published `0.1.25`.

### Android — spell correction, offered and never imposed (`0.1.24`)

- **`Predictor::correct`** in `lapacho-predict`. Candidates one edit away —
  insertion, deletion, substitution, or two letters swapped, the commonest
  slip on a phone (optimal string alignment distance) — or two if nothing is
  one away; nearer first, then more frequent. `graicas` → gracias, `cuadno`
  → cuando, `thnaks` → thanks, `definately` → definitely.
- **Words that are words are left alone.** The subtitle-derived lists carry
  typos (`qeu` is in the Spanish one), so a known word is corrected only
  towards a neighbour ×1000 more frequent: `qeu` → que, but `perro` (×37 to
  `pero`), `vaca`, `nadia` stay. Short words (< 3) are never corrected.
- **Fast enough for every keystroke.** Only words sharing the first letter
  are scanned, and a 32-bit mask of each word's letters bounds the distance
  from below — one edit moves at most two bits — so most are skipped without
  building a table. 0.03–1.3 ms on the laptop against 84 000 words;
  ≤ 6.3 ms per keystroke on the emulator including completion (it was ~4 ms
  on the laptop before the mask).
- **In the IME, only when nothing completes the word**, and as chips: tap
  one and it replaces the word; keep typing and nothing changes. No
  rewrite-on-space autocorrect, by decision (`docs/DECISIONS.md`). The learn
  chip still follows for a word nothing matches.
- `crates/lapacho-predict/tests/real_typos.rs`: 23 real typos in Spanish and
  English against the shipped dictionaries, nine real words that must not be
  corrected, and a time budget.

### Android — importing a dictionary on a real phone (`0.1.22`, `0.1.23`)

- **The import crashed on a Pixel and passed on the emulator.** The file was
  read on the main thread and only our own validation errors were caught, so
  anything the storage provider threw closed the app. `0.1.22` reads it on a
  worker thread behind a "Leyendo el archivo…" dialog and shows any failure
  with its exception type — which is how the cause was found, with no
  debugger on the phone.
- **The cause:** a file picked through the picker's *Downloads* shortcut is
  served by the downloads provider, which forwards to MediaStore, and
  MediaStore refuses it a non-media file the browser saved
  (`SecurityException: …downloads has no access to content://media/…`). The
  same file through the phone's storage is read directly. `0.1.23` opens the
  picker there (`EXTRA_INITIAL_URI`, `primary:Download`), and the error, if it
  still comes, says which path to take. Confirmed on the phone: English
  imported as official.
- Official dictionaries are published as `.dict`: served as a download, where
  a `.txt` opens as a page of text in the phone's browser.

### Android — official dictionaries import silently, custom ones ask first (`0.1.21`)

- The APK carries the SHA-256 of the dictionaries we publish
  (`OFFICIAL_DICTIONARIES`). A picked file that matches imports straight away
  and is listed as **oficial ✓**; any other gets a warning with its full hash
  and a per-file choice: **Importar como personalizado** or cancel. No global
  switch to turn the check off. The format check still applies to both.
- The English list is committed (`apps/mobile/android/dictionaries/en.txt`,
  46 693 words, MIT, with its `NOTICE-en.txt`) and is the first official
  dictionary. A unit test fails if the committed files and the hash list in
  the app disagree, in either direction.

### Android — other languages, mixed, and word lists of your own (`0.1.20`)

- **Import a dictionary** in **IDIOMAS**: download the file with the browser,
  tap **AGREGAR**, pick it. The system file picker hands the bytes over, so
  the app still asks for no permission at all. Refused with a reason if it is
  not one: missing `#lapacho-dict 1` first line, a `#lang` that is not
  `[a-z0-9-]`, not UTF-8, over 8 MB, no words. **IDIOMAS** lists what the
  keyboard uses, with each file's SHA-256; tap one to remove it.
- **Mixed, not switched.** Every active dictionary suggests at once, each
  normalized to the total of its own corpus so a bigger one does not bury the
  other: with English, `wh` → *what*, and `con` is still Spanish's. A word in
  two lists keeps its higher share. Up to two imported (~8.5 MB of keyboard
  memory each).
- **A dictionary header** (`#lang`, `#name`, `#alternates`) — the bundled
  `es.txt` has one now, and **ñ on `n` comes from it**. A French or
  Portuguese file can put ç, ã, é on their keys the same way. Entries may be
  a bare word (frequency 1), which makes hand-written jargon lists easy.
- **@ on a long press of `a`.**
- Accent folding also covers ç, ã and õ: `francais` finds *français*.
- The companion's button row wraps to two lines; the fourth button was being
  squeezed to a sliver.
- `docs/DICTIONARIES.md`: the format, how mixing ranks words, and recipes to
  build one from a frequency list or from your own texts.

### Android — the keyboard learned to type Spanish, and to suggest without learning

Six builds, `0.1.11` through `0.1.16`, all of them on the IME:

- **ñ and the Spanish marks on long press.** ñ left the middle row and comes
  back by holding `n` (`Ñ` with shift); holding `.` offers `¿ ? ¡ !`, which
  were buried in the symbols layer. A long press never types by itself: it
  opens a row of alternates above the key and you tap one. The row closes on
  an outside touch or by itself after 5 seconds, so it can never swallow the
  next keystroke.
- **An emoji layer** — 30 common ones in three rows, in place of the letters.
  A fixed set, not a picker: no search, no recents, no skin tones.
- **Word suggestions** (`crates/lapacho-predict`, exposed as `WordPredictor`
  through the uniffi bridge). From the second letter of a word the strip
  offers up to three completions, most frequent first, ignoring case and
  accents — `cancion` finds `canción`. The APK carries 49 525 Spanish words
  with frequencies (MIT, provenance in `assets/dict/NOTICE-es.txt`) for
  424 KB. Measured: 0,2–22 µs per lookup, ~8,5 MB of native heap once the
  dictionary is loaded, and a one-time parse of tens of milliseconds.
- **Nothing is learned.** The dictionary is fixed and the same for everyone
  who has it; no keystroke is stored, counted or modelled, and the diagnostic
  log line counts letters and hits rather than words. Explicit per-word
  learning, dictionaries for other languages imported from a file (never
  downloaded — the app has no network permission), and why a second keyboard
  row was rejected: `docs/DECISIONS.md`.
- **The strip stopped re-reading the history on every redraw.** It now
  redraws on every keystroke, so the clips are decrypted when the keyboard
  opens — as the design always said — and dropped when it closes.
- **A keyboard that answers the finger** (`0.1.15`): ⌫ deletes while held
  (400 ms, then one every 55 ms), the long press is ours at 280 ms instead of
  the system's 500, and a key with alternates says so — ñ over n, ¿ over the
  period, following shift.
- **Learning, one word at a time** (`0.1.16`). When the dictionary runs out of
  completions, the strip offers the word as typed, marked with a ＋. Hold it —
  the system's 500 ms here, because it writes to a permanent list — and a chip
  asks to learn it; one more tap and it is stored, alone, in an encrypted
  `lexicon` table (DB v2). It then outranks the dictionary for its prefix.
  **PALABRAS** in the companion lists every learned word and forgets them one
  by one or all at once, and the keyboard notices on its next open. Nothing is
  ever learned by itself, nothing is learned in a private field, and a word
  the classifier reads as a secret is never offered — a learned word comes
  back as a suggestion.

### Security — advanced XSS detectors

Added three new threat detectors for advanced XSS attack vectors:

- **DataUrlScript:** detects `data:text/html,<script>...` and base64-encoded SVG
  with embedded `<script>` (base64 of `<script>` = `c2NyaXB0`).
- **SvgEventHandler:** detects `<svg>` with `onload`, `onerror`, or other event
  handlers (including nested elements like `<svg><circle onerror=evil()>`).
- **ImgOnError:** detects `<img>` with `onerror` handler — a classic XSS vector
  that triggers when the image fails to load.

### Performance — a capture went from ~490 ms to ~15 ms, measured

The system-tray rebuild was loading the entire history from the database on
every clipboard capture. This meant decrypting ~100 rows twice per rebuild
(one for the menu, one for the indicator icon).

- **Tray now shows only the session buffer** (up to 25 items): the items the
  user copied this session. This keeps the tray instant and avoids database I/O.
- **Older items remain accessible** via the main window ("Abrir Lapacho…")
  which searches the full history.
- **Measured, 2026-08-31** (`LAPACHO_TRACE=1`, 20 captures of ~400 B of text,
  X11/XFIXES, session buffer full at 25 items). The `~150 ms` above was
  arithmetic on the old numbers; nobody had run it. From the XFIXES event to
  the item being stored: **13.2–18.6 ms, median ~15 ms**. Of that, the tray
  menu rebuild — the 281–308 ms that dominated the old capture — is now
  **0.9–2.9 ms**. The first capture after startup takes ~83 ms (warm-up) and
  then settles.

### Security — the session buffer's plaintext no longer reaches swap

Clipboard history is encrypted at rest, but the live session buffer holds
plaintext by necessity — the app searches it, renders it and pastes it back.
Nothing kept that plaintext out of swap, and swap is usually not encrypted. On a
real machine the process had 52 MB of itself already on disk while the only
locked page was the AES key.

- **Payloads now live in a page-locked arena** (`LockedRing`): one contiguous
  allocation, 25 slots of 32 KB, 800 KB locked once at startup and never grown.
  Sized from a real history where the largest text item was 10.7 KB.
- **Images are deliberately not covered.** They average ~1 MB and covering them
  would mean locking >100 MB permanently. Oversized items stay in the buffer
  unlocked rather than being dropped, and the coverage is reported rather than
  assumed.
- **Eviction now scrubs every field that carries the payload**, not just
  `raw_content`: `display_content` (which *is* the payload for non-sensitive
  items) and any user-set `title` were being left in freed memory. A separate
  path — marking an item as secret — skipped the scrubbing entirely.
- **Process-wide `mlockall` is rejected.** It was tried and it kills the app
  under WebKit: `MCL_ONFAULT` controls page population, not accounting, so the
  kernel charges the multi-GB address space against `RLIMIT_MEMLOCK`.

### Added — the one timer that could answer "how long does a capture take"

The existing `[detect]` and `[persist_and_emit exit]` traces both start *after*
the clipboard has been read, so neither could measure the thing the design
budget is about. A single `[event->stored]` line now spans the XFIXES
notification to the stored item.

### Added — diagnostics that survive autostart

Launched from autostart there is no terminal, so everything the app reported
went nowhere and a startup crash left no trace. The desktop entry now redirects
to `~/.local/state/lapacho/lapacho.log`, keeping the previous run as `.log.1`.
Per-capture timings are behind `LAPACHO_TRACE=1` so the log stays readable. No
clipboard content is ever written to it.

### Fixed — tray rebuild latency

A capture used to take ~300 ms to show up: storage was 16–18 ms and the tray
menu rebuild 281–308 ms, because `get_tray_items` decrypted 100 rows of history
on every rebuild. Fixed by the session-buffer change above and **confirmed by
measurement** on 2026-08-31, not by inference: the rebuild is now 0.9–2.9 ms.


### ⚠️ Security notice — sensitive items may still be on disk from before you switched to Paranoia

**Who is affected:** anyone who ran Lapacho at the `Balanced` or `All`
persistence level and later switched to `Paranoia`, **and** has the sensitive
TTL turned off.

**What happens:** the persistence level only governs *new* writes. Switching to
`Paranoia` does not remove what earlier levels already wrote, and nothing else
purges it either — the sensitive TTL is the only mechanism that would have, and
when it is set to `off` that check never runs. The result is credentials and
secrets sitting in the history while the UI says `Paranoia`, which most people
read as "nothing sensitive is on disk".

This is not a leak of plaintext: content is still encrypted at rest with your
master key. The problem is that the app's own labelling led you to believe the
data was already gone.

**How to check.** Count what is stored, by sensitivity (no content is printed):

```bash
sqlite3 ~/.local/share/digital.quebracho.lapacho/history.db \
  "SELECT sensitivity, COUNT(*) FROM history GROUP BY sensitivity;"
```

Any row other than `None` is a sensitive item on disk.

**How to clean it up.** Back up first, then delete the sensitive rows you did
not explicitly ask to keep:

```bash
cp -r ~/.local/share/digital.quebracho.lapacho{,.bak-$(date +%F)}
sqlite3 ~/.local/share/digital.quebracho.lapacho/history.db \
  "DELETE FROM history WHERE sensitivity != 'None' AND pinned = 0 AND vaulted = 0;"
```

Items you pinned (📌) or put in the vault (🗄) are kept — those were deliberate.

**Fixed:** lowering the persistence level now purges what the new level forbids,
so switching to `Paranoia` *is* retroactive. Pick the level again (even the one
already selected) to clean up an existing history; the UI reports how many items
were removed. Vaulted items (🗄) are kept — that flag is an explicit per-item
override of the level. Note that plain pinning (📌) is **not** an override and
will not save a sensitive item from the purge, which is why the manual SQL above
spares pinned rows but the app does not.

### Added

- **Per-item title** (🏷). Name an item so you can find it by what it *is*
  rather than by its content — the title is searchable. Stored encrypted, like
  the content: a title such as "prod DB password" gives away as much as the
  value it names.
- **Pin** (📌). Marks an item as kept: exempt from the history size cap, and it
  no longer consumes one of the capped slots, so pinning cannot evict the rest
  of your history. Pinned items now sort to the top of the list and the tray.
- **Vault** (💾 → 🗄). Forces an item onto disk *even when the active
  persistence level forbids it*, and exempts it from the sensitive TTL. This is
  the one deliberate hole in the persistence policy, and it only opens for one
  item at a time, by an explicit act.
  - On sensitive items the button arms first (💾 → ⚠ → confirm), so a secret is
    never one stray click away from disk.
  - Removing an item from the vault **re-applies the active level immediately**:
    if the level forbids it, it leaves the disk right then, not at the next
    cleanup.
  - The persistence selector now reads "Paranoia (salvo bóveda)" / "Balanced
    (salvo bóveda)" — the mode no longer promises more than it delivers.
- **"Buscar…" entry in the tray menu**, above "Open Lapacho…". A native
  GTK/AppIndicator menu cannot host a text field, so this opens the window with
  the search box focused and its contents selected.

### Fixed

- **The window opened behind whatever you were using.** Opening Lapacho from
  the tray or the global shortcut showed the window but left it stacked below
  the focused app, so you had to hunt for it. `show` + `set_focus` is not
  enough: a hidden window may also be minimized, and window managers with
  focus-stealing prevention ignore a focus request coming from a tray click or
  a shortcut rather than from direct interaction. Both paths now unminimize and
  force the raise through a stacking request.
- **The global shortcut now lands the cursor in the search box.** Opening by
  shortcut is nearly always "I want to find something", so it no longer costs a
  click and an aim.
- **Pinning an old item appeared to do nothing.** The list ordered strictly by
  timestamp, so a pinned item stayed buried at whatever position its date gave
  it. Kept items now sort first, and the 100-item query limit can no longer
  drop them.
- **Titles were not searchable from the UI.** The desktop search path filters
  its own merged list and never called `HistoryRepo::search`, so the title was
  only matched by a code path the UI does not use.
- **Looking up one item decrypted the whole history.** Resolving an id loaded
  and decrypted up to 100 rows to return one. It is now a single-row query —
  which matters most on Android, where the IME does this on every paste.

### Changed

- The mobile UniFFI bridge returns a typed error (`InvalidKey` / `Storage` /
  `NotFound`) instead of opaque strings, so Kotlin can tell "unlock the vault
  again" from "storage is broken". `get_raw_content` now returns an error when
  an item is missing rather than an empty value, so the IME cannot paste blank.

### Known limitations

- Titling or pinning an item that the active level never wrote to disk (a
  sensitive item under `Paranoia`) only holds in memory and is lost on restart.
  Put it in the vault (💾) first if you want it to survive.
- None of the above has been exercised in a real GUI session yet.
