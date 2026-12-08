import { useEffect, useMemo, useRef, useState } from "react";
import {
  addNote, deleteLocalNote, deleteWritten, editLibraryNote, editLocalNote, findDuplicate, GENERAL, getWritten, isWritten, localNotes,
  MAX_NOTE_BYTES, noteKey, saveWritten, shareWritten, titleOf, webEdits, writtenNotes, type NoteEdit,
} from "../data/notes";
import { config } from "../data/config";
import { useKnobs } from "../data/settings";
import { useLiveQuery } from "dexie-react-hooks";
import { listNotes, noteHtml, noteId, noteLocal, noteState, quotes, resetNote, saveNoteLocal, saveNoteState, withBridge, type NoteRow, type Quote } from "../data/notes";
import { subjectLabel } from "../data/config";
import { show } from "../core/bn";
import { shuffled, rng } from "../core/quiz";
import { Card, Loading, Message, ScreenHeader, Stamp } from "../ui/components";
import { back, go } from "../ui/router";

/** Notes tab: Study Notes (the community library's HTML notes) and Quotes. */
export function NotesScreen() {
  const [tab, setTab] = useState<"notes" | "quotes">(() => (sessionStorage.getItem("notes.tab") as "quotes") ?? "notes");
  const pick = (t: "notes" | "quotes") => { setTab(t); sessionStorage.setItem("notes.tab", t); };
  return (
    <>
      <ScreenHeader title="Notes" sub="Study notes and quotes for the written exam" />
      <div className="seg">
        <button className={tab === "notes" ? "on" : ""} onClick={() => pick("notes")}>Study Notes</button>
        <button className={tab === "quotes" ? "on" : ""} onClick={() => pick("quotes")}>Quotes</button>
      </div>
      {tab === "notes" ? <NoteList /> : <Quotes />}
    </>
  );
}

type Kind = "written" | "local" | "lib";
type ListedNote = NoteRow & { kind: Kind; hidden?: boolean; shared?: boolean };

/** A message for the Notes screens left by the editor (e.g. the share result), shown once. */
function takeMsg(): string | null {
  const m = sessionStorage.getItem("notes.msg");
  sessionStorage.removeItem("notes.msg");
  return m;
}

