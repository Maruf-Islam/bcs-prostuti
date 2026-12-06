#!/usr/bin/env python3
"""Word Smart I vocabulary hub (HTML with an embedded `const DATA = [...]`) -> content/vocab/wordsmart.json.

    python3 scripts/vocab/wordsmart_hub.py NOTE/word_smart_bangla_vocabulary_hub.html

The hub's order is kept (its "groups" are 20 words each). The pack is written with "replace": true, so on import the
app removes Word Smart words that are no longer in the file and re-points the stacked days' vocab tasks to the new list
in order (see ContentImporter / VocabReplace). Ids are `ws-<slug>` and stay stable for words that remain.
Fields: k word, p part of speech, ph pronunciation, m English meaning, b Bangla meanings, n Word Smart notes,
s synonyms, a antonyms, e examples, d detailed Bangla (dictionary) lines.
"""
import json
import re
import sys
import unicodedata
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "content" / "vocab" / "wordsmart.json"


def nfc(s: str) -> str:
    return unicodedata.normalize("NFC", s.strip())


def slug(word: str) -> str:
    ascii_ = unicodedata.normalize("NFKD", word).encode("ascii", "ignore").decode()
    return re.sub(r"[^a-z0-9]+", "-", ascii_.lower()).strip("-")


def cap(k: str) -> str:
    return k[:1] + k[1:].lower()


def main() -> int:
    if len(sys.argv) != 2:
        print(__doc__)
        return 2
    html = Path(sys.argv[1]).read_text(encoding="utf-8")
    marker = "const DATA = "
    i = html.find(marker)
    if i < 0:
        print("no `const DATA = ` in the file", file=sys.stderr)
        return 1
    data, _ = json.JSONDecoder().raw_decode(html[i + len(marker):])
    vocab, seen = [], set()
    for n, d in enumerate(data):
        word = nfc(cap(d["k"]))
        wid = "ws-" + slug(word)
        if wid in seen:
            print(f"duplicate word {word}", file=sys.stderr)
            return 1
        seen.add(wid)
        clean = lambda xs: [nfc(x) for x in xs if nfc(x)]
        vocab.append({
            "id": wid,
            "word": word,
            "meaning_bn": nfc(d["b"]),
            "synonyms": clean(d.get("s", [])),
            "antonyms": clean(d.get("a", [])),
            "order": n + 1,
            "pos": nfc(d.get("p", "")),
            "definition": nfc(d.get("m", "")),
            "pronunciation": nfc(d.get("ph", "")),
            "notes": clean(d.get("n", [])),
            "examples": clean(d.get("e", [])),
            "detail": clean(d.get("d", [])),
            "source": f"Word Smart I · Group {n // 20 + 1}",
        })
    pack = {"schema": "bcs-content/1", "pack": "vocab-wordsmart", "replace": True, "vocab": vocab}
    OUT.write_text(json.dumps(pack, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(f"{OUT.relative_to(ROOT)}: {len(vocab)} words ({vocab[0]['word']} … {vocab[-1]['word']})")
    return 0


if __name__ == "__main__":
    sys.exit(main())
