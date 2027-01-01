# Licensing

## Core and apps

`lapacho-core`, the other crates in this repository, the desktop app
(`apps/desktop`) and the Android app (`apps/mobile/android/app`) are free
software: you can redistribute them and/or modify them under the terms of the
GNU General Public License as published by the Free Software Foundation, either
version 3 of the License, or (at your option) any later version
(`GPL-3.0-or-later`).

They are distributed in the hope that they will be useful, but WITHOUT ANY
WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
PARTICULAR PURPOSE. See [`LICENSE`](LICENSE) for the full text.

## Versions already published

Every version up to and including `0.1.59` was published under **MIT OR
Apache-2.0**, at the user's choice, and stays under it: the change is not
retroactive. Both texts are in the source of those versions, at their tags.

## Plugins

Every plugin in this repository is free software under `GPL-3.0-or-later`, like
the core and the apps:

- the built-in ones, part of `lapacho-core`, and the plugin mechanism itself;
- *Lapacho Terms* (`apps/mobile/android/plugin-terms`);
- *Lapacho Voice*: the app (`apps/mobile/android/plugin-voice`) and its Rust
  part (`lapacho-voice`, `lapacho-voice-bridge`);
- the examples (`plugins/examples`).

Up to `0.1.59` the two plugin apps' Kotlin code and the examples carried no
licence of their own; from `0.1.60` they are under the GPL.

Plugins and integrations that Quebracho Digital develops outside this repository
may be closed. They are not part of Lapacho, and no release here contains them.

## Third-party content

The keyboard's dictionaries (`dict/` and `dictionaries/` under
`apps/mobile/android`) are adapted from hermitdave/FrequencyWords, counted over
[OpenSubtitles](http://www.opensubtitles.org/), and are under
[CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/), not the GPL.
Each has a `NOTICE-<lang>.txt` beside it, and a release carries them together in
`NOTICE-dictionaries.txt`. The emoji list is under the Unicode
License v3
([`NOTICE-emoji.txt`](apps/mobile/android/tools/NOTICE-emoji.txt)).

The desktop app carries Mermaid, under MIT
([`NOTICE-mermaid.txt`](apps/desktop/ui/vendor/NOTICE-mermaid.txt)).

The libraries inside each build, with their licences in full, are in the
`third-party-*.txt` files of its release, from `0.1.60` on.
[`tools/third-party/list.py`](tools/third-party/list.py) generates them. The
speech model of *Lapacho Voice* is not in any build: you download it and
import it (Parakeet TDT 0.6B v3, by NVIDIA, CC BY 4.0).

## Contributions

Unless you state otherwise, a contribution to this repository is licensed under
`GPL-3.0-or-later`, the same as the project.

---
Copyright © 2026 Leonardo Fishman · Quebracho Digital.