function NoteList() {
  const [lib, setLib] = useState<NoteRow[] | null>(null);
  const [err, setErr] = useState<string | null>(null);
  const [q, setQ] = useState("");
  const [subject, setSubject] = useState<string | null>(null);
  const [msg, setMsg] = useState<string | null>(takeMsg);
  const [pending, setPending] = useState<{ html: string; title: string } | null>(null);
  const [editMode, setEditMode] = useState(false);
  const [showHidden, setShowHidden] = useState(false);
  const [editing, setEditing] = useState<ListedNote | null>(null);
  const [refresh, setRefresh] = useState(0);
  const input = useRef<HTMLInputElement>(null);
  const mine = useLiveQuery(localNotes, [], []);
  // kv changes (written notes, renames) re-run this through the live query
  const written = useLiveQuery(writtenNotes, [], []);
  const edits = useLiveQuery(webEdits, [], {} as Record<string, NoteEdit>);
  useEffect(() => {
    listNotes(false).then((l) => l.length && setLib(l));
    // offline / library unreachable: still show own notes and the buttons
    listNotes(true).then(setLib).catch((e) => { setErr(String(e.message ?? e)); setLib((l) => l ?? []); });
  }, [refresh]);
  const sharedShas = new Set(written.flatMap((n) => n.shared ?? []));
  const all: ListedNote[] | null = lib && [
    ...written.map((n) => ({ sha: n.id, title: n.title, subject: n.subject, size: n.body.length, created_at: n.createdAt, kind: "written" as const, shared: !!n.shared?.length })),
    ...mine.map((n) => ({ sha: n.sha, title: n.title, subject: n.subject, size: n.html.length, created_at: n.addedAt, kind: "local" as const })),
    // my own shared copies are already listed as my written note
    ...lib.filter((n) => !sharedShas.has(n.sha)).map((n) => ({ ...n, ...pickEdit(edits[n.sha]), kind: "lib" as const })),
  ];
  const visible = (all ?? []).filter((n) => !n.hidden);
  const subjects = useMemo(() => [...new Set(visible.map((n) => n.subject))], [lib, mine, written, edits]);
  const hiddenCount = (all ?? []).length - visible.length;

  async function pick(f: File | undefined) {
    if (input.current) input.current.value = "";
    if (!f) return;
    if (f.size > MAX_NOTE_BYTES) { setMsg("That file is larger than 6 MB — too big for the shared library."); return; }
    const html = await f.text();
    if (!/<[a-z!]/i.test(html)) { setMsg("That doesn't look like an HTML file."); return; }
    const dup = await findDuplicate(await noteKey(html));
    if (dup) { setMsg(`This note already exists: “${dup}”.`); return; }
    setPending({ html, title: titleOf(html) ?? f.name.replace(/\.[^.]*$/, "") });
  }

  if (!all) return <Loading />;
  const s = q.trim().toLowerCase();
  const shown = (editMode && showHidden ? all.filter((n) => n.hidden) : visible)
    .filter((n) => (!subject || n.subject === subject) && (!s || n.title.toLowerCase().includes(s)))
    .sort((a, b) => (a.kind === "written" ? 0 : 1) - (b.kind === "written" ? 0 : 1) || a.title.localeCompare(b.title));
  return (
    <>
      <div className="pad row wrap">
        <input className="field grow" style={{ minWidth: 180 }} placeholder="Search notes" value={q} onChange={(e) => setQ(e.target.value)} />
        <button className="btn" onClick={() => go(["note-edit", "new"])}>+ New note</button>
        <button className="btn outline" onClick={() => input.current?.click()}>+ Import HTML</button>
        <button className={`btn ${editMode ? "" : "outline"}`} onClick={() => { setEditMode(!editMode); setShowHidden(false); }}>{editMode ? "Done" : "Edit"}</button>
      </div>
      <input ref={input} type="file" accept=".html,.htm,text/html" hidden onChange={(e) => pick(e.target.files?.[0])} />
      <Message text={msg} onClose={() => setMsg(null)} />
      {err && !lib?.length && <Message text={`Couldn't reach the shared library (${err.slice(0, 80)}) — showing notes saved in this browser.`} kind="err" />}
      {pending && <ImportNoteDialog title={pending.title} onCancel={() => setPending(null)}
        onSave={async (title, subj, share) => { const html = pending.html; setPending(null); setMsg("Saving…"); setMsg(await addNote(html, title, subj, share)); setRefresh((r) => r + 1); }} />}
      {editing && <EditNoteDialog note={editing} onClose={() => setEditing(null)} onMsg={setMsg} />}
      {editMode && <p className="muted small pad" style={{ margin: "6px 0 0" }}>Tap a note to rename it, change its subject, edit its text (notes you wrote) or delete / hide it.</p>}
      <div className="chips" style={{ paddingTop: 8 }}>
        <button className={`chip ${!subject && !showHidden ? "on" : ""}`} onClick={() => { setSubject(null); setShowHidden(false); }}>All · {visible.length}</button>
        {subjects.map((x) => <button key={x} className={`chip ${subject === x ? "on" : ""}`} onClick={() => setSubject(subject === x ? null : x)}>{subjectLabel(x)}</button>)}
        {editMode && hiddenCount > 0 && <button className={`chip ${showHidden ? "on" : ""}`} onClick={() => setShowHidden(!showHidden)}>Hidden · {hiddenCount}</button>}
      </div>
      {shown.length === 0 && <p className="muted pad">No notes{s ? " match" : " yet"}. Write one with “+ New note”, or import an HTML file.</p>}
      <div className="grid">{shown.map((n) => (
        <Card key={n.sha} className={editMode ? "editing" : ""} style={n.hidden ? { opacity: 0.6 } : undefined}
          onClick={() => (editMode ? setEditing(n) : go(["note", n.sha], { t: n.title }))}>
          <h3>{show(n.title)}</h3>
          <div className="row wrap" style={{ marginTop: 6 }}>
            <Stamp>{subjectLabel(n.subject)}</Stamp>
            {n.kind === "written" && <Stamp color="var(--secondary)">{n.shared ? "Mine · shared" : "Mine"}</Stamp>}
            {n.kind === "local" && <Stamp color="var(--ink2)">Private · this browser</Stamp>}
            {n.hidden && <Stamp color="var(--ink2)">Hidden</Stamp>}
            <span className="muted small grow">{Math.max(1, Math.round(n.size / 1024))} KB</span>
            {editMode && <span className="small" style={{ color: "var(--primary)", fontWeight: 600 }}>Edit ›</span>}
          </div>
        </Card>
      ))}</div>
    </>
  );
}

