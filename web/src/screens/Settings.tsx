import { useRef, useState } from "react";
import { useLiveQuery } from "dexie-react-hooks";
import { db, metaGet } from "../data/db";
import { DEV_CONTENT, supabase } from "../data/supabase";
import { syncContent } from "../data/contentSync";
import { canUndoImport, exportBackup, importBackup, parseBackup, summarize, undoImport, type BackupSummary } from "../data/backup";
import type { BackupFile } from "../data/types";
import { setKnob, useKnobs } from "../data/settings";
import { Card, Message, ScreenHeader, Stamp } from "../ui/components";
import { show } from "../core/bn";

export function SettingsScreen({ email }: { email: string }) {
  const knobs = useKnobs();
  const [msg, setMsg] = useState<{ text: string; kind?: "err" | "ok" } | null>(null);
  return (
    <>
      <ScreenHeader title="Settings" />
      <Message text={msg?.text ?? null} kind={msg?.kind} onClose={() => setMsg(null)} />
      <div className="grid">
      <BackupCard onMsg={setMsg} />
      <ContentCard onMsg={setMsg} />
      <Card>
        <h2>Theme</h2>
        <div className="row wrap" style={{ marginTop: 8 }}>
          {[["system", "System"], ["light", "Poster Light"], ["dark", "Dark Blue"]].map(([v, label]) => (
            <button key={v} className={`btn ${(knobs.theme ?? "system") === v ? "" : "outline"}`} onClick={() => setKnob("theme", v)}>{label}</button>
          ))}
        </div>
      </Card>
      <Card>
        <h2>Account</h2>
        <p className="muted">Signed in as <b>{email}</b></p>
        {!DEV_CONTENT && <button className="btn outline" onClick={() => supabase.auth.signOut()}>Sign out</button>}
        <p className="muted small" style={{ marginBottom: 0 }}>Signing out keeps your progress in this browser.</p>
      </Card>
      </div>
      <p className="muted small" style={{ textAlign: "center" }}>BCS Prostuti web · {__APP_VERSION__}</p>
    </>
  );
}

function ContentCard({ onMsg }: { onMsg: (m: { text: string; kind?: "err" | "ok" }) => void }) {
  const counts = useLiveQuery(async () => ({
    q: await db.questions.count(), v: await db.vocab.count(), m: await db.memo.count(), at: await metaGet("content.updatedAt"),
  }), []);
  const [busy, setBusy] = useState<string | null>(null);
  async function check() {
    setBusy("Checking…");
    try {
      const r = await syncContent(setBusy);
      onMsg({ text: r.changed.length ? `Downloaded: ${r.changed.join(", ")}` : "Content is up to date", kind: "ok" });
    } catch (e) { onMsg({ text: `Check failed: ${(e as Error).message}`, kind: "err" }); }
    setBusy(null);
  }
  return (
    <Card>
      <h2>Study content</h2>
      <div className="row wrap" style={{ marginTop: 6 }}>
        <Stamp>{counts?.q ?? 0} questions</Stamp><Stamp>{counts?.v ?? 0} words</Stamp><Stamp>{counts?.m ?? 0} idioms & items</Stamp>
      </div>
      <p className="muted small">Updated {counts?.at ? show(counts.at.slice(0, 10)) : "never"} · new content is checked every time you open the app</p>
      <button className="btn outline" disabled={busy != null} onClick={check}>{busy ?? "Check for new content"}</button>
    </Card>
  );
}

/** Phone ⇄ web: the phone's Settings → Backup file. Import replaces this browser's progress (undo once). */
function BackupCard({ onMsg }: { onMsg: (m: { text: string; kind?: "err" | "ok" }) => void }) {
  const input = useRef<HTMLInputElement>(null);
  const [pending, setPending] = useState<{ file: BackupFile; sum: BackupSummary } | null>(null);
  const undo = useLiveQuery(() => canUndoImport(), [], false);
  const mine = useLiveQuery(async () => ({ tasks: await db.tasks.count(), entries: await db.entries.count(), mistakes: await db.mistakes.count() }), []);

  async function pick(f: File | undefined) {
    if (!f) return;
    try {
      const b = parseBackup(await f.text());
      setPending({ file: b, sum: summarize(b) });
    } catch (e) { onMsg({ text: (e as Error).message, kind: "err" }); }
    if (input.current) input.current.value = "";
  }
  async function doImport() {
    if (!pending) return;
    await importBackup(pending.file, __APP_VERSION__);
    setPending(null);
    onMsg({ text: "Progress imported. (You can undo this once.)", kind: "ok" });
  }
  async function doExport() {
    const b = await exportBackup(__APP_VERSION__);
    const blob = new Blob([JSON.stringify(b)], { type: "application/json" });
    const a = document.createElement("a");
    const stamp = new Date().toISOString().slice(0, 16).replace(/[:T]/g, "-");
    a.href = URL.createObjectURL(blob); a.download = `bcs-web-backup-${stamp}.json`; a.click();
    setTimeout(() => URL.revokeObjectURL(a.href), 5000);
  }
  async function doUndo() {
    await undoImport();
    onMsg({ text: "Back to the progress you had before the import.", kind: "ok" });
  }

  return (
    <Card>
      <h2>Phone ⇄ web</h2>
      <p className="muted small">
        Your progress lives in this browser ({mine?.tasks ?? 0} tasks, {mine?.entries ?? 0} entries, {mine?.mistakes ?? 0} mistakes).
        To continue where you left off on the other device, move it with a backup file. The newer device wins: importing
        replaces what is here.
      </p>
      <ol className="small" style={{ paddingLeft: 20, margin: "4px 0 10px" }}>
        <li><b>Phone → web:</b> phone app → Settings → Backup → save the file → here: <i>Import phone backup</i>.</li>
        <li><b>Web → phone:</b> <i>Export for phone</i> → phone app → Settings → Restore → pick the file (your phone keeps its questions and notes).</li>
      </ol>
      <div className="row wrap">
        <button className="btn" onClick={() => input.current?.click()}>Import phone backup</button>
        <button className="btn outline" onClick={doExport}>Export for phone</button>
        {undo && <button className="btn text" onClick={doUndo}>Undo last import</button>}
      </div>
      <input ref={input} type="file" accept="application/json,.json" hidden onChange={(e) => pick(e.target.files?.[0])} />
      {pending && (
        <div className="msg" style={{ marginTop: 12 }}>
          <b>Replace this browser's progress?</b>
          <div className="small">
            File from {pending.sum.fromWeb ? "the web" : "the phone"} ({pending.sum.appVersion}), saved {show(pending.sum.exportedAt.slice(0, 16).replace("T", " "))} UTC:
            {" "}{pending.sum.tasks} tasks, {pending.sum.entries} entries, {pending.sum.mistakes} mistakes, {pending.sum.exams} exams.
          </div>
          <div className="row" style={{ marginTop: 8 }}>
            <button className="btn danger" onClick={doImport}>Replace</button>
            <button className="btn outline" onClick={() => setPending(null)}>Cancel</button>
          </div>
        </div>
      )}
    </Card>
  );
}
