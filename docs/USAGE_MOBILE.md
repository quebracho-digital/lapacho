# Using Lapacho on Android

Lapacho on Android is a **keyboard with a paste strip**: a row of your recent
clips sits above the keys, and tapping one types it into whatever field you are
in. Your history is encrypted on the phone and never leaves it — the app has no
internet permission at all.

> **Status:** early. It works day to day, but it is installed by hand (Lapacho
> is not on Google Play, and won't register with Google — see the
> [README](../README.md#android-without-googles-permission)), and the keyboard is deliberately basic (suggestions and
> corrections you tap, swipe typing, but nothing rewritten by itself, and emoji without skin tones or
> recents — favourites, yes).

## Install

The easy way is [Obtainium](https://obtainium.imranr.dev/): install it, then
open the "add Lapacho" link in the
[README](../README.md#android-without-googles-permission) on the phone. It
installs from GitHub Releases and tells you when there is a new version. By hand:

1. Download the APK on the phone from
   [the latest release](https://github.com/quebracho-digital/lapacho/releases/latest):
   `lapacho-<version>.apk`, with its checksum next to it
   (`lapacho-<version>.apk.sha256`). The same release carries the plugins
   (`lapacho-voice-plugin-…`, `lapacho-terms-plugin-…`) and the official
   dictionaries (`lapacho-dict-<lang>-<hash>.dict`); older builds are under
   [all releases](https://github.com/quebracho-digital/lapacho/releases).
2. Optional, recommended: check the download against the `.sha256` file (any
   hash app on the phone, or `sha256sum` on a computer).
3. Open the APK and allow the install from your browser when Android asks.
   Installing a newer version on top keeps your history. **Coming from 0.1.41
   or earlier:** 0.1.42 is signed with a new key and does not install on top;
   uninstall first, which wipes the history and the learned words (once).
4. Open **Lapacho** once. The top line shows the installed version — use it to
   confirm an update actually landed.

## Turn on the keyboard

Installing is not enough; Android requires enabling a keyboard by hand.
Open Lapacho: its *Getting started* list takes you to each step (the
Settings page, then the keyboard picker) and ticks it once done. By hand:

**Settings → System → Languages & input → On-screen keyboard → Manage
keyboards → Lapacho** (the exact path varies by manufacturer).

Android warns that the keyboard "may be able to collect all the text you
type". It shows that for every third-party keyboard. Lapacho stores copied
clips, never the text you type, and cannot send anything anywhere.

To switch keyboards, tap the keyboard icon in the navigation bar while typing
(or long-press the space bar on some phones) and pick Lapacho.

## How capture works

Android only lets the keyboard read the clipboard **while it is on screen**.
So Lapacho has no background monitor: a clip enters the history the next time
the Lapacho keyboard opens after you copy it.

1. Copy something anywhere, as usual.
2. Tap any text field with Lapacho as the active keyboard.
3. The clip is now first in the strip and saved in the history.

The same text copied twice keeps one entry.

## Paste

Tap a clip in the strip: it is typed into the field, exactly as it was copied.
Scroll the strip sideways for older ones (the 20 most recent are shown).
The gap between the strip and the keys belongs to the keys: a tap there types the
letter below it and never pastes.
**Hold** a clip to change it first — see [Plugins](#plugins).

## Plugins

Hold a clip — in the keyboard's strip, or in the app's list — and pick what to
do with it.

A built-in's result is a new clip; tick **Replace this clip** in its form
and it replaces the held one instead (not for *Analyse terms…*, whose
result is a request to send).

**✏️ Edit**: the clip's text in a box; **SAVE** replaces the clip with what
you wrote, as if you had just copied it. Text that reads as a password is
refused (the phone never keeps one), and so is empty text.

**Analyse terms…**: copy the terms or the privacy policy you are about to
accept, hold that clip, pick it, **RUN**. Lapacho builds a request for an AI
assistant (what to look for, how grave each clause is, and the text fenced so
the assistant won't take instructions from it) and opens Android's **share**
menu: pick Gemini, ChatGPT, Claude, Lumo or whatever you use. The request is
also first in the strip, to paste by hand into a chat that is already open.
Lapacho sends nothing by itself; the keyboard has no network. Not legal
advice.

**Lapacho Terms (separate app)**: if you'd rather have a model you run
answer (llama.cpp or Ollama on your own machine, or a Drupal site), install
`lapacho-terms-plugin-….apk` from the release. It is a separate app because it
needs internet, which Lapacho and its keyboard don't have. Open it once, set
the endpoint (e.g. `http://192.168.1.150:8080`) and the model (**Choose from the server** lists
the ones it serves), then hold a
clip in Lapacho and pick *Lapacho Terms (separate app)*: it shows that it is
working (a minute or two for a whole document) and the report comes back as
a new clip.

**Search and replace**: type what to look
for and what to put instead, tick **Regular expression** to search with a
pattern (its groups go in the replacement as `$1`, `$2`…), and **RUN**. The
result is saved as a new clip; the original stays.

From the keyboard, holding a clip opens the app on that form — a form needs
keys, and the keyboard is the keys — and once it ran, or you cancelled, you
are back in the field you were typing in, with the result first in the strip:
tap it to paste. If nothing matched, it says so and opens the form again with
what you typed.

They are the same built-in plugins as on desktop, the same code. Desktop's
own plugins — external commands — don't come over: an Android app can't run
programs of its own. Secrets (masked clips) don't open plugins.

## Search

Tap **🔍** at the start of the strip. While searching, the keys type into the
search instead of the field; the strip shows what you typed and the matching
clips. Tap one to paste it, or press **↵** to paste the first match. **✕**
leaves search without pasting.

Search covers the whole history (the last 100 clips), ignores case and accents
("cancion" finds "Canción"), and every word must appear, in any order. Secrets
never show up in results.

## Suggestions while you type

From the second letter of a word, the strip above the keys stops showing your
clips and offers up to three words that start with what you typed. Tap one and
it replaces the word, with a space after it. A `, . ? ! : ;` typed right after
takes that space's place and puts it back after itself — `hola,` rather than
`hola ,`; a space you typed yourself is left alone. Finish the word — space,
punctuation, or delete — and your clips come back. It is the same single row
doing both jobs, so the keyboard does not grow taller.

Accents are optional while typing: `cancion` offers **canción**, `porq` offers
**porque** and **porqué**. If you start the word with a capital, the
suggestion comes capitalized.

### Phrases after a word

Finish a word and the strip offers up to three phrases that usually come next,
ahead of your clips (the 🔍 and the clips are a swipe away): `buen ` offers
**día**, `buen día ` offers **¿cómo estás?**, `gracias por ` offers **todo**.
Tap one and it is typed with a space after it, and the strip offers what comes
after *that* — `buen` → `día` → `¿cómo estás?` is three taps.

They come from a fixed table that ships with the keyboard, Spanish and English,
the same for everyone: nothing you type is stored or counted to decide them.
After a full stop, `?` or `!`, or on a new line, there is nothing to offer; in
a password field the whole strip stays out of the way, as always. Languages you
import bring words, not phrases ([format](DICTIONARIES.md#phrases)).

**It only learns what you hand it.** The dictionary is the one that came with
the app — 49 526 Spanish words ordered by how common they are — and it is the
same for everybody. Nothing you type is recorded, counted or kept: suggestions
are looked up and forgotten. There are two exceptions, both yours to choose: a
word you deliberately teach it, and *Learn my taps*, off by default, which
counts where your taps land on each key. Both are below.

## Dictation

Speaking instead of typing takes a second app, **Lapacho Voice**
(`lapacho-voice-plugin-<version>.apk` in each release): the keyboard has no
microphone permission and isn't getting one, and Android lets only the app
on screen use the microphone.

With it installed, the keyboard shows **🎤** when you hold , ⋯ (never in a
password field). Tap it: a small window opens over your app. **Hold the
button and speak, then let go.** The window closes, and when the keyboard
comes back the text is first in the strip, like anything you copy: tap it to
paste. Nothing is typed for you.

Recognition happens on the phone (Parakeet, 25 European languages, detected
by itself; not Hebrew). Lapacho Voice has no internet permission either.
The audio is kept in memory only and erased once it is text.

**The model, once.** Voice needs a 640 MB model it doesn't download itself:
open [`sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8.tar.bz2`](https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8.tar.bz2)
(487 MB, from sherpa-onnx's releases) in the phone's browser, which saves it
to Download, then
open Lapacho Voice, **Import model**, and pick it in Download. Unpacking
takes a few minutes on a phone, with a percentage; the screen stays on
meanwhile. You can delete the download afterwards.

**Or the phone's recognizer (not sovereign).** On a phone that has one
working offline — Google's, on most phones, Android 12 or later — Voice
offers it instead of the download. It runs on the phone, but it is another
app's code, not Lapacho's. If its language is missing, the phone offers to
download it (its own download). *Use Parakeet* switches back any time.

## Swipe typing

Instead of tapping, draw the word: put a finger on its first letter, slide it
across the others without lifting, and lift on the last. A green line follows
the finger. The keyboard types the word it reads, with a space after it — and
one before, if it would otherwise stick to the previous word — and puts the
next two it thought of in the strip: tap one to swap it in. Shift works as for
typed letters: once for a capital, locked for all caps.

It reads the whole shape, so you don't have to hit every key's middle, and
words that only differ in a doubled letter (`calle`, `cale`) draw the same
line — the strip has the other one. It uses the same dictionaries as the
suggestions, so a word you taught it can be swiped too.

A tap that slides a little still types its letter: a press only becomes a swipe
after the finger moves most of a key. Two fingers typing fast are not a swipe
either. Swiping is off in password fields, while searching, and on the
numbers and emoji layers. The line is decoded and forgotten — nothing about it
is stored.

## Other languages, and your own word lists

Spanish ships inside the APK. Another language — or a list of your own
jargon — is a file you download with your browser and hand to Lapacho: tap
**LANGUAGES → ADD** in the app and pick it from the **Download** folder the
picker opens on. If Android says it cannot read the file, you came through
the picker's *Downloads* shortcut: go **☰ → your phone's name → Download**
instead (details in [`DICTIONARIES.md`](DICTIONARIES.md#installing-one)). The keyboard never downloads
anything itself, because it has no way to.

Spanish and English both come with the app and are used **at the same
time**; there is no key to switch. `wh` offers *what, who, why* and `con`
still offers *con, como*. Don't write in one of them? Remove it in
**IDIOMAS** (tap it → Quitar) and its words stop showing up; **Agregar**
brings it back without a file. Removing Spanish also takes the ñ key away,
since it comes from the Spanish dictionary. Up to six languages at once, and
at least one has to stay.

A dictionary we publish goes straight in and shows as **oficial ✓**. Any other
file — a list you made, or one from somewhere else — gets a warning with its
SHA-256 first, and imports only if you tap **Import as custom**.
**LANGUAGES** lists them all, marked official or custom; tapping one removes
it.

A dictionary can also add long presses: French's could put é è ê on `e`.
How to make one, from a frequency list or from your own texts:
[`DICTIONARIES.md`](DICTIONARIES.md).

**Corrections.** When nothing completes what you typed, the strip offers what
you probably meant instead: `graicas` → **gracias**, `cuadno` → **cuando**,
`thnaks` → **thanks**. Swapped letters, a missing or extra one, one wrong —
up to two slips. It is only an offer: tap it and it replaces the word, keep
typing and nothing changes. Lapacho never rewrites a word on its own when you
press space. A word it does not know and cannot correct still gets the
**＋** chip to be learned, after the corrections.

There are no suggestions in password fields or incognito tabs, the same rule
the history follows.

## Teaching it a word

Names, jargon, anything the dictionary has never heard of. Write the word;
when the dictionary runs out of completions for it, the strip shows **the word
as you typed it**, with a small **＋**. Hold it — half a second, longer than
the keys — and a chip appears offering **learn «your word»**. Tap that
chip and the word is learned. Tap anywhere else, or wait five seconds, and
nothing happens.

Nothing is ever learned on its own. Only that word is stored — not the
sentence it was in, not when, not which app — and from then on it is suggested
like any other word, first among its kin.

**WORDS** in the app lists every word you taught it, in full. Tap one to
forget it, or **Forget all** to empty the list; the dictionary that came
with the app is not touched. That list is every word the keyboard has
learned from you — which is the point of teaching it one word at a time
instead of letting it watch.

Words the classifier reads as a password or a token are never offered for
learning: a learned word comes back as a suggestion, and a secret must not.

## Learning where your taps land

If you keep missing the same keys, **LEARN MY TAPS** in the app can help. It is
off until you turn it on, and asks first, on a screen that says what is kept.

While it is on, a red bar sits over the keyboard (tap it to get to these
settings) and the keyboard measures how far from each key's centre your finger
lands. After about 100 taps in all it starts moving the invisible borders, by a
quarter of a key at most. A key you seldom use follows what your other keys have
in common, such as tapping high, until it has enough taps of its own. The keys you see never move.

Correcting is what teaches it most, however you do it: deleting the letter,
going back over the word, or taking the word the strip offers. It compares the
two words, notes which keys got mixed up, and forgets both when you start the
next word.

- **Kept, on this phone only:** for each key, and each pair of keys you mix up,
  how many taps, their average offset and their spread. The counts show how
  often you type each letter.
- **Never kept:** text, words, the order of the keys, or the time. Only words
  the keyboard already knows are counted, of three letters or more, once
  finished; password and private fields, never (the bar turns grey there). A
  password typed in an ordinary field leaves nothing either, unless it is made of
  plain words with spaces: then their letters are counted.
- **It ends by itself after 7 days.** What it learned stays in use.

In the same place: **See what it learned** shows every number, and can share
them if you ask, after showing you the exact text; **Pause**; and **Delete
all**, which also turns it off and puts the keys back where they are drawn.

## Passwords and other secrets

Lapacho never stores a password, and never shows one:

- **What counts as a secret.** Anything a password manager marks as sensitive
  when copying (Bitwarden, 1Password… on Android 13+), plus anything Lapacho's
  own classifier recognizes — the same one the desktop app uses: passwords,
  API tokens, private keys, card numbers, recovery codes.
- **Pasting one.** While a secret is on the clipboard, the strip shows
  **🔑 ••••••** first. Tapping it pastes what is on the clipboard at that
  moment. It is not saved and never shown.
- **Password and PIN fields, and incognito tabs.** The strip hides the history
  ("🔒 campo privado: historial oculto") and nothing is captured. If something is
  on the clipboard, the 🔑 •••••• chip is still there, so a copied password can
  go into a password field. The key you touch is always the key that gets typed:
  nothing corrects or learns there.
- **A doubtful tap in a password or PIN.** Right on the line between keys it
  types nothing: the keys it was between, two to four, light up in red for a
  moment and the strip says so, with two short ticks if vibration is on. Tap
  again.
- **After "show password"** all of this goes on. In web pages, and in some apps,
  the next field you go to can be taken for the same one. Then it hides the
  history and gives no suggestions, and after a password it also refuses taps
  between keys, until the keyboard closes.
- **A secret stored anyway** — saved on purpose with SAVE in the app, or
  captured by a version before 0.1.7, which had no classifier — is shown as
  🔑 •••••• with a short id. **CLEAR HISTORY** removes it.

The history keeps the **last 100 clips** — as far as search reaches — and
trims the oldest on every new one. What is *not* covered yet: there are no
persistence levels as on desktop, no expiry (TTL), and single items cannot be
deleted yet — **Borrar historial** in the app wipes all of it.

## The keyboard

| Key | What it does |
|-----|--------------|
| ⇧ | Next letter in uppercase. **Hold it** for caps lock — or double tap, if you are quick. Tap again to release. The key changes colour: grey for one letter, green while locked. |
| ñ | Its own key, after **l**, while Spanish is active (with ⇧: Ñ). |
| á é í ó ú ü | **Long press on the vowel** (with ⇧: Á…). Or type it plain: the strip offers the word with its accent (`cancion` → canción). |
| @ | **Long press on a**. Also in the symbols layer. |
| ¿ ? ¡ ! | **Long press on .**: the four appear above the key, tap one. |
| , ⋯ | Tap: a comma. **Hold it** and ↶, ☺, 🌐, 🎤, ↕ and ↔ appear above the key; tap one. Tap anywhere else (or the key again) to close the row. They live there so the space bar can be wider. |
| ↶ | In the ⋯ row: undo, the app's own (Ctrl+Z): takes back what was typed, pasted or deleted. A field with no undo of its own ignores it. |
| ↕ | In the ⋯ row: key height, 46 → 50 → 54 dp → 46. Kept for every app. |
| ↔ | In the ⋯ row: the gap drawn between keys, 4 → 8 → 12 dp → 4; 8 at first. The keyboard stays as tall, and a tap in the gap still types the nearest key (in a password, the line in its middle types nothing). Kept for every app. |
| (edges) | A tap near the edge of a letter that no word can follow counts as the key across that edge when the word says so: a low b or n right after a complete word is a space, p on its left edge after `c` is o. Names and words the dictionary lacks are never changed. A space once typed is never removed for you. If you delete a guess, the same tap again types the key you touched. Off in private fields, and never in the middle of a key: there you always get the key you see. |
| (between keys) | A tap on the line between two keys goes to the letter your languages use more: a strip of an eighth of a key at most, never at the expense of a rare letter (w, k, x, q, z, j, ñ), and off in private fields, web addresses and emails. Only the bundled Spanish and English have the figures for it. |
| ☺ | Emoji (hold , ⋯): every one your phone can draw, in a scrolling grid. The tabs on top jump to a group (⭐ the common ones, then faces, people, animals, food, places, activities, objects, symbols, flags). **🔍 searches** by name in Spanish or English (`mate`, `bandera argentina`, `thumbs`): type with the letters, tap a result to add it (several in a row if you like), ✕ or ↵ to finish. **Hold an emoji** to add it to ⭐ (your favourites come first there, then the common ones); hold one of your favourites to remove it. Tap ☺ again to come back. |
| ?123 / abc | Switch between letters and numbers/symbols (`< > [ ] { } = _ \| \` `¡ ¿` and more). |
| 🌐 | Next keyboard layout (hold , ⋯). Only there when a dictionary brings its own letter rows (an AZERTY French, say); Spanish and English share QWERTY and never need it. |
| , and . | Next to the space bar, on both layers (the comma is the , ⋯ key). |
| ⌕ → ➤ ⇥ ✓ | What ↵ turns into when the field asks for it: search, go, send, next field, done. In a text of several lines it stays ↵, a new line. With a small mark beside it, **hold it** for all it can do there: a line break, the field's own action (send, say), previous (⇤) or next (⇥) field; lift, then tap one. A long press never sends by itself. |
| ⌫ / ↵ | Delete / new line. ⌫ sits at the end of the last row, above ↵, on both layers. **Hold ⌫** and it deletes a word at a time, with a short pause (and a buzz) after each: lift the finger when the right one is gone. |

While you are typing a word, the strip above shows suggestions instead of your
clips; see [Suggestions while you type](#suggestions-while-you-type).

The keyboard opens on the layer the field asks for: **numbers** in a numeric
field — a transfer amount, a PIN, a phone number, a date — and the **letters**
everywhere else, with no shift pending, whatever layer you left it on in the
last app. Within a field it stays where you put it: you can type a whole
amount without the keyboard jumping back to the letters after each digit.

A key that has more characters under it shows one of them small, in the
corner: `n` shows ñ, `a` shows @, `.` shows ¿. An imported dictionary can
add more (see [Other languages](#other-languages-and-your-own-word-lists)). Hold the key — a bit under a third of a
second, shorter than Android's usual long press — and they appear above it;
tap the one you want. A long press never types on its own. The row goes away
if you touch anywhere else, or by itself after 5 seconds.

**KEY PRESS** in the app says whether keys vibrate (on at first) and sound (off
at first), whatever the phone's touch sounds setting is. Vibration also needs
the phone's own touch vibration on: Android drops it otherwise, and the app says
so. With the phone in silent or vibrate mode they never sound. Do Not Disturb
and a system volume of 0 mute them too, and the app says so. Every key sounds
the same, so the sound gives nothing away.

The same dialog switches the **touch trail**, on at first: as a finger lifts, a
drop marks the exact point where it came down and fades out. A tap near an edge
can type the key beside it; then that key lights up, and the drop still shows
where you really pressed. There is no drop in passwords and private fields, on
the clips, nor with the phone's animations turned off (the app says so then).

## Skins

A skin changes the keyboard's colours and the order of its blocks. It is
one small text file, `skin.toml`; in the app, **Skin** imports it (and,
with one in use, imports another or goes back to the default look). Open
the keyboard again to see it.

```toml
[colors]           # each optional, #RRGGBB; a missing one keeps today's
background = "#1E1E1E"
key = "#3C3C3C"
text = "#FFFFFF"
accent = "#2E7D32" # caps lock and the swipe trail

[layout]           # top to bottom; a block left out is hidden
keyboard = ["strip", "keys", "actions"]
```

`keys` and `actions` (space, enter) can't be left out; only the strip can. A file with a typo, an unknown block or a colour
that isn't `#RRGGBB` is refused with the reason, and the skin in use stays.
The desktop app reads the same file for its colours (see
[USAGE_DESKTOP.md](USAGE_DESKTOP.md#skins)).

## The app

The app is also the keyboard's settings: Android's keyboard list opens it from
the settings entry next to Lapacho.

The app and the keyboard are in English or Spanish, following the phone's
language; on Android 13+ you can pick one for Lapacho alone in Settings → Apps
→ Lapacho → Language. This guide names the buttons in English: in Spanish,
LANGUAGES is **IDIOMAS**, WORDS **PALABRAS**, SAVE **GUARDAR**, CLEAR HISTORY
**BORRAR HISTORIAL**.

It shows the same history as the keyboard, with a search box on top. Secrets
are masked and carry a short id so two of them can be told apart. **Tap an
item to copy it** back to the clipboard, ready to paste anywhere (**hold** it
for its [plugins](#plugins)); a masked one
is copied flagged as sensitive, so it stays masked. **SAVE** saves text by
hand. **CLEAR HISTORY** deletes every stored item and empties the clipboard
(otherwise the clip still on it would come back the next time the keyboard
opens); it asks first. The list refreshes every time you come
back to the app. Its screen is protected: screenshots, screen recording and the recent-apps
thumbnail come out black.

## Privacy, in short

- No internet permission: nothing can leave the phone.
- History encrypted at rest (AES-256-GCM, key in the Android Keystore).
- Excluded from Google backup, and from the copy Android makes when you move to a
  new phone.
- The text you type is never recorded; only copied clips are. Suggestions are
  looked up in a fixed dictionary and nothing about them is stored. There are
  two exceptions, both your choice: the words you explicitly teach it, which the
  app lists and can forget, and *Learn my taps*, off by default, which keeps
  counts and average offsets per key until you delete them: how often you type
  each letter, never the text.
- Secrets are never stored and never displayed.
- Dictation is a separate app with the microphone and no network; the
  keyboard has neither.

## Troubleshooting

- **The strip does not show what I just copied.** Close and reopen the
  keyboard (tap another field): capture only happens when it opens.
- **After an update the old version is still there.** Check the version at the
  top of the app. Each build has its own file name, so a stale download is
  usually a cached page — download again from the versioned link.
- **After installing an update, a different keyboard is active.** Android can
  reset the choice on reinstall; switch back to Lapacho.
