#!/usr/bin/env python3
"""Letter frequencies per language, for the keyboard's doubtful taps.

    letter_freq.py wikipedia es 12 > es.tsv      # running text, over the network
    letter_freq.py books pg2000.txt … > es.tsv   # Project Gutenberg files, local

Counts letters by the key that types them on Lapacho's layout: á is a, ü is u,
ç is c; ñ has its own key. Wikipedia: Wikimedia's own plain-text dump of
2023-11-01 (huggingface.co/datasets/wikimedia/wikipedia, CC BY-SA 3.0 and
GFDL), N blocks of 100 articles evenly spaced over it, so the same command
gives the same table. Only the counts are kept.
"""
import json, re, sys, time, unicodedata
from collections import Counter
from urllib.parse import urlencode
from urllib.request import Request, urlopen

DUMP = "20231101"


def key(c):
    if c == "ñ":
        return c
    base = unicodedata.normalize("NFD", c)[0]
    return base if "a" <= base <= "z" else None


def count(text, into):
    for c, n in Counter(unicodedata.normalize("NFC", text).lower()).items():
        if k := key(c):
            into[k] += n


def wikipedia(lang, blocks, into):
    """[blocks] runs of 100 articles, evenly spaced over the dump."""
    def rows(offset, length):
        url = "https://datasets-server.huggingface.co/rows?" + urlencode(
            {"dataset": "wikimedia/wikipedia", "config": f"{DUMP}.{lang}", "split": "train", "offset": offset, "length": length})
        for wait in (2, 10, 30, None):
            try:
                with urlopen(Request(url, headers={"User-Agent": "letter-freq/1.0"}), timeout=30) as r:
                    return json.load(r)
            except OSError as e:
                if wait is None:
                    raise SystemExit(f"{url}: {e}")
                time.sleep(wait)

    total = rows(0, 1)["num_rows_total"]
    for i in range(blocks):
        offset = i * total // blocks
        got = rows(offset, 100)["rows"]
        for row in got:
            count(row["row"]["text"], into)
        print(f"{DUMP}.{lang} rows {offset}-{offset + len(got) - 1} of {total}", file=sys.stderr)


def book(path, into):
    text = open(path, encoding="utf-8-sig").read()
    body = re.split(r"\*\*\* ?(?:START|END) OF TH[^\n]*\*\*\*", text)
    count(body[1] if len(body) == 3 else text, into)


letters = Counter()
if sys.argv[1] == "wikipedia":
    wikipedia(sys.argv[2], int(sys.argv[3]), letters)
else:
    for f in sys.argv[2:]:
        book(f, letters)
total = sum(letters.values())
print(f"# {total} letters")
for k, n in letters.most_common():
    print(f"{k}\t{100 * n / total:.3f}")
