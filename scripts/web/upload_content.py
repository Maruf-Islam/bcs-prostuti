#!/usr/bin/env python3
"""Upload the web content (build/web-content/*.json) to the private Supabase bucket "web-content" (WEB_PLAN.md).

Writes manifest.json = {schema, updatedAt, files:[{path, sha256, size}]}; the web app downloads only files whose
sha256 changed. Needs SUPABASE_SECRET_KEY (Project Settings → API Keys → secret key) in the repo-root .env — never
printed, logged or committed. The project URL comes from content/config.json → community.url.

  python3 scripts/web/upload_content.py [--dir build/web-content] [--dry-run]
"""
import argparse
import datetime
import hashlib
import json
import os
import sys
import urllib.error
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
BUCKET = "web-content"


def secret_key():
    key = os.environ.get("SUPABASE_SECRET_KEY", "").strip()
    env = os.path.join(ROOT, ".env")
    if not key and os.path.exists(env):
        for line in open(env, encoding="utf-8"):
            if line.strip().startswith("SUPABASE_SECRET_KEY="):
                key = line.split("=", 1)[1].strip().strip('"').strip("'")
    return key


def put(url, key, path, data, content_type="application/json"):
    req = urllib.request.Request(
        f"{url}/storage/v1/object/{BUCKET}/{path}", data=data, method="POST",
        headers={"apikey": key, "Authorization": f"Bearer {key}", "Content-Type": content_type,
                 "x-upsert": "true", "Cache-Control": "no-cache"},
    )
    try:
        with urllib.request.urlopen(req, timeout=120) as r:
            r.read()
    except urllib.error.HTTPError as e:
        body = e.read().decode("utf-8", "replace")[:300]
        sys.exit(f"upload of {path} failed: HTTP {e.code} {body}")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dir", default=os.path.join(ROOT, "build", "web-content"))
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args()

    cfg = json.load(open(os.path.join(ROOT, "content", "config.json"), encoding="utf-8"))
    url = (cfg.get("community") or {}).get("url", "").rstrip("/")
    if not url:
        sys.exit("content/config.json → community.url is empty")
    names = sorted(n for n in os.listdir(a.dir) if n.endswith(".json") and n != "manifest.json")
    if not names:
        sys.exit(f"nothing in {a.dir} — run scripts/web/build_content.sh first")

    files = []
    for n in names:
        data = open(os.path.join(a.dir, n), "rb").read()
        files.append({"path": n, "sha256": hashlib.sha256(data).hexdigest(), "size": len(data)})
    manifest = {"schema": "bcs-web-content/1",
                "updatedAt": datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds"),
                "files": files}
    for f in files:
        print(f"  {f['path']:<40} {f['size'] / 1024:>8.0f} KB")
    # also on disk: `npm run dev` serves this folder (web/vite.config.ts → devContent)
    with open(os.path.join(a.dir, "manifest.json"), "w", encoding="utf-8") as out:
        json.dump(manifest, out, ensure_ascii=False, indent=1)
    if a.dry_run:
        print("dry run — nothing uploaded")
        return

    key = secret_key()
    if not key:
        sys.exit("SUPABASE_SECRET_KEY missing: add it to .env (Supabase → Project Settings → API Keys → secret key)")

    # only files that differ from the manifest already online
    old = {}
    try:
        req = urllib.request.Request(f"{url}/storage/v1/object/{BUCKET}/manifest.json",
                                     headers={"apikey": key, "Authorization": f"Bearer {key}"})
        with urllib.request.urlopen(req, timeout=60) as r:
            old = {f["path"]: f["sha256"] for f in json.loads(r.read()).get("files", [])}
    except urllib.error.HTTPError:
        pass
    sent = 0
    for f in files:
        if old.get(f["path"]) == f["sha256"]:
            continue
        put(url, key, f["path"], open(os.path.join(a.dir, f["path"]), "rb").read())
        sent += 1
    # manifest last, so no browser sees a file list whose files aren't uploaded yet
    put(url, key, "manifest.json", json.dumps(manifest, ensure_ascii=False, indent=1).encode("utf-8"))
    print(f"web content: {sent} file(s) uploaded, {len(files) - sent} unchanged")


if __name__ == "__main__":
    main()
