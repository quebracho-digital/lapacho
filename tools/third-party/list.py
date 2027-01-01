#!/usr/bin/env python3
"""Lists the third-party code inside a build, with its licences in full.

    list.py desktop --target x86_64-unknown-linux-gnu [--appdir DIR] > out.txt
    list.py app   --gradle deps.txt > out.txt    # Lapacho for Android
    list.py voice --gradle deps.txt > out.txt    # Lapacho Voice
    list.py terms --gradle deps.txt > out.txt    # Lapacho Terms

Run from the repository root. Rust crates come from `cargo tree` for that
target, with the licence files each crate ships. deps.txt is the output of
`gradle -q :<module>:dependencies --configuration releaseRuntimeClasspath`.
What neither knows (native code inside sherpa-onnx, JNA, Mermaid, the GStreamer
plugin Tauri puts in the .deb and the .rpm) is listed in this file, by hand:
NATIVE has to follow sherpa-onnx when its crate changes, and the run fails if
the versions differ. --appdir adds the system libraries
an AppImage carries, from the packages of the Debian or Ubuntu that built it;
one without a package or a copyright file stops the run.
"""
import argparse
import json
import os
import re
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
DICT = "apps/mobile/android/app/src/main/assets/dict/"

SHERPA = "1.13.8"
# What sherpa-onnx's prebuilt libraries contain, from cmake/ at v1.13.8.
NATIVE = [
    ("ONNX Runtime 1.28.2", "MIT", "https://github.com/microsoft/onnxruntime", ["onnxruntime", "onnxruntime-third-party-notices"]),
    ("sherpa-onnx 1.13.8", "Apache-2.0", "https://github.com/k2-fsa/sherpa-onnx", ["apache-2.0"]),
    ("kaldi-native-fbank 1.22.3", "Apache-2.0", "https://github.com/csukuangfj/kaldi-native-fbank", ["apache-2.0"]),
    ("KISS FFT", "BSD-3-Clause", "https://github.com/mborgerding/kissfft", ["kissfft"]),
    ("kaldi-decoder 0.3.0", "Apache-2.0", "https://github.com/k2-fsa/kaldi-decoder", ["apache-2.0"]),
    ("kaldifst", "Apache-2.0", "https://github.com/k2-fsa/kaldifst", ["apache-2.0"]),
    ("OpenFst 1.8.5", "Apache-2.0", "https://github.com/csukuangfj/openfst", ["apache-2.0"]),
    ("simple-sentencepiece 0.7", "Apache-2.0", "https://github.com/pkufool/simple-sentencepiece", ["apache-2.0"]),
    ("eSpeak NG and ucd-tools (ed530aa)", "GPL-3.0-or-later", "https://github.com/csukuangfj/espeak-ng", ["GPL"]),
    ("piper-phonemize (f3ff95a)", "MIT", "https://github.com/csukuangfj/piper-phonemize", ["piper-phonemize"]),
    ("hclust-cpp 2026-02-25", "BSD-2-Clause", "https://github.com/csukuangfj/hclust-cpp", ["hclust-cpp"]),
    ("Eigen 5.0.1", "MPL-2.0", "https://gitlab.com/libeigen/eigen", ["mpl-2.0"]),
    ("JSON for Modern C++ 3.12.0", "MIT", "https://github.com/nlohmann/json", ["nlohmann-json"]),
]
PORTAUDIO = ("PortAudio 19.7.0", "MIT", "https://www.portaudio.com", ["portaudio"])
# Tauri's bundler adds it to the .deb and the .rpm, already built.
GSTREAMER = ("gst-plugin-tauri 0.0.2 (libgsttauriasset.so)", "MIT OR Apache-2.0", "https://github.com/tauri-apps/tauri-gstreamer-plugin", ["gst-plugin-tauri", "apache-2.0"])
JNA = [
    ("Java Native Access", "Apache-2.0 OR LGPL-2.1-or-later", "https://github.com/java-native-access/jna", ["jna", "apache-2.0"]),
    ("libffi, inside JNA", "MIT", "https://github.com/libffi/libffi", ["libffi"]),
]
# By Maven group; one that is not here stops the run, so that it gets looked up.
GROUPS = {
    "androidx.": "Apache-2.0",
    "org.jetbrains": "Apache-2.0",
    "com.google.guava": "Apache-2.0",
    "net.java.dev.jna": None,  # JNA, above
}
# For crates that ship no licence file: the standard text of one they allow.
STANDARD = ["MIT", "Apache-2.0", "BSD-3-Clause", "MPL-2.0", "BSL-1.0"]
LICENCE_FILE = re.compile(r"(licen[sc]e|copying|unlicense|notice|copyright)", re.I)


