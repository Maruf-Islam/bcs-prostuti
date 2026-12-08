import "fake-indexeddb/auto";
import { beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("./supabase", () => ({ supabase: {} })); // the library is not used here (no network in tests)
import { db, kvGet, kvPut } from "./db";
import { importBackup } from "./backup";
import {
  deleteWritten, editLibraryNote, getWritten, mergeNotesKv, mergeWritten, noteHtml, noteId, renderWritten, saveWritten,
  webEdits, WEB_EDITS, WRITTEN, writtenNotes, type WrittenNote,
} from "./notes";
import type { BackupFile } from "./types";

const n = (id: string, updatedAt: string, extra: Partial<WrittenNote> = {}): WrittenNote =>
  ({ id, title: id, subject: "General", body: "<p>x</p>", createdAt: "2026-12-01T00:00:00Z", updatedAt, ...extra });

describe("notes written on the web", () => {
  beforeEach(async () => { await db.delete(); await db.open(); });

  it("adds, edits and deletes a note (tombstone kept)", async () => {
    const a = await saveWritten({ title: "সমাস", subject: "বাংলা ভাষা ও সাহিত্য", body: "<p>দ্বন্দ্ব</p>" });
    expect(a.id).toMatch(/^n-/);
    await saveWritten({ id: a.id, title: "সমাস ২", subject: a.subject }); // rename keeps the body
    expect(await getWritten(a.id)).toMatchObject({ title: "সমাস ২", body: "<p>দ্বন্দ্ব</p>" });
    expect(await noteId(a.id)).toBe(a.id);
    expect(await noteHtml(a.id)).toContain("<h1>সমাস ২</h1>");
    await deleteWritten(a.id);
    expect(await writtenNotes()).toEqual([]);
    const raw = JSON.parse((await kvGet(WRITTEN))!);
    expect(raw).toHaveLength(1);
    expect(raw[0]).toMatchObject({ id: a.id, deleted: true, body: "" });
  });

  it("merges by id, newest wins (a tombstone beats an older copy)", () => {
    const m = mergeWritten([n("n-a", "2026-12-02"), n("n-b", "2026-12-05", { deleted: true })], [n("n-a", "2026-12-03", { title: "new" }), n("n-b", "2026-12-04"), n("n-c", "2026-12-01")]);
    expect(m.map((x) => [x.id, x.title, !!x.deleted])).toEqual([["n-a", "new", false], ["n-b", "n-b", true], ["n-c", "n-c", false]]);
  });

  it("a phone backup import keeps notes and renames made on the web", async () => {
    await saveWritten({ title: "Mine", subject: "General", body: "<p>keep</p>" });
    await editLibraryNote("abc", { title: "Renamed", hidden: true });
    const phone = { schema: "bcs-backup/1", exportedAt: "", appVersion: "1", dbVersion: 3, tasks: [], dayPlans: [], tracks: [],
      vocabProgress: [], exams: [], mistakes: [], entries: [], kv: [{ key: "settings.overrides", value: "{}" }, { key: WEB_EDITS, value: JSON.stringify({ def: { hidden: true } }) }] } as unknown as BackupFile;
    await importBackup(phone, "test");
    expect((await writtenNotes()).map((x) => x.title)).toEqual(["Mine"]);
    expect(await webEdits()).toEqual({ abc: { title: "Renamed", hidden: true }, def: { hidden: true } });
    expect(await kvGet("settings.overrides")).toBe("{}");
  });

  it("mergeNotesKv leaves other keys to the backup", () => {
    const out = mergeNotesKv([{ key: "x", value: "mine" }], [{ key: "x", value: "theirs" }]);
    expect(out).toEqual([{ key: "x", value: "theirs" }]);
  });

  it("renders a standalone page with the title escaped", () => {
    const html = renderWritten({ title: "a <b> & c", body: "<p>hi</p>" });
    expect(html).toContain("<title>a &lt;b&gt; &amp; c</title>");
    expect(html).toContain("<p>hi</p>");
  });

  it("ignores broken kv values", async () => {
    await kvPut(WRITTEN, "not json");
    expect(await writtenNotes()).toEqual([]);
  });
});