const pickEdit = (e: NoteEdit | undefined) => (e ? {
  ...(e.title ? { title: e.title } : {}), ...(e.subject ? { subject: e.subject } : {}), hidden: !!e.hidden,
} : {});

/** Subject choice for the note dialogs: "General" + the 10 subjects. */
function SubjectChips({ value, onChange }: { value: string; onChange: (s: string) => void }) {
  return (
    <div className="row wrap">{[GENERAL, ...config.subjects.map((x) => x.name)].map((x) =>
      <button key={x} className={`chip ${value === x ? "on" : ""}`} onClick={() => onChange(x)}>{x === GENERAL ? "General" : subjectLabel(x)}</button>)}
    </div>
  );
}

/**
 * Edit mode: rename / change subject, plus — notes I wrote: edit text, share, delete; private imported notes: delete;
 * library notes: hide or restore (the library itself can't be changed, so renames stay with this user).
 */
function EditNoteDialog({ note, onClose, onMsg }: { note: ListedNote; onClose: () => void; onMsg: (m: string) => void }) {
  const knobs = useKnobs();
  const [t, setT] = useState(note.title);
  const [subj, setSubj] = useState(note.subject);
  const [busy, setBusy] = useState(false);
  async function save() {
    if (!t.trim()) return;
    if (note.kind === "written") await saveWritten({ id: note.sha, title: t.trim(), subject: subj });
    else if (note.kind === "local") await editLocalNote(note.sha, t.trim(), subj);
    else await editLibraryNote(note.sha, { title: t.trim(), subject: subj });
    onClose();
  }
  async function remove() {
    if (!confirm(`Delete “${note.title}”? This can't be undone.`)) return;
    if (note.kind === "written") await deleteWritten(note.sha); else await deleteLocalNote(note.sha);
    onClose();
  }
  async function share() {
    setBusy(true);
    if (t.trim() !== note.title || subj !== note.subject) await saveWritten({ id: note.sha, title: t.trim() || note.title, subject: subj });
    onMsg(await shareWritten(note.sha));
    setBusy(false); onClose();
  }
  return (
    <div className="overlay" onClick={onClose}>
      <div className="dialog" onClick={(e) => e.stopPropagation()}>
        <h3>Edit note</h3>
        <label className="lbl">Title</label>
        <input className="field" value={t} onChange={(e) => setT(e.target.value)} onKeyDown={(e) => e.key === "Enter" && save()} />
        <label className="lbl">Subject</label>
        <SubjectChips value={subj} onChange={setSubj} />
        {note.kind === "lib" && <p className="muted small">A shared library note: your title, subject and hiding apply to you only (and travel with your backup).</p>}
        <div className="row wrap" style={{ marginTop: 14 }}>
          {note.kind === "written" && <button className="btn outline" onClick={() => { onClose(); go(["note-edit", note.sha]); }}>Edit text</button>}
          {note.kind === "written" && knobs.shareMine !== false && <button className="btn outline" disabled={busy} onClick={share}>{note.shared ? "Share again" : "Share with everyone"}</button>}
          {note.kind !== "lib" && <button className="btn text" style={{ color: "var(--error)" }} onClick={remove}>Delete</button>}
          {note.kind === "lib" && <button className="btn text" onClick={async () => { await editLibraryNote(note.sha, { hidden: !note.hidden }); onClose(); }}>{note.hidden ? "Restore (show again)" : "Hide this note"}</button>}
        </div>
        <div className="row" style={{ justifyContent: "flex-end", marginTop: 14 }}>
          <button className="btn outline" onClick={onClose}>Cancel</button>
          <button className="btn" disabled={!t.trim()} onClick={save}>Save</button>
        </div>
      </div>
    </div>
  );
}