def run(*cmd):
    return subprocess.run(cmd, cwd=ROOT, check=True, stdout=subprocess.PIPE, encoding="utf-8").stdout


def read(path):
    with open(path, encoding="utf-8", errors="replace") as f:
        return f.read().replace("\r\n", "\n").strip("\ufeff\n")


class List:
    def __init__(self):
        self.parts = []
        self.texts = {}  # licence text -> who it is for

    def text(self, body, who):
        key = " ".join(body.split())
        self.texts.setdefault(key, (body, []))[1].append(who)

    def section(self, title, lines):
        self.parts.append(f"{title}\n{'-' * len(title)}\n\n" + "\n".join(lines))

    def crates(self, package, target, manifest="Cargo.toml"):
        args = ["--locked", "--manifest-path", manifest]
        tree = run("cargo", "tree", *args, "-p", package, "--target", target, "-e", "normal", "--prefix", "none", "--format", "{p}")
        used = {tuple(line.split()[:2]) for line in tree.splitlines() if line.strip()}
        lines = []
        for p in sorted(json.loads(run("cargo", "metadata", *args, "--format-version", "1"))["packages"], key=lambda p: (p["name"], p["version"])):
            if p["source"] is None or (p["name"], "v" + p["version"]) not in used:
                continue
            who = f"{p['name']} {p['version']}"
            if p["name"] == "sherpa-onnx-sys" and p["version"] != SHERPA:
                sys.exit(f"sherpa-onnx-sys is {p['version']}: bring NATIVE up to date with its cmake/ folder")
            lines.append(f"{who}: {p['license'] or 'see its licence file'}, {p['repository'] or 'https://crates.io/crates/' + p['name']}")
            folder = os.path.dirname(p["manifest_path"])
            files = [f for f in sorted(os.listdir(folder)) if LICENCE_FILE.search(f) and not f.endswith((".rs", ".toml", ".html")) and os.path.isfile(os.path.join(folder, f))]
            for f in files:
                self.text(read(os.path.join(folder, f)), who)
            if not files:
                authors = re.sub(r" ?<[^>]*>", "", ", ".join(p["authors"]))
                lines[-1] += f" (no licence file in the crate; authors: {authors or 'see its repository'})"
                licence = next((x for x in STANDARD if x in re.split(r"[ /()]+", p["license"] or "")), None)
                if licence is None:
                    sys.exit(f"{who}: no licence file and no standard text for {p['license']}")
                self.text(read(os.path.join(HERE, "texts", licence.lower() + ".txt")), who)
        if not lines:
            sys.exit(f"no crates found for {package} on {target}")
        return lines

    def known(self, items):
        lines = []
        for name, licence, url, texts in items:
            lines.append(f"{name}: {licence}, {url}")
            for t in texts:
                self.text(read(os.path.join(ROOT, "LICENSE") if t == "GPL" else os.path.join(HERE, "texts", t + ".txt")), name)
        return lines

    def gradle(self, path):
        deps = {}
        for m in re.finditer(r"([\w.-]+):([\w.-]+):(\S+)(?: -> (\S+))?", read(path)):
            deps[f"{m[1]}:{m[2]}"] = m[4] or m[3]
        if not deps:
            sys.exit(f"{path} names no dependency: was the gradle command right?")
        lines = []
        for name, version in sorted(deps.items()):
            group = next((g for g in GROUPS if name.startswith(g)), None)
            if group is None:
                sys.exit(f"{name}: unknown licence, look it up and add its group to GROUPS")
            if GROUPS[group]:
                lines.append(f"{name}:{version}: {GROUPS[group]}")
                self.text(read(os.path.join(HERE, "texts/apache-2.0.txt")), f"{name} {version}")
        self.section("Libraries from Maven", lines)
        return deps

    def appdir(self, path):
        names = {f for _, _, files in os.walk(path) for f in files if ".so" in f}
        if not names:
            sys.exit(f"no libraries in {path}")
        owners = {}
        for line in run("dpkg-query", "-S", "*.so*").splitlines():
            package, _, file = line.partition(": ")
            if os.path.basename(file) in names:
                owners.setdefault(os.path.basename(file), package.split(",")[0])
        lines = []
        for package in sorted(set(owners.values())):
            version = run("dpkg-query", "-W", "-f", "${Version}", package)
            lines.append(f"{package} {version}")
            doc = f"/usr/share/doc/{package.split(':')[0]}/copyright"
            if os.path.exists(doc):
                self.text(read(doc), f"{package} {version}")
            else:
                sys.exit(f"{package}: no copyright file installed")
        if names - set(owners):
            sys.exit(f"no package owns {', '.join(sorted(names - set(owners)))}")
        self.section("System libraries inside the AppImage (not in the .deb or the .rpm)", lines)

    def write(self, title):
        out = [f"{title}: third-party code and its licences\n\nLapacho itself is GPL-3.0-or-later: https://github.com/quebracho-digital/lapacho\nGenerated by tools/third-party/list.py. The licence texts are at the end."]
        out += self.parts
        out.append("Licence texts\n=============")
        for body, who in sorted(self.texts.values(), key=lambda t: t[1][0].lower()):
            out.append("=" * 72 + "\n" + ", ".join(dict.fromkeys(who)) + "\n" + "=" * 72 + "\n\n" + body)
        sys.stdout.reconfigure(encoding="utf-8", newline="\n")
        print("\n\n".join(out))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("build", choices=["desktop", "app", "voice", "terms"])
    ap.add_argument("--target", default="aarch64-linux-android")
    ap.add_argument("--gradle")
    ap.add_argument("--appdir")
    a = ap.parse_args()
    if (a.build == "desktop") == bool(a.gradle):
        ap.error("--gradle goes with every build but desktop")
    out = List()
    if a.build == "desktop":
        out.section("Rust crates", out.crates("lapacho-desktop", a.target))
        out.section("Rust crates in the window (WebAssembly)", out.crates("lapacho-ui", "wasm32-unknown-unknown", "apps/desktop/ui/Cargo.toml"))
        out.section("Inside sherpa-onnx's prebuilt libraries (dictation)", out.known(NATIVE + [PORTAUDIO]))
        mermaid = read(os.path.join(ROOT, "apps/desktop/ui/vendor/NOTICE-mermaid.txt"))
        out.section("Mermaid", ["Draws the diagrams. Its notice, and the libraries it bundles, are below."])
        out.text(mermaid, "Mermaid")
        if "linux" in a.target:
            out.section("GStreamer plugin inside the .deb and the .rpm", out.known([GSTREAMER]))
        if a.appdir:
            out.appdir(a.appdir)
        return out.write(f"Lapacho for desktop ({a.target})")
    if a.build != "terms":
        package = {"app": "lapacho-mobile-bridge", "voice": "lapacho-voice-bridge"}[a.build]
        out.section("Rust crates", out.crates(package, a.target))
    deps = out.gradle(a.gradle)
    if "net.java.dev.jna:jna" in deps:
        out.section("Java Native Access", out.known(JNA))
    if a.build == "voice":
        out.section("Inside sherpa-onnx's prebuilt libraries", out.known(NATIVE))
    if a.build == "app":
        out.section("Data", ["Word lists (es, en): CC BY-SA 4.0", "Emoji list: Unicode License v3"])
        for lang in ("es", "en"):
            out.text(read(os.path.join(ROOT, DICT, f"NOTICE-{lang}.txt")), f"Word list, {lang}")
        out.text(read(os.path.join(ROOT, "apps/mobile/android/tools/NOTICE-emoji.txt")), "Emoji list")
    out.write({"app": "Lapacho for Android", "voice": "Lapacho Voice", "terms": "Lapacho Terms"}[a.build])


if __name__ == "__main__":
    main()
