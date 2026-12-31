# Decisions — what was rejected, and why

Approaches that were seriously evaluated for Lapacho and **not** adopted. This
exists so nobody — contributor or maintainer — spends a day re-deriving a dead
end that was already measured.

A rejection here is not "we did not get around to it". Each entry says what was
tried, what the evidence was, what replaced it, and under what conditions it
would be worth reopening.

The counterpart is [`ROADMAP.md`](../ROADMAP.md) for what *is* planned, and
[`README.md`](../README.md#security-model) for what the current code actually
guarantees.

---

## Downloading dictionaries from inside the keyboard

|  |  |
|---|---|
| **Evaluated** | 2026-09-22, designing the predictive keyboard |
| **Rejected** | Same day, on the permission it costs |
| **Replaced by** | One language bundled in the APK; the rest imported from a file |

**The problem it was meant to solve.** Prediction needs a word list per
language. Six languages bundled is an APK nobody wants to download over mobile
data, and a picker that fetches a language on demand is the obvious answer.

**Why it was rejected.** It costs `android.permission.INTERNET`, and *"the app
has no internet permission at all"* is the strongest sentence in
[`USAGE_MOBILE.md`](USAGE_MOBILE.md). A keyboard that can open a socket is a
keyboard the user has to take on trust; one that cannot is a keyboard the user
can verify by reading the manifest. A dictionary is not worth that trade.

`DownloadManager` is the loophole: it downloads from a system process, so an
app *without* `INTERNET` can still enqueue one. It was rejected precisely
because it works — the manifest would keep saying "no internet" while bytes
arrive from the network anyway. The day someone notices, the promise reads as
a technicality rather than a fact.

**What replaced it.** Spanish and English ship inside the APK
(`assets/dict/{es,en}.txt`, ~600 KB each, see the `NOTICE-*.txt` beside
them; English since `0.1.32`, and either can be removed). Any other language
is a file the user downloads **with their browser** and hands to Lapacho
through the system file picker (`ACTION_OPEN_DOCUMENT`), which needs no
permission at all — not network, not storage. Built in `0.1.20`; format and
how to make one in [`DICTIONARIES.md`](DICTIONARIES.md).

The first design had the APK carry the SHA-256 of every dictionary published
with a release and **refuse** anything else. That refuses exactly the custom
dictionaries (jargon, a field's vocabulary) that are also a supported case, so
the hash list stayed but stopped being a gate: since `0.1.21` a file that
matches imports silently as *official*, and one that does not gets a warning
with its hash and a per-file choice to import it as *custom*. Not a setting
that switches the check off: a switch left off is how the next file, the
altered one, goes in without a word.

What guards the parser is the format, for every file — a magic first line, a
`#lang` that is safe as a file name, UTF-8, 8 MB at most — read by code that
only ever builds a word list. The worst a hostile dictionary can do is suggest
words, on screen, in a list the user chose and can remove. The hash answers a
different question: who made the list.

**When to reopen.** If Lapacho is ever distributed through Play, its
per-language asset delivery does this natively and without a permission.

**Worth keeping in mind.** The weight argument turned out to be mostly wrong:
50 000 Spanish words with frequencies are 600 KB of text, ~250 KB inside the
APK. It is *n-gram* models (which word follows which) that cost tens of MB —
and those are exactly what this keyboard does not build.

---

## One language at a time, with a switch key

|  |  |
|---|---|
| **Evaluated** | 2026-09-23, adding imported dictionaries |
| **Rejected** | Same day |
| **Replaced by** | Every active dictionary mixed, each normalized to its own corpus |

**The problem it was meant to solve.** With two dictionaries, which one does
the strip complete from? The usual answer is a 🌐 key that switches between
them.

**Why it was rejected.** The person this keyboard is for writes Spanish with
English in it — `deploy`, `commit`, `the`. A switch means switching mid
sentence, twice, for one word. Mixing costs nothing extra per keystroke (it is
one sorted list either way); what it needs is normalization, or the language
with the bigger corpus buries the other in every prefix they share. Each
file's counts become shares of its own total, so "de" (3.5 % of Spanish) and
"the" (3.3 % of English) compete on equal terms.

**The price.** Shared prefixes get crowded: with English imported, `co` offers
`con, como, come` where Spanish alone offered `cómo` third. Capped at two
imported dictionaries, for memory (~8.5 MB each in the keyboard's process)
more than for this. Since the flat word buffer a list costs ~1.2 MB and the cap is six
languages in all, bundled or imported.

**When to reopen.** If someone writes two languages that never mix, and the
crowding bothers them more than switching would.

---

## Autocorrect that rewrites the word on space

|  |  |
|---|---|
| **Evaluated** | 2026-09-23, adding spell correction |
| **Rejected** | Same day |
| **Replaced by** | Corrections offered as chips in the strip, applied only when tapped |

**The problem it was meant to solve.** `graicas` should become `gracias`
without the user doing anything — the way mainstream keyboards behave.

**Why it was rejected.** It is the keyboard deciding for the user, and it
decides wrong exactly where this user writes: names, jargon, the other
language. Every learned word, every custom dictionary exists because the
dictionary does not know everything; an autocorrect turns each of those gaps
into a word silently replaced. The rest of this keyboard does nothing unless
asked — a long press shows a row and waits, learning takes a hold and a
second tap — and correction follows the same rule.

**The price.** A typo costs one tap instead of zero.

**When to reopen.** If people ask for it — as an opt-in, and only for
corrections the engine is sure of (one edit, far more frequent), never for a
word the user taught it or a custom dictionary holds.

---

## A keyboard that learns while you type

|  |  |
|---|---|
| **Rejected** | By construction — the artifact is the problem, not its storage |
| **Replaced by** | Explicit per-word learning, one deliberate act at a time |

Every keyboard worth using adapts: it picks up your names, your jargon, the
words you actually use. The standard way is to build a personal language model
in the background from what you type.

That model **is a record of everything you typed**, in statistical form.
Encrypting it and keeping it on the phone does not change what it is, and it
cannot be shown to the user in any honest way — nobody can read their own
n-gram table and tell what it gave away. It also flatly contradicts the line
this product is sold on: *keystrokes are never recorded, only copied clips
are.*

What replaces it keeps the useful half. The dictionary is fixed and public, so
suggestions are the same for everyone who has it. Learning is a separate
gesture on a single word: long-press the word you typed, a chip offers to
learn it, you tap it. What gets stored is that word and nothing else — no
context, no timestamp, no app it was typed in — in a list the companion app
shows in full, with a delete button next to each entry.

The claim then becomes checkable instead of vague: *Lapacho only learns the
words you teach it, one at a time, and you can see all of them.*

The cost is real and accepted: no next-word prediction, and the keyboard stays
worse than Gboard at guessing. That is the trade this product exists to make.

**Since then (2026-10-25).** The half of next-word prediction that needs no
model shipped: a fixed, public table of default phrases (`buen ` → *día*),
the same for everyone — see `docs/DICTIONARIES.md#phrases`. The half that
learns is *not* adopted; a way to have it without the objection above is
proposed in [Learning mode](#learning-mode--a-keyboard-that-learns-only-while-it-is-red-proposed).

**Since then (2026-12-24).** The maintainer adopted a mode that learns *where*
taps land, not what they say: see the next entry. A model of words is still
rejected.

---

## Learning where taps land (adopted)

|  |  |
|---|---|
| **Adopted** | 2026-12-24, by the maintainer, for `0.1.57` |
| **Rejected on the way** | The camera or a sensor for the eye's angle; drawn keys that change size; logging taps to analyse later |

**Why.** Bigger keys, a wider space bar, undo and reading a tap by its word did
not stop the maintainer from missing the same keys. The misses are steady, so
they can be measured.

**What it is.** The angle the eye sees a key at, and the roll of a thumb, are a
constant offset between the key and its taps. Averaging the taps gives it;
no camera needed. The border between two keys then goes to the midpoint of
their learned centres, within a quarter of a key. The drawing never moves:
a key that visibly shifts undoes what the fingers know.

**Why this is not the model rejected above.** What is stored is, per key and per
pair of keys confused, a count and four sums. Addition does not keep order, so
two texts with the same letters, tapped alike, leave the same file byte for
byte; a test checks that. Taps wait in memory until the word ends and is one the
dictionary or the taught words have, with three letters or more and standing on
its own, with a space after it. An audit found why that last part matters: digits
and symbols cut a password into pieces, and the pieces of about half of random
ones were short words. Now such a password typed in an ordinary field leaves
nothing. One made of plain words with spaces between them cannot be told from a
sentence, and leaves its letter counts.
The last word waits until the next one starts, in case the user goes back to
correct it; then the two are compared, letter by letter, and both are dropped.
The file is written at least 50 taps at a time, because two copies a word apart
would give that word's letters.

**What it does reveal**, and the screen that turns it on says so: how often each
letter was typed while the mode was on. That is why it is off by default, asks,
shows a bar no skin can hide, ends after 7 days, and can be read in full and
deleted.

**Evidence so far:** a simulated typist with five biased keys, 6 000 dictionary
words: misreads on those keys go from 2 492 to 356 of 16 952 taps; on the
others, from 49 to 112, under 2 % of any key's taps. No real hand yet.

**When to reopen.** If it does not help the maintainer's own typing after a
week, take it out: it costs a weaker promise.

---

## How a tap is read, and the evidence

Every decision here says what it rests on: a published source, a test of ours,
or nothing. The simulations use an invented typist, with taps scattered around
each key; they show the code does what it should, not how much a person gains.

| Decision | Evidence |
|---|---|
| **The middle of a key is always that key** (borders move by a quarter of a key at most) | Published: resizing targets by a language model with a protected centre cut keystroke errors by 6 to 17 % against fixed keys on four test sets; without it, errors were 10 % *worse* on two of them. Nine participants, a model that uses context [1]. It backs the rule, not our numbers. The quarter of a key is our assumption, not verified |
| **Within 0.15 of a key from its centre, nothing is read into a tap** | The rule, as above [1]. Our test: `theCentreOfAKeyIsAlwaysThatKey` failed before it, with extreme learned offsets (a tap near the centre of w typed q). The 0.15 is our assumption, not verified; adding it cost the simulated typist almost nothing (355 → 361 misses) |
| **In a private field the drawn key is what gets typed** | The maintainer's worry: a letter changed behind the dots is one nobody can see. Passwords, visible and web ones, numeric PINs, and fields that ask for no learning. Our tests: `PrivateFieldTest`, and taps on an emulator |
| **"Show password" stays private** | Our test: `PrivateFieldTest`. Android only says that a field restarted. We take it for the same one if its view has an id, or if there is text on either side of the cursor. That apps report it so is our assumption, not verified on real ones. In web pages, and apps that draw all their fields in one view, the next field can be taken for the password until the keyboard closes: we prefer that error to the opposite one. A password typed into an ordinary field cannot be told apart |
| **A 10 dp gap under the paste strip, whose taps are the key's below** | The maintainer's choice, over an "undo paste" button and a zone that grows while typing. Reproduced on an emulator: a tap 17 px over the top row pasted a clip, and with the gap it types the letter. If taps scatter around the key's centre as in our simulations, those that reach the strip go from 0.6 to 0.03 % (steady hand) and from 3.2 to 0.6 % (loose). The 10 dp is our assumption, not verified; [3] saw touches land low, not high, so the maintainer's hand may differ |
| **↵ follows the field, except in several lines** | Android's own contract: `imeOptions` names the action and `IME_FLAG_NO_ENTER_ACTION` refuses it. Our tests: `EnterActionTest`, and a search run from an emulator. In a field of several lines we keep the line break even if it names an action: losing a paragraph is worse than one more tap |
| **Holding ↵ opens a choice, and never acts by itself** | The maintainer asked to reach the other actions. Android's documentation: `IME_FLAG_NO_ENTER_ACTION` keeps the field's action off the key but the action stays valid, and `IME_FLAG_NAVIGATE_NEXT` / `PREVIOUS` say there is a field to go to. Chrome sets neither flag (read on an emulator), so in a web page we send Tab, which can also stop at a link or a button, and in the first field may leave the form. An app may ignore what it is asked. No line break is offered in a field of one line. Our test: `EnterActionTest` |
| **Own switches for vibration and sound; vibration on, sound off** | The maintainer reported that neither worked. On an emulator, Android drops an app's key vibration when the phone's touch vibration is off (`ignored_for_settings`), so the app says it instead of posing as another kind of vibration to get past it. The defaults are our assumption, not verified |
| **Vibration and sound never hold a key back** | The maintainer's phone: `0.1.57` was too slow to use, and much faster with vibration off. `vibrate()` waits for the system's answer, on the thread that types; `performHapticFeedback()`, used until `0.1.56`, does not in current Android. Our test: `SlowFeedbackTest`. On an emulator, with a vibrator made to take 80 ms, handling a key press took 81 ms before and under 0.1 after. A buzz is skipped while the last one is still being asked for: late is worse than none |
| **A click of our own instead of Android's** | The maintainer's phone: `playSoundEffect()` made no sound with the switch on, the ringer on normal, Do Not Disturb off and the system volume high, while another keyboard sounded there. We could not reproduce it nor see why. Ours plays through `SoundPool` as a touch sound: on an emulator every tap is heard, where Android's lost the first one after a pause, and it is muted there by Do Not Disturb and by silent and vibrate mode. That it is heard on that phone is still to be checked. `tools/key_click.py` makes it, so its licence is the project's |
| **A drop where the finger came down, shown when it lifts** | The maintainer asked for it: "cuando levantas el dedo que te muestre el punto exacto de la presion con la intensidad decendiendo en forma de gradiente". The point is the landing, not the lift: it is the one a tap is read by, and a thumb slides as it lifts. Never in a private field, where the drops would spell the password. On an emulator, 60 taps four times over, alternating with and without: handling a key took a median of 1.1 to 1.2 ms either way, and no frame was late. On a real phone it is still to be checked. The size and the 250 ms are our assumption |
| **A tap read as another key lights that key** | The maintainer felt that the wrong key lit while the right letter was typed. It did: a key lights as the finger lands and the letter is decided as it lifts. The one under the finger still lights first, since nothing is decided yet, and goes out if another was typed |
| **In a password or a PIN, a tap within 0.03 of a key from the next one types nothing, and the keys it was between light up** | The maintainer asked for it: "si no esta seguro, que no acepte ninguna tecla?". Our simulation of taps on a middle key: refused 0.8 / 2.1 / 6.3 % (very steady, steady, loose hand), wrong keys down from 0.65 to 0.36, 2.5 to 1.6 and 12.4 to 9.4 %. It was 0.05 first; the audit found that a refusal nobody notices leaves the password wrong more often than no strip at all, so we narrowed it and added a sign that does not depend on vibration. Which keys light up can be seen by someone looking on; a normal tap lights its key too, so it shows no more than typing does. They are never logged or stored. The width is our assumption, not verified |
| **8 dp drawn between keys, up to 12; the touch area does not shrink** | The maintainer makes far fewer mistakes on Microsoft's keyboard, with a wider gap between keys: one person's experience, and the two keyboards differ in more than that. Nothing published for touchscreens that we know of. On computer keyboards, 25 people typed more accurately with 5 mm between keys than with 1 mm (Barr et al., "Mind the Gap, Part 3", Human Factors 57(7), 2015; [abstract](https://stacks.cdc.gov/view/cdc/216432) only): keys you feel, so not evidence for a phone. The three values are our assumption, not verified |
| **The drawn keys never move** | Published: of two self-adjusting keyboards, the one that kept a stable rectangular layout was significantly faster than no adaptation [2]. We read the abstract only, and it is about ten fingers on a large touchscreen, not a phone |
| **Taps land off centre, and correcting it helps** | Published: in a game with 72 945 installations, people touched 1.4 to 2.2 mm below the keys' centre on the phones reported; a correction fitted to the data gave a 7.7 % lower error rate [3] |
| **The eye's angle shows up as an offset, no camera needed** | Published: people aim with what they see of the finger's top while the screen senses its underside, a parallax error [4]. That a per-key average is enough to correct it on a phone is our assumption, not verified on a person |
| **An offset per user, learned from their taps** | Published: Gboard did it with 7 groups of keys and at most the last 800 taps, for "small-but-significant" gains; in Spanish (Spain), +0.63 % speed and 0.75 % fewer modified words [5]. Part of that comes from another setting tuned at the same time. Our simulated typist: 2 492 misses → 356 on five biased keys, 49 → 112 on the rest. Expect the small number, not ours |
| **A key with few taps borrows the drift of the others** | Waiting for 30 taps on each key left most keys where they were drawn after 300 letters. Our simulation, `SharedDriftTest`, a made-up hand that taps 0.15 of a key high and 0.12 to the left on the right half, after 300 letters: 28.0 to 12.7 wrong keys in 1000 in Spanish, 29.3 to 12.8 in English (25 and 28 with the old rule). A hand without drift, or with one odd key, gets no worse. Height is shared by all the letters and the sideways drift by each half of the keyboard; sharing height by row was no better. The scatter, the 100 taps it waits for and the hands are assumptions; the drift itself showed in the maintainer's own numbers |
| **7 days, 30 taps for a key to weigh as much as what it borrows, a miss counts three times** | Our assumption, not verified |
| **Learn from the whole corrected word, keep neither word** | The maintainer's idea; keeping the pairs of words, as first put, was turned down because a password can be among them. Our simulation: a typist who only corrects finished words goes from 2 492 misses to 344, and to 409 if the words are not compared; one who corrects at once, to 356 and 422. `aCorrectionLeavesNoWordBehind` and `aCorrectedPasswordTeachesNothing` check what stays |
| **A wrong letter hit within 0.15 of its key's centre is not a slip** | The audit's simulation: with v for b counted as slips, 10 misspelt words in 70 moved that border by 11 % of a key for a typist who never missed. Our test: `aWrongLetterHitInItsCentreIsNotAMiss` |
| **A correction is at most two letters, all on neighbouring keys, into a known word** | Our assumption, not verified: it is there to tell a slip from a change of mind. It cannot tell them apart when the new word is one neighbouring key away |
| **The commoner letter wins the strip between two keys** | No source for frequency without context. Our simulation, below |
| **After a word of up to three letters, a tap low on the last row can be the space even if the letter fits** | 6 of 24 wrong keys counted in one day of the maintainer's messages were this ("nobestar", "lanpagina"), a small sample typed on two keyboards. Our simulation, `SpaceOrLetterTest`: spaces read as a letter go down by 50 to 79 % in Spanish and English (55 to 25, and 283 to 139 with a loose hand, of 30 000 in Spanish), for 0 to 15 letters lost of 10 000 to 14 000. How often each word is used comes from the dictionaries; the scatter of the taps, the three letters and the margin in favour of the letter are our assumptions, not verified. Tried again with the drifting hand of `SharedDriftTest` once it has learned: 301 to 52 spaces lost of 8 476 in Spanish, 4 to 13 letters lost of 36 013, and no other margin did better overall. Longer words are left alone so "blockchain" keeps its C |
| **A space already typed is never removed; "blockchain" is in the Spanish dictionary instead** | We tried taking a guessed space back when the letters after it only made sense joined. It mended "blockchain", but "el ombu" could turn into "elcombu". The maintainer: "el remedio es peor que la enfermedad". Our test: `aLowCAfterBlockIsTheLetter`, with the lists in the app. The word went into the Spanish list only: the English one is published by hash, and a change would make copies already downloaded show as custom |
| **No typed letters in the log** | Our test: `LogPrivacyTest` failed on `0.1.56`'s two logged letters and passes without them; while typing on an emulator, the log held only counts and timings. Since `0.1.58` it does not hold those of the word being typed either |

**Letter frequency.** The maintainer asked for keys sized by how much each
letter is used, taken from each language's usual figures. It applies to the
invisible border only. The plain version did not pass our own bar: in the same
simulation, English w went from 43 misses to 107. So a letter under 1 % of the
languages in use neither gains nor loses.

| 20 000 words, by real use | Misses before | After | |
|---|---|---|---|
| Spanish, steady hand (scatter 0.2 of a key) | 1 188 | 1 082 | −9 % |
| Spanish, loose hand (0.27) | 6 144 | 5 834 | −5 % |
| English, steady | 1 249 | 1 143 | −8 % |
| English, loose | 6 141 | 5 804 | −5 % |

w, k, x, q, z, j and ñ: the same misses in all four. The price is paid by letters
in the middle, such as f and y: up to 3.8 more misses per hundred taps
with a loose hand. `LetterPriorTest` keeps these limits.

*Where the figures come from.* 1 200 articles per language, evenly spaced over
Wikimedia's plain-text dump of 2023-11-01 (CC BY-SA 3.0 and GFDL; 3.3 million
letters in Spanish, 5.4 in English). `tools/letter_freq.py wikipedia es 12`, or
`en 12`, makes the table again; only the counts are in the repo. á counts as a,
and so on, because the same key types it; ñ is its own.
Cross-checked with public-domain novels from Project Gutenberg (*Don Quijote*
2000, *La Regenta* 17073, *Fortunata y Jacinta* 17013; *Moby Dick* 2701, *Pride and
Prejudice* 1342, *Middlemarch* 145): most letters agree within a point. The
gaps over a point are Spanish i (7.6 % against 6.0 %), a (12.1 against 13.3) and
q (0.5 against 1.6), and English h (4.4 against 6.5) and c (3.6 against 2.4). Wikipedia won for its modern vocabulary; it is
poorer in dialogue than a chat, and we have not measured what that costs.

**Not done:** the likelihood of the next letter from the ones already typed. It is
what [1] measured and should help more; it is planned for a later version.

[1] Gunawardana, Paek, Meek, [Usability Guided Key-Target Resizing for Soft Keyboards](https://microsoft.com/en-us/research/wp-content/uploads/2016/02/paper-final.pdf), IUI 2010.
[2] Findlater, Wobbrock, [Personalized Input: Improving Ten-Finger Touchscreen Typing through Automatic Adaptation](https://doi.org/10.1145/2207676.2208520), CHI 2012.
[3] Henze, Rukzio, Boll, [Observational and Experimental Investigation of Typing Behaviour using Virtual Keyboards on Mobile Devices](https://www.uni-ulm.de/fileadmin/website_uni_ulm/iui.inst.100/1-hci/hci-paper/2012/2012-henze_observational.pdf), CHI 2012.
[4] Holz, Baudisch, [Understanding Touch](https://siplab.org/projects/Understanding_Touch), CHI 2011.
[5] Sivek, Riley, [Spatial Model Personalization in Gboard](https://arxiv.org/pdf/2209.11311), MobileHCI 2022.

---

## Learning mode — a keyboard that learns only while it is red (proposed)

|  |  |
|---|---|
| **Proposed** | 2026-10-25, after the default phrases shipped |
| **Status** | **Open — not adopted, nothing built.** Needs the maintainer's decision, and a rewrite of the promise below if yes |
| **Would partly replace** | [A keyboard that learns while you type](#a-keyboard-that-learns-while-you-type) |

**What that entry objected to.** A personal model built in the background *is*
a record of everything typed, in statistical form, and nobody can read their
own n-gram table and tell what it gave away. The objection is about learning
**invisibly and continuously**. It is not about learning as such, which is what
makes a keyboard worth using.

**The proposal.** Keep the table, remove the invisibility. Learning becomes a
**mode** the user turns on, impossible to miss while it is on, limited to what
can be shown in full, and off again by itself. The product line moves from
*"keystrokes are never recorded"* to something just as checkable and a little
weaker:

> Lapacho records word pairs only while the keyboard is red; only pairs of
> words it already knew; you can read all of them, and erase them.

### The mode

- **Off by default.** Turned on by one explicit tap (a key in the actions row;
  where is open). There is no setting that leaves it on permanently.
- **Visible while on.** The keyboard's background turns red and the strip
  carries a fixed label, *● APRENDIENDO*. Red alone is not enough — it fails
  for colour-blind users and is overridden by some skins — so the label is not
  optional. Skins cannot hide either.
- **Ends by itself:** when the screen turns off, and one hour after it was
  turned on. A mode people forget is the failure that matters here, so the
  default errs towards asking again. Closing the keyboard does **not** end it
  (that would be unusable); a private field **pauses** it (below).

### What it records

- **Pairs only:** previous word → next word, plus a count. No triples, no
  timestamp, no app name, no field type. A pair never spans a full stop, a
  line break or a change of field: the context is reset there.
- **Only words the keyboard already knew** — in the dictionary or in the
  taught words. This is the strongest filter and costs nothing: passwords,
  tokens, IDs, card and account numbers, and every random string are not
  dictionary words, so they never become a pair. Digits are never recorded.
  What it learns is how *you* chain ordinary words (`buen` → `equipo`), not
  what you type that is yours alone.
- **A pair is suggested only after it has been seen twice**, so something typed
  once, ever, is stored at worst as an inert count and is never shown back.

### Near private data

A reminder after the fact does not un-record anything, so the protection comes
first and the notice reports it:

- In a private field (`privateField`: passwords, PINs, incognito, the same test
  that already hides the clips) the mode **pauses**: nothing is recorded, the
  strip turns grey with *⏸ pausado*, and it resumes by itself in the next
  ordinary field.
- A word the classifier reads as a secret (`classify()`, the same one the clip
  history uses) is dropped, the context is reset, and the strip says briefly
  *🔒 no aprendido*. The pair on either side of it goes with it.
- Being red is the standing reminder; these two are the events.

### Where it lives, and who can see it

- A table next to the taught words in `lapacho-core`, written only while the
  mode is on. App-private storage, `allowBackup="false"` (already set), never
  in the log (counts only, as now) and **never in `lapacho-sync`** — a test
  must fail if a sync payload could carry it.
- The companion app lists **every** pair, searchable by first word, with a
  delete button on each, and **Borrar todo**. If what the viewer shows and what
  is stored can differ, the claim above is false; a test compares the row count
  with what the viewer lists.
- It ranks above the default phrases: a pair you taught beats the table's
  guess, and the table fills in where you taught nothing.

### What it costs

- **A manual mode yields a small table.** Most people will not keep it on, so
  this learns your own stock phrases (`buen día equipo`), not the continuous
  adaptation of Gboard. That is the same trade as before, narrower.
- **The promise gets weaker.** `docs/USAGE_MOBILE.md` ("Keystrokes are never
  recorded; only copied clips are") and the README line change, and so does the
  sentence in the entry above that this product is sold on. Existing users read
  a different claim after the update, so it needs a line in the release notes,
  not only here.
- **A pair table is still a table of phrases.** The filters keep out secrets,
  not meaning: *"me duele la"* is made of ordinary words. What stops that from
  being a leak is that you chose to turn it on, saw it on, and can read it.

### Alternative worth weighing first

**Teach it from text you hand over**, instead of from keystrokes: pick a file
or paste something you wrote (sent mail, notes), and the companion builds the
pairs once, on the phone, and throws the text away. No keystroke is ever
recorded, no mode to forget, and the same filters apply. It gives up
learning *as you go*, and gains that the promise does not change at all. The
two are not exclusive; this one is cheaper and could come first.

### How it would be checked

Unit tests, in this order of importance: nothing is recorded in a private
field or with the mode off; a digit, a secret word or an unknown word records
nothing and resets the context; the mode ends at screen-off and at the hour; a
pair is not suggested before its second sighting; the viewer lists exactly
what is stored; *Borrar todo* leaves no rows; a sync payload and a backup
contain none of it. Then on a device, red and grey states by eye.

### Open questions for the maintainer

1. **Adopt, or do the "teach it from text" version first?** (Or neither.)
2. Where does the toggle live — a key in the actions row, a long press on the
   strip, or only in the companion?
3. One hour, or shorter? End at screen-off, at keyboard close, or neither?
4. Two sightings before a pair is suggested: right, or three?
5. Encrypt the table with the Keystore key that already protects the history?
   It does not make the table more honest, but a stolen file is useless.
6. Are the words *APRENDIENDO* / *pausado* / *no aprendido* the right ones, in
   a keyboard that is otherwise written in the phone's language?

**When to reject for good.** If, a few weeks after it ships, the mode is
almost never turned on, it is complexity and a weaker promise for nothing: take
it out, and keep the default phrases.

---

## A swipe-typing library instead of our own decoder

|  |  |
|---|---|
| **Rejected** | 2026-09-30, adding swipe typing to the keyboard |
| **Replaced by** | `Predictor::swipe` in `lapacho-predict`: SHARK2's location channel over the dictionary the keyboard already holds |

The candidates, as of 2026-09: Google's gesture library and FUTO's are closed or
not free, which rules them out here. In Rust, `super-swipe-type` (a port of
CleverKeys' ONNX transformer) is English-only, one author, months old, and
would bring a model runtime into a keyboard process; nothing else on crates.io
is more than a name. Outside Rust, FlorisBoard's statistical classifier and
OpenSwipe are Kotlin tied to their own keyboards, and HeliBoard's NLnet-funded
free gesture library is still collecting data (until 2026-11-30), with no
released language or licence to build on.

What tipped it is that the missing layer was small. The decoder needs a word
list with frequencies, which Lapacho already loads for suggestions, plus the
line through each word's keys compared with the finger's: ~150 lines, no
dependency, no model, nothing leaving the phone and nothing stored. On
synthetic swipes over the 500 commonest Spanish words it puts the word first
99 % of the time on the key centres, and among the three offered 99.6 % with
every key missed by a third of a key (`tests/swipe.rs`), in ~4 ms on the
emulator.

**When to reopen.** If HeliBoard's library ships under a free licence with a
Rust or C API and decodes real swipes measurably better — or if real swipes
from phones show ours failing in ways the missing SHARK2 shape channel would
not fix.

---

## A second keyboard row for suggestions

|  |  |
|---|---|
| **Rejected** | 2026-09-22, implementing the suggestion strip |
| **Replaced by** | The one strip, which suggestions take over while a word is being typed |

The paste strip and the suggestion strip both want the row above the keys. The
obvious fix is to show both, one above the other.

It was rejected because it makes every user pay height — on a phone the
keyboard is already half the screen — for two features that are never needed
in the same instant: while a word is being typed there is nothing to paste
into it, and the moment the word ends (space, punctuation, or a delete) the
clips come back. Suggestions also stay hidden until the second letter, so a
single keystroke never takes the clips away.

**When to reopen.** If usage shows people pasting mid-word often enough to
matter, or if a tablet layout makes the height cheap.

---

## `mlockall` — locking the whole process into RAM

|  |  |
|---|---|
| **Evaluated** | 2026-08-04 — implemented, installed and tested the same day |
| **Rejected** | 2026-08-04 — reverted in `020fac8` |
| **Replaced by** | `crates/lapacho-core/src/locked_ring.rs` |

**The problem it was meant to solve.** Clipboard history is encrypted at rest,
but the live session buffer holds plaintext by necessity. The kernel can page
that plaintext to a swap device the app does not control and that is usually not
encrypted — so `zeroize`-ing on eviction accomplishes nothing if a copy left for
disk beforehand. On a real machine the process had 52 MB of itself already in
swap while the only locked page was the AES key.

**Why it was rejected.** It kills the app. Installing a build with
`mlockall(MCL_CURRENT | MCL_FUTURE | MCL_ONFAULT)` made Lapacho die on startup
with `memory allocation of 704260 bytes failed`.

`MCL_ONFAULT` controls page *population*, not *accounting*. The kernel still
charges the full virtual reservation against `RLIMIT_MEMLOCK` at `mmap` time.
Measured on the target host: with `mlockall` in effect, a 2 GB `PROT_NONE`
`MAP_NORESERVE` reservation that is **never touched** moves `VmLck` from
3200 kB to 2100352 kB.

WebKit reserves several GB of address space across its heaps. With `MCL_FUTURE`
in effect, crossing the limit makes subsequent allocations fail outright. No
finite `RLIMIT_MEMLOCK` survives that, and requiring `RLIMIT_MEMLOCK=unlimited`
on every user's machine is not something a desktop app gets to demand.

A guard that skipped `mlockall` below a threshold did **not** save it: the
threshold was sized against real usage (~100 MB RSS) when the quantity that
matters is reserved address space, which is orders of magnitude larger.

**What replaced it.** A small arena the app owns: one contiguous 800 KB
allocation (25 slots × 32 KB), locked once at startup, never grown and never
unlocked early. This is what the internal design record (§11 step 4) specified
before the shortcut was attempted. It covers text; images do not fit a slot on
purpose, because covering them would mean locking >100 MB permanently. See
[`README.md`](../README.md#content-at-rest-and-content-in-memory) for the full
scope and its limits.

**When to reopen.** Not on a configuration change — this is not a tuning
problem, it is the interaction between `MCL_FUTURE` and WebKit's memory
reservation model. If Lapacho ever leaves the Tauri/WebKit shell, it becomes
worth re-evaluating.

**Lesson worth keeping.** The change was signed off on a verification that
proved the wrong thing: that locking memory worked (`mlockall` returned 0, and
touching 20 MB grew `VmLck` by 20 MB) rather than that *the app survived with it
enabled*. Verifying the mechanism is not verifying the effect. The valid test is
running what the user runs.

---

## Per-`String` `mlock` in the session buffer

|  |  |
|---|---|
| **Evaluated** | 2026-08-04, during the `LockedRing` design |
| **Rejected** | Never implemented — rejected on the page-aliasing argument |
| **Replaced by** | The same contiguous arena |

Locking each payload as it arrives looks simpler than a pre-allocated arena. It
is not safe. `mlock` operates on whole pages, and two small allocations
routinely share one, so `munlock`-ing an evicted item can unlock a page that
still holds another live secret.

A `Vec<String>` makes it worse: reallocation moves the payload to memory that
was never locked, silently. Hence a fixed-capacity backing store allocated once
as a boxed slice, with slots carved out of memory that is already locked and
nothing unlocked until the process exits.

---

## Encrypting the session buffer in RAM

|  |  |
|---|---|
| **Rejected** | By construction — it does not do what it appears to do |

Keeping the buffer ciphertext in memory requires keeping the key in memory next
to it, so anything that can read the process can read both. It costs a
decrypt on every search, render and paste in exchange for no additional
guarantee against the attacker it appears to address.

What is actually achievable is narrower and is what the code does: keep the
plaintext window short (`zeroize` on eviction) and keep those pages out of swap
(the locked arena).

---

## Sharing more than the rules across platforms

|  |  |
|---|---|
| **Rejected** | 2026-10-11, planning iPhone, Wear OS and open watches (design, nothing measured) |
| **Replaced by** | The rules once in the Rust crates; a native, thin app per platform that calls them |

**The problem it was meant to solve.** Each new target (iPhone, Wear OS,
Pebble, Bangle.js) looks like a copy of the Android app, and the reflex is a
base app the targets inherit from, or one cross-platform UI framework for all.

**Why it was rejected.** There is nothing to inherit across Rust, Kotlin,
Swift and a watch's C or JavaScript; what is worth sharing is knowledge, not
screens. What a secret is, what each paranoia level allows, what a plugin
receives and what may sync live once in `lapacho-core`, `-predict` and
`-sync`, and every app calls them — the bridge (`rust-bridge`, UniFFI)
already builds a `staticlib` and UniFFI also emits Swift, so iOS reuses it.
Moving Android's history store into the core (`763b72e`) is the pattern.
Screens stay native (Leptos, Compose, SwiftUI): three UIs for three
platforms is not duplication, and a shared UI framework would make all three
worse.

- **Platform needs go through interfaces the platform implements** (reading
  the clipboard, the secure key store, the sync transport) — UniFFI callback
  interfaces. The core never names Android or iOS.
- **An interface only with two real implementations.** The sync transport
  (LAN, relay) qualifies; a single plugin does not.
- **Small watches don't run the core.** A Pebble or a Bangle.js has no room
  for it; they display what the phone already decided to show, so the
  paranoia rules are never copied onto a watch. Phone and watches speak one
  message format (list clips, reveal one, run a plugin), defined once in the
  core.
- `apps/mobile/android/rust-bridge` moves to `crates/lapacho-ffi` when iOS
  starts, not before.

**When to reopen.** If a rule turns up implemented twice (in Kotlin and
Swift, say), it moves into the core. If two platforms' screens turn out to
be the same screen kept in sync by hand for months, a shared UI layer is
worth measuring then.

## Reaching watches through Gadgetbridge's broadcast intents

|  |  |
|---|---|
| **Rejected** | 2026-10-11, looking for a way to support open watches |
| **Replaced by** | *Lapacho Watch*, a plugin app holding the Bluetooth permission and talking to a small Lapacho app on each watch |

Gadgetbridge already talks to Bangle.js, PineTime, Pebble, Amazfit and more,
and other apps can push data through it with Android broadcast intents. A
broadcast reaches any app on the phone that listens for it, so every clip
sent to the watch would be readable by any installed app: a clipboard leak
by design (a user on the Espruino forum flagged the same route as a security
risk). The keyboard keeps no Bluetooth permission either way; the plugin app
carries it, and uninstalling it takes it away.

**When to reopen.** If Gadgetbridge offers a channel restricted to one
calling app (a bound service checking the caller's signature, say).