/** Title + subject for a just-picked note, and whether it goes to the shared library. */
function ImportNoteDialog({ title, onSave, onCancel }: { title: string; onSave: (t: string, s: string, share: boolean) => void; onCancel: () => void }) {
  const knobs = useKnobs();
  const [t, setT] = useState(title);
  const [subj, setSubj] = useState(GENERAL);
  const [share, setShare] = useState(knobs.shareMine !== false);
  return (
    <div className="overlay" onClick={onCancel}>
      <div className="dialog" onClick={(e) => e.stopPropagation()}>
        <h3>Note details</h3>
        <label className="lbl">Title</label>
        <input className="field" value={t} onChange={(e) => setT(e.target.value)} />
        <label className="lbl">Subject</label>
        <SubjectChips value={subj} onChange={setSubj} />
        <label className="row" style={{ marginTop: 14, cursor: "pointer" }}>
          <input type="checkbox" checked={share} onChange={(e) => setShare(e.target.checked)} style={{ width: 20, height: 20 }} />
          <span className="grow"><b>Share with everyone</b><br /><span className="muted small">Goes to the shared library — you'll also see it in the phone app. The same file is never stored twice. Off = this browser only.</span></span>
        </label>
        <div className="row" style={{ justifyContent: "flex-end", marginTop: 14 }}>
          <button className="btn outline" onClick={onCancel}>Cancel</button>
          <button className="btn" disabled={!t.trim()} onClick={() => onSave(t.trim(), subj, share)}>Save</button>
        </div>
      </div>
    </div>
  );
}

/**
 * One HTML note in a sandboxed frame (scripts run, but it can't touch this app's data or sign-in). Its saved state
 * (answers, flipped cards …) goes to kv note.state.<same id as the phone>, so it travels with the backup.
 */
export function NoteViewer({ sha, title }: { sha: string; title: string }) {
  const [doc, setDoc] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);
  const [n, setN] = useState(0);
  const id = useRef<string>("");
  const token = useRef(Math.random().toString(36).slice(2));
  const frame = useRef<HTMLIFrameElement>(null);
  const [name, setName] = useState(title);
  const [msg, setMsg] = useState<string | null>(takeMsg);
  const mine = isWritten(sha);
  useEffect(() => {
    (async () => {
      try {
        if (mine) { const w = await getWritten(sha); if (w) setName(w.title); }
        id.current = await noteId(sha);
        const [html, state, local] = await Promise.all([noteHtml(sha), noteState(id.current), noteLocal(id.current)]);
        setDoc(withBridge(html, state, local, token.current));
      } catch (e) { setErr(String((e as Error).message ?? e)); }
    })();
  }, [sha, n]);
  useEffect(() => {
    const on = (e: MessageEvent) => {
      if (e.source !== frame.current?.contentWindow || e.data?.bcsNote !== token.current) return;
      if (e.data.t === "state") saveNoteState(id.current, e.data.v);
      else if (e.data.t === "local") saveNoteLocal(id.current, e.data.v);
    };
    addEventListener("message", on);
    return () => removeEventListener("message", on);
  }, []);
  async function reset() {
    if (!confirm("Reset this note? Your answers and progress inside it are cleared.")) return;
    await resetNote(id.current); setDoc(null); setN(n + 1);
  }
  return (
    <div style={{ display: "flex", flexDirection: "column", height: "calc(100dvh - 24px)" }}>
      <ScreenHeader title={show(name || "Note")} onBack={back} trailing={mine
        ? <button className="btn" onClick={() => go(["note-edit", sha])}>Edit</button>
        : <button className="btn text" onClick={reset}>Reset</button>} />
      <Message text={msg} onClose={() => setMsg(null)} />
      {err ? <Message text={err} kind="err" /> : !doc ? <Loading /> : (
        <iframe ref={frame} title={name} srcDoc={doc} sandbox="allow-scripts allow-popups allow-popups-to-escape-sandbox allow-forms allow-modals"
          style={{ flex: 1, width: "100%", border: 0, borderTop: "1.5px solid var(--ink)", background: "#fff" }} />
      )}
    </div>
  );
}

