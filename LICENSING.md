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

The **plugin mechanism** in the core is free software, under the GPL like the
rest of it. Concrete **plugin implementations** and proprietary integrations
developed by Quebracho Digital **are not** free software: they are closed and
represent the added value for customers.

In this repository, a plugin's code is under the GPL where its manifest says
so. Today that is `lapacho-voice` and `lapacho-voice-bridge`, the Rust part of
*Lapacho Voice*, whose `Cargo.toml` takes the workspace's licence. The built-in
plugins are part of `lapacho-core` and share its licence.

## Third-party content

The keyboard's dictionaries (`dict/` and `dictionaries/` under
`apps/mobile/android`) are adapted from hermitdave/FrequencyWords and are under
[CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/), not the GPL.
Each has a `NOTICE-<lang>.txt` beside it. The emoji list is under the Unicode
License v3
([`NOTICE-emoji.txt`](apps/mobile/android/tools/NOTICE-emoji.txt)).

The desktop app carries Mermaid, under MIT
([`NOTICE-mermaid.txt`](apps/desktop/ui/vendor/NOTICE-mermaid.txt)).

## Contributions

Unless you state otherwise, a contribution to the free parts is licensed under
`GPL-3.0-or-later`, the same as the project.

---
Copyright © 2026 Leonardo Fishman · Quebracho Digital.
