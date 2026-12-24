# Using Lapacho on the desktop

Lapacho watches your clipboard, keeps a searchable history, and makes sure
passwords and other secrets are never shown in plain text. It lives in the
system tray.

## Install and start

```bash
./install.sh
```

Installs the binary, icons and a desktop entry under `~/.local` (no root).
Start it from your application menu; it goes straight to the tray. There is one
Lapacho per session: opening it again shows the window of the one running. Building
from source is covered in the [README](../README.md#development).

## Shortcuts

| Shortcut | Action |
|----------|--------|
| **Ctrl+Shift+Alt+L** | Show / hide the main window. |
| **Ctrl+Shift+Alt+V** | Quick search: opens a search box over your apps. Type to filter, ↑/↓ to move, **Enter** copies the highlighted clip and closes it, **Esc** closes. |
| **Ctrl+Shift+Alt+D** (hold) | Dictate: speak while you hold it; on release the text is on the clipboard, ready for Ctrl+V. Needs the voice model, see [Dictation](#dictation). |

## Tray menu

Click the tray icon for your recent clips — pick one to copy it back to the
clipboard — plus **Buscar…** (quick search), **Open Lapacho…** and **Quit**.
Pinned (and vaulted) clips come first, then a separator, then the rest in the
order you copied them. When the last copy is an image, the tray icon shows its
thumbnail, with a thin grey frame so a dark one stays visible — pinned items don't change that.

## The main window

Every clip is captured automatically. Each row has these actions:

| Button | Action |
|--------|--------|
| ⧉ | Copy the original content back to the clipboard. |
| ⤢ | Open it in its own window, with rendering for Markdown, JSON, SVG and Mermaid; **‹ ›** step to the previous and next clip without closing it, and [plugins](#plugins) run from here. |
| 🔒 | "This is a secret": mask it, and remember that for this content. |
| 🏷 | Give it a name, so you can find it by what it is (Enter saves, Esc cancels). |
| 📍 / 📌 | Pin: exempt from the history size limit. |
| 💾 / 🗄 | Vault: keep it on disk even if the persistence mode would drop it (asks for a second click on secrets). |
| ✕ | Delete. |

**Search** filters the whole history, names included.

## Skins

The same `skin.toml` the Android keyboard reads (see
[USAGE_MOBILE.md](USAGE_MOBILE.md#skins)) sets the window's colours: put it
at `~/.local/share/digital.quebracho.lapacho/skin.toml` and open Lapacho
again. `background`, `key` (buttons and menus), `text` and `accent` (the
header and the main buttons), each optional. A file that doesn't parse is
ignored with the reason on stderr, and the default look stays. `[layout]` is the keyboard's only.

## Secrets

Lapacho classifies every clip as none / personal / credential / secret, using
the same rules on desktop and Android: passwords, API tokens, private keys,
card numbers, recovery codes, emails and phone numbers.

- Credentials show as `first3…last4`, secrets as `••••last4`: enough to tell
  two apart, never the full value or its length.
- Copying an item back (⧉, tray, quick search) always copies the **original**
  content — masking only affects what is shown.
- If Lapacho missed one, mark it with 🔒.

## Persistence

Choose what may be written to disk (the history is always encrypted):

| Mode | Stores |
|------|--------|
| **Paranoia** (default) | Only non-sensitive clips. |
| **Balanced** | Everything except secrets; credentials expire after the TTL. |
| **All** | Everything. |

**Sensitive TTL** (30 min, 2 h, 8 h or no limit) sets how long credentials
stay. Clips the mode does not store still appear during the session; they are
wiped from memory when they leave it. The vault (💾) is the per-item exception.

## Plugins

Plugins transform a clip. The result is a new clip, copied, and the
original stays; tick **Replace this clip** next to **Run** and the result
takes the original's place instead, as an edit would. Two come built in (below); the rest are external
commands, each declared by a JSON file in
`~/.local/share/digital.quebracho.lapacho/plugins/`:

```json
{
  "id": "uppercase",
  "name": "Uppercase Converter",
  "description": "Converts text to uppercase",
  "command": "tr",
  "args": ["a-z", "A-Z"]
}
```

The clip is passed on standard input (never as an argument), the command has a
timeout, and its output is sanitized before it is shown. The result is a new
clip; the original is left as it was.

Open a clip (⤢), pick the plugin, **Run**. If it fails — a wrong regular
expression, nothing matched — the reason shows next to the button.

### Search and replace

Built in, always first in the list. Type what to **Search** and what to
**Replace with**; every occurrence is replaced. Tick **Regular expression** to
search with a pattern, and use its groups in the replacement: search
`(\d+)-(\d+)-(\d+)`, replace with `$3/$2/$1`, and `2026-10-02` becomes
`02/10/2026`. If nothing matches it says so instead of making a copy.

### Terms: a request for your assistant

Built in. Copy the terms and conditions or the privacy policy you are about
to accept, open that clip, pick **Terms: request for my assistant**, **Run**. The new clip is a
request ready to paste into the AI assistant you use (Gemini, ChatGPT,
Claude, Lumo, a local model): what to look for, how to rate it, and the text
inside a fence the assistant is told never to take instructions from. Lapacho
sends nothing anywhere; you choose where to paste it. It is not legal advice,
and the request says so.

To skip the pasting and have **a model you run** answer (llama.cpp, Ollama,
LM Studio, or a Drupal site with `ai_provider_universal_terms`) with
**Analyse terms with my model**, copy
`terms-assistant.json` and `terms-assistant.py` from
[`plugins/examples/`](../plugins/examples/) into your plugins folder, and
write the server once beside them in `terms-assistant.local.json`:

```json
{"endpoint": "http://localhost:8080", "model": "35b-a3b-gguf:ud", "token": ""}
```

`model` can be any part of the server's id; if several match, the error
lists them. The report comes back as a new clip.

### Plugins that ask for values

A plugin can declare `params`; the window shows a field for each before it
runs, and the command gets each value as the environment variable
`LAPACHO_PARAM_<NAME>` — again never as an argument, so a value can't turn
into a flag or a second command:

```json
{
  "id": "prefix",
  "name": "Prefix every line",
  "description": "Puts a text before each line",
  "command": "sh",
  "args": ["-c", "while IFS= read -r l; do printf '%s%s\\n' \"$LAPACHO_PARAM_TEXT\" \"$l\"; done"],
  "params": [{ "name": "text", "label": "Prefix" }]
}
```

`name` is lowercase letters, digits and `_`. `kind` is `"text"` (the default)
or `"flag"`, a checkbox that arrives as `1` or `0`.

Writing your own: [PLUGINS.md](PLUGINS.md), with examples in
[`plugins/examples/`](../plugins/examples/).

## Dictation

Hold **Ctrl+Shift+Alt+D**, speak, let go: what you said is recognized on
this computer and put on the clipboard, so **Ctrl+V** pastes it and it is
in the history like anything you copy (a dictated password is masked like a
copied one). Nothing is sent anywhere, and the audio is kept only in memory
and erased once it is turned into text.

It needs a model, which Lapacho doesn't download for you. It is
**Parakeet TDT 0.6B v3** (NVIDIA, CC-BY-4.0, 640 MB): 25 European
languages — Spanish, English, Italian, Portuguese, French, German, Russian
among them — recognized without telling it which. Not Hebrew.

1. Download [`sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8.tar.bz2`](https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8.tar.bz2)
   (487 MB, from sherpa-onnx's releases).
2. Unpack it, and put the files that are inside its folder
   (`encoder.int8.onnx`, `decoder.int8.onnx`, `joiner.int8.onnx`,
   `tokens.txt`) in a `voice` folder next to the history:
   `~/.local/share/digital.quebracho.lapacho/voice/` on Linux,
   `~/Library/Application Support/digital.quebracho.lapacho/voice/` on macOS,
   `%APPDATA%\digital.quebracho.lapacho\voice\` on Windows.

The model loads while you speak (about 2 s) and is dropped after, so it
takes no memory between dictations. If nothing happens on release, the
log says why (no model, no microphone). On macOS the first dictation asks
for microphone access.

While you hold the keys a small window at the bottom of the screen shows
a waveform of what the microphone hears; on release it says what reached
the clipboard (or why nothing did) and closes itself. It never takes the
focus, so Ctrl+V still pastes where you were typing. Not yet: it can't
tell a password field from any other, so don't dictate secrets.

## Where things live (Linux)

| What | Where |
|------|-------|
| History (encrypted) | `~/.local/share/digital.quebracho.lapacho/history.db` |
| Encryption key | OS keyring (`digital.quebracho.lapacho` / `history-encryption-key`); fallback `history.key` next to the DB |
| Log | `~/.local/state/lapacho/lapacho.log` (previous run: `.log.1`) |
| Voice model | `~/.local/share/digital.quebracho.lapacho/voice/` |

The log never contains clipboard content. For per-capture timings, start with
`LAPACHO_TRACE=1 lapacho`.