/** The quote without its own surrounding quotation marks (the card adds them). */
const bare = (t: string) => show(t.trim().replace(/^["'“”‘’«»]+|["'“”‘’«»]+$/g, ""));

function Quotes() {
  const [list, setList] = useState<Quote[] | null>(null);
  const [q, setQ] = useState("");
  const [revise, setRevise] = useState(false);
  useEffect(() => { quotes().then(setList); }, []);
  if (!list) return <Loading />;
  const s = q.trim().toLowerCase();
  const shown = list.filter((x) => !s || [x.text, x.meaning, x.author, x.topic].some((f) => f?.toLowerCase().includes(s)));
  if (revise && shown.length) return <Revise list={shown} onDone={() => setRevise(false)} />;
  return (
    <>
      <div className="pad row">
        <input className="field grow" placeholder="Search quotes" value={q} onChange={(e) => setQ(e.target.value)} />
        <button className="btn" disabled={!shown.length} onClick={() => setRevise(true)}>Revise</button>
      </div>
      <div className="muted small pad" style={{ marginTop: 6 }}>{shown.length} quotes · yours from the phone backup + the shared library</div>
      <div className="grid">{shown.map((x) => (
        <Card key={x.id}>
          <div style={{ fontSize: 17, fontStyle: "italic" }}>“{bare(x.text)}”</div>
          {x.author && <div style={{ textAlign: "right", fontWeight: 600 }}>— {show(x.author)}</div>}
          {x.meaning && <div className="muted" style={{ marginTop: 4 }}>{show(x.meaning)}</div>}
          {x.topic && <div className="small" style={{ marginTop: 6, color: "var(--secondary)", fontWeight: 600 }}>{show(x.topic)}</div>}
        </Card>
      ))}</div>
    </>
  );
}

/** Quote flashcards: see the quote, recall the meaning/author, tap to check. */
function Revise({ list, onDone }: { list: Quote[]; onDone: () => void }) {
  const [order] = useState(() => shuffled(list, rng(Date.now())));
  const [i, setI] = useState(0);
  const [open, setOpen] = useState(false);
  const x = order[i];
  return (
    <div className="pad">
      <div className="muted small">{i + 1} / {order.length}</div>
      <Card onClick={() => setOpen(true)} style={{ margin: "8px 3px 12px 0", minHeight: 180 }}>
        <div style={{ fontSize: 19, fontStyle: "italic" }}>“{bare(x.text)}”</div>
        {open ? (
          <>
            {x.author && <div style={{ textAlign: "right", fontWeight: 600 }}>— {show(x.author)}</div>}
            {x.meaning && <div style={{ marginTop: 6 }}>{show(x.meaning)}</div>}
            {x.topic && <div className="muted small" style={{ marginTop: 6 }}>{show(x.topic)}</div>}
          </>
        ) : <div className="muted small" style={{ marginTop: 12 }}>Who said it, and what does it mean? Tap to check.</div>}
      </Card>
      <div className="row">
        <button className="btn outline" onClick={onDone}>Done</button>
        <span className="grow" />
        <button className="btn" onClick={() => { if (i + 1 >= order.length) onDone(); else { setI(i + 1); setOpen(false); } }}>{i + 1 >= order.length ? "Finish" : "Next"}</button>
      </div>
    </div>
  );
}
