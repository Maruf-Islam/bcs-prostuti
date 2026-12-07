// Downloads the private content files (questions, vocab, idioms, chapters) listed in manifest.json and caches them in
// IndexedDB. Only files whose sha256 changed are fetched; every download is hash-checked before it replaces anything.
import { db, metaGet, metaPut } from "./db";
import { invalidateBank } from "./bank";
import { CONTENT_BUCKET, DEV_CONTENT, supabase } from "./supabase";
import type { Chapter, MemoItem, Question, VocabWord } from "./types";

export interface ManifestFile { path: string; sha256: string; size: number }
export interface Manifest { schema: string; updatedAt: string; files: ManifestFile[] }
export interface SyncResult { changed: string[]; updatedAt: string }

async function fetchFile(path: string): Promise<ArrayBuffer> {
  if (DEV_CONTENT) {
    const r = await fetch(`/__dev-content/${path}`, { cache: "no-store" });
    if (!r.ok) throw new Error(`${path}: HTTP ${r.status}`);
    return r.arrayBuffer();
  }
  const { data, error } = await supabase.storage.from(CONTENT_BUCKET).download(`${path}?t=${Date.now()}`);
  if (error || !data) throw new Error(`${path}: ${error?.message ?? "no data"}`);
  return data.arrayBuffer();
}

export async function sha256Hex(buf: ArrayBuffer): Promise<string> {
  const h = await crypto.subtle.digest("SHA-256", buf);
  return [...new Uint8Array(h)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

const decode = (buf: ArrayBuffer) => JSON.parse(new TextDecoder("utf-8").decode(buf));

/** Store one downloaded file. Questions keep the file they came from (_file) so a new version replaces only its rows. */
async function store(path: string, rows: unknown[]): Promise<void> {
  if (path.startsWith("questions-")) {
    await db.transaction("rw", db.questions, async () => {
      await db.questions.where("_file").equals(path).delete();
      await db.questions.bulkPut((rows as Question[]).map((q) => ({ ...q, _file: path })));
    });
  } else if (path === "vocab.json") {
    await db.transaction("rw", db.vocab, async () => { await db.vocab.clear(); await db.vocab.bulkPut(rows as VocabWord[]); });
  } else if (path === "memo.json") {
    await db.transaction("rw", db.memo, async () => { await db.memo.clear(); await db.memo.bulkPut(rows as MemoItem[]); });
  } else if (path === "chapters.json") {
    await db.transaction("rw", db.chapters, async () => { await db.chapters.clear(); await db.chapters.bulkPut(rows as Chapter[]); });
  }
}

export async function hasContent(): Promise<boolean> {
  return (await metaGet("content.updatedAt")) != null;
}

/** Fetch the manifest and every changed file. [onProgress] gets "questions-bcs.json (2/7)". */
export async function syncContent(onProgress: (msg: string) => void = () => {}): Promise<SyncResult> {
  onProgress("Checking for new content…");
  const manifest = decode(await fetchFile("manifest.json")) as Manifest;
  if (!manifest.schema?.startsWith("bcs-web-content")) throw new Error("Unexpected manifest");
  const todo: ManifestFile[] = [];
  for (const f of manifest.files) if ((await metaGet(`content.hash.${f.path}`)) !== f.sha256) todo.push(f);
  for (const [i, f] of todo.entries()) {
    onProgress(`Downloading ${f.path} (${i + 1}/${todo.length}, ${Math.round(f.size / 1024)} KB)`);
    const buf = await fetchFile(f.path);
    if ((await sha256Hex(buf)) !== f.sha256) throw new Error(`${f.path}: download damaged (hash mismatch) — try again`);
    await store(f.path, decode(buf));
    await metaPut(`content.hash.${f.path}`, f.sha256);
  }
  // a file that left the manifest: drop its rows
  const listed = new Set(manifest.files.map((f) => f.path));
  for (const m of await db.meta.where("key").startsWith("content.hash.").toArray()) {
    const path = m.key.slice("content.hash.".length);
    if (!listed.has(path)) {
      if (path.startsWith("questions-")) await db.questions.where("_file").equals(path).delete();
      await db.meta.delete(m.key);
    }
  }
  await metaPut("content.updatedAt", manifest.updatedAt);
  if (todo.length) invalidateBank();
  return { changed: todo.map((f) => f.path), updatedAt: manifest.updatedAt };
}
