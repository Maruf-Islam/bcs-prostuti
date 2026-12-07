import "fake-indexeddb/auto";
import { beforeEach, describe, expect, it } from "vitest";
import { db } from "./db";
import { canUndoImport, exportBackup, importBackup, parseBackup, undoImport } from "./backup";
import type { BackupFile } from "./types";

const phone: BackupFile = {
  schema: "bcs-backup/1", exportedAt: "2026-12-07T08:00:00Z", appVersion: "1.26 (27)", dbVersion: 3,
  tasks: [{ id: 41, type: "W_VOCAB", trackKey: "w:vocab", ref: "", items: ["ws-abate"], title: "English Vocabulary: 5 new words",
    subtitle: "", mandatory: true, status: "OPEN", createdDay: 20793, carriedDays: 0, sortOrder: 0 }],
  dayPlans: [], tracks: [{ trackKey: "w:vocab", cursor: 10, lastAssignedDay: 20793, cycle: 0 }], vocabProgress: [], exams: [],
  mistakes: [], kv: [{ key: "settings.overrides", value: "{\"routineId\":\"weekly-stack\"}" }],
  entries: [{ id: 7, kind: "prep", term: "Abide by", answer: "মেনে চলা", note: "", day: 20793, weekStart: 20792, createdAt: 1 }],
  questions: [{ id: "x" }, { id: "grad-abc", subject: "s", topic: "t", question: "q?", options: ["a", "b"], answer: "a",
    explanation: "", source: "", answerSource: "", confidence: "high" }], vocab: [{ id: "y" }],
};

describe("backup transfer", () => {
  beforeEach(async () => { await db.delete(); await db.open(); });

  it("imports a phone backup's progress and exports it back progress-only, ids kept", async () => {
    await importBackup(parseBackup(JSON.stringify(phone)), "test");
    expect(await db.tasks.get(41)).toBeTruthy();
    // content rows of the phone backup are ignored, the user's own rows (grad-/imp-) come along
    expect((await db.questions.toArray()).map((q) => q.id)).toEqual(["grad-abc"]);
    const out = await exportBackup("test");
    expect(out.progressOnly).toBe(true);
    expect((out.questions as { id: string; _file?: string }[]).map((q) => [q.id, q._file])).toEqual([["grad-abc", undefined]]);
    expect(out.tasks.map((t) => t.id)).toEqual([41]);
    expect(out.entries[0].term).toBe("Abide by");
    expect(out.kv).toEqual(phone.kv);
    // new rows continue after the imported ids
    const id = await db.entries.add({ kind: "ows", term: "a", answer: "b", note: "", day: 1, weekStart: 1, createdAt: 2 } as never);
    expect(id).toBe(8);
  });

  it("can undo an import", async () => {
    await db.entries.add({ kind: "ows", term: "mine", answer: "b", note: "", day: 1, weekStart: 1, createdAt: 2 } as never);
    await importBackup(phone, "test");
    expect(await canUndoImport()).toBe(true);
    await undoImport();
    expect((await db.entries.toArray()).map((e) => e.term)).toEqual(["mine"]);
    expect(await db.tasks.count()).toBe(0);
  });

  it("refuses other files and newer databases", () => {
    expect(() => parseBackup("{}")).toThrow();
    expect(() => parseBackup("nope")).toThrow();
    expect(() => parseBackup(JSON.stringify({ ...phone, dbVersion: 99 }))).toThrow(/newer/);
  });
});
