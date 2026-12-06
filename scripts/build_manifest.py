#!/usr/bin/env python3
"""Mirror the SHAREABLE part of content/ into the public updates repo clone and write manifest.json.

Usage: scripts/build_manifest.py <updates-repo-dir> [--only config.json,routine/x.json]

--only: publish just these paths (relative to content/); everything else is removed from the mirror. publish_public.sh
uses `--only config.json` by default (app updates only — no book-derived content in the public repo, user decision
2026-12-07).

Shareable (same rules as the app's sync/Manifest.kt SyncPlan.isShareable): .json / .csv / .html under content/, never
content/mistakes/ (personal), never folders starting with "_" or "." (content/_work/ …). Files that disappeared from content/
are removed from the mirror. manifest.json: {"schema":"bcs-manifest/1","updatedAt":…,"files":[{path,sha256,size,title?,subject?}]}
HTML notes: title = <title>; subject = the config subject whose id is the folder name (content/notes/<subject-id>/x.html).
"""
import datetime, hashlib, html, json, pathlib, re, shutil, sys

ROOT = pathlib.Path(__file__).resolve().parents[1]
CONTENT = ROOT / "content"
EXT = {".json", ".csv", ".html"}


def shareable(rel: pathlib.PurePosixPath) -> bool:
    parts = rel.parts
    if rel.suffix.lower() not in EXT or any(p.startswith(("_", ".")) for p in parts):
        return False
    if parts[0] in ("mistakes", "backups"):
        return False
    return str(rel) == "config.json" or len(parts) >= 2


def title_of(text: str):
    m = re.search(r"<title[^>]*>(.*?)</title>", text, re.I | re.S) or re.search(r"<h1[^>]*>(.*?)</h1>", text, re.I | re.S)
    if not m:
        return None
    t = re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", m.group(1)))).strip()
    return t or None


def main():
    args = sys.argv[1:]
    only = None
    if "--only" in args:
        i = args.index("--only")
        only = {p.strip() for p in args[i + 1].split(",") if p.strip()}
        del args[i:i + 2]
    if len(args) != 1:
        sys.exit(__doc__)
    out = pathlib.Path(args[0]).resolve()
    if not (out / ".git").exists():
        sys.exit(f"{out} is not a git clone of the updates repo")
    subjects = {s["id"]: s["name"] for s in json.loads((CONTENT / "config.json").read_text(encoding="utf-8"))["subjects"]}
    files, keep = [], set()
    for f in sorted(CONTENT.rglob("*")):
        if not f.is_file():
            continue
        rel = pathlib.PurePosixPath(f.relative_to(CONTENT).as_posix())
        if not shareable(rel) or (only is not None and str(rel) not in only):
            continue
        data = f.read_bytes()
        entry = {"path": str(rel), "sha256": hashlib.sha256(data).hexdigest(), "size": len(data)}
        if rel.suffix == ".html":
            if (t := title_of(data.decode("utf-8", "replace"))):
                entry["title"] = t
            if len(rel.parts) >= 3 and rel.parts[1] in subjects:
                entry["subject"] = subjects[rel.parts[1]]
        files.append(entry)
        dest = out / rel
        dest.parent.mkdir(parents=True, exist_ok=True)
        if not dest.exists() or dest.read_bytes() != data:
            shutil.copyfile(f, dest)
        keep.add(str(rel))
    # remove mirrored files that are no longer shared
    for f in out.rglob("*"):
        rel = f.relative_to(out).as_posix()
        if f.is_file() and not rel.startswith(".git/") and rel not in keep and rel not in ("manifest.json", "README.md", "latest.json"):
            if pathlib.PurePosixPath(rel).suffix.lower() in EXT:
                f.unlink()
    manifest = {"schema": "bcs-manifest/1", "updatedAt": datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds"), "files": files}
    (out / "manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(f"manifest: {len(files)} files → {out / 'manifest.json'}")


if __name__ == "__main__":
    main()
