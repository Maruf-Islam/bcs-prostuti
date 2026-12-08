import { useEffect, useRef, useState } from "react";
import { config, subjectLabel } from "../data/config";
import { useKnobs } from "../data/settings";
import { GENERAL, getWritten, saveWritten, shareWritten } from "../data/notes";
import { Loading, Message, ScreenHeader } from "../ui/components";
import { back } from "../ui/router";

/**
 * Write or change a note in the browser: title, subject and rich text (bold, headings, lists, highlight, quote, link).
 * id "new" = a new note. Saved in kv notes.written (travels with the backup); "Share with everyone" adds a copy to the
 * library (the phone gets it too).
 */
export function NoteEditor({ id }: { id: string }) {
  const knobs = useKnobs();
  const isNew = id === "new";
  const [loaded, setLoaded] = useState(isNew);
  const [title, setTitle] = useState("");
  const [subject, setSubject] = useState(GENERAL);
  const [share, setShare] = useState(false);
  const [shared, setShared] = useState(false);
  const [dirty, setDirty] = useState(false);
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState<string | null>(null);
  const body = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (isNew) return;
    getWritten(id).then((n) => {
      if (!n) { setMsg("This note was deleted."); return; }
      setTitle(n.title); setSubject(n.subject); setShared(!!n.shared?.length);
      setLoaded(true);
      requestAnimationFrame(() => { if (body.current) body.current.innerHTML = n.body; });
    });
  }, [id]);
  useEffect(() => {
    try { document.execCommand("defaultParagraphSeparator", false, "p"); } catch { /* old browser */ }
    if (isNew) body.current?.focus();
  }, [loaded]);
  // closing the tab with unsaved text asks first
  useEffect(() => {
    if (!dirty) return;
    const on = (e: BeforeUnloadEvent) => { e.preventDefault(); };
    addEventListener("beforeunload", on);
    return () => removeEventListener("beforeunload", on);
  }, [dirty]);

  async function save() {
    if (!title.trim() || busy) return;
    setBusy(true);
    const html = cleanHtml(body.current?.innerHTML ?? "");
    const n = await saveWritten({ id: isNew ? undefined : id, title: title.trim(), subject, body: html });
    let note: string | null = null;
    if (share && knobs.shareMine !== false) note = await shareWritten(n.id);
    setDirty(false); setBusy(false);
    if (note) sessionStorage.setItem("notes.msg", note);
    // a new note opens in the viewer (Back then returns to the list); an edited one goes back to where it came from
    if (isNew) location.replace(`#/note/${encodeURIComponent(n.id)}?t=${encodeURIComponent(n.title)}`);
    else back();
  }
  function leave() {
    if (dirty && !confirm("Discard your changes?")) return;
    setDirty(false); back();
  }
  const cmd = (c: string, v?: string) => { body.current?.focus(); document.execCommand(c, false, v); setDirty(true); };
  const block = (tag: string) => {
    const cur = String(document.queryCommandValue("formatBlock") || "").toLowerCase().replace(/[<>]/g, "");
    cmd("formatBlock", cur === tag ? "p" : tag);
  };
  function link() {
    const url = prompt("Link address (https://…)");
    if (url && /^https?:\/\//i.test(url.trim())) cmd("createLink", url.trim());
  }
  const tools: [string, string, () => void][] = [
    ["B", "Bold (Ctrl+B)", () => cmd("bold")], ["I", "Italic (Ctrl+I)", () => cmd("italic")], ["U", "Underline (Ctrl+U)", () => cmd("underline")],
    ["H2", "Heading", () => block("h2")], ["H3", "Small heading", () => block("h3")],
    ["• List", "Bullet list", () => cmd("insertUnorderedList")], ["1. List", "Numbered list", () => cmd("insertOrderedList")],
    ["Mark", "Highlight", () => cmd("hiliteColor", "#FFF3B0")], ["❝", "Quote", () => block("blockquote")],
    ["Link", "Link", link], ["—", "Line", () => cmd("insertHorizontalRule")], ["Clear", "Clear formatting", () => { cmd("removeFormat"); cmd("formatBlock", "p"); }],
  ];

  if (!loaded) return <><ScreenHeader title="Edit note" onBack={back} /><Message text={msg} kind="err" />{!msg && <Loading />}</>;
  return (
    <div onKeyDown={(e) => { if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "s") { e.preventDefault(); save(); } }}>
      <ScreenHeader title={isNew ? "New note" : "Edit note"} onBack={leave}
        trailing={<button className="btn" disabled={!title.trim() || busy} onClick={save}>{busy ? "Saving…" : "Save"}</button>} />
      <Message text={msg} onClose={() => setMsg(null)} />
      <div className="pad note-meta">
        <input className="field note-title" placeholder="Title" value={title}
          onChange={(e) => { setTitle(e.target.value); setDirty(true); }} />
        <select className="field" value={subject} onChange={(e) => { setSubject(e.target.value); setDirty(true); }} aria-label="Subject">
          {[GENERAL, ...config.subjects.map((x) => x.name)].map((x) => <option key={x} value={x}>{x === GENERAL ? "General" : subjectLabel(x)}</option>)}
        </select>
      </div>
      <div className="note-tools" onMouseDown={(e) => e.preventDefault()}>
        {tools.map(([label, tip, fn]) => <button key={tip} className="chip" title={tip} onClick={fn}>{label}</button>)}
      </div>
      <div ref={body} className="note-editor" contentEditable suppressContentEditableWarning
        data-placeholder="Write your note… (paste works too — formatting is tidied when you save)"
        onInput={() => setDirty(true)}
        onPaste={(e) => {
          const html = e.clipboardData.getData("text/html");
          if (!html) return; // plain text: the browser's own paste is fine
          e.preventDefault();
          document.execCommand("insertHTML", false, cleanHtml(html));
          setDirty(true);
        }} />
      <div className="pad">
        <label className="row" style={{ cursor: knobs.shareMine === false ? "default" : "pointer", opacity: knobs.shareMine === false ? 0.6 : 1 }}>
          <input type="checkbox" checked={share} disabled={knobs.shareMine === false} onChange={(e) => setShare(e.target.checked)} style={{ width: 20, height: 20 }} />
          <span className="grow"><b>{shared ? "Share this new version with everyone" : "Share with everyone"}</b><br />
            <span className="muted small">{knobs.shareMine === false
              ? "Sharing is off in Settings (“Share notes & quotes I add”)."
              : "Adds a copy to the shared library (the phone app gets it too). The shared copy can't be changed later — share when it's finished. Your own copy stays editable here."}</span></span>
        </label>
        <p className="muted small">Your notes are kept in this browser and in Settings → Export for phone (the backup file).</p>
      </div>
    </div>
  );
}

const KEEP = new Set(["P", "BR", "B", "STRONG", "I", "EM", "U", "S", "H1", "H2", "H3", "H4", "UL", "OL", "LI", "BLOCKQUOTE", "MARK",
  "A", "TABLE", "THEAD", "TBODY", "TR", "TH", "TD", "HR", "PRE", "CODE", "SUB", "SUP"]);
const DROP = new Set(["SCRIPT", "STYLE", "META", "LINK", "TITLE", "IFRAME", "OBJECT", "EMBED", "SVG", "IMG", "VIDEO", "AUDIO", "FORM", "INPUT", "BUTTON", "SELECT", "TEXTAREA", "NOSCRIPT", "TEMPLATE"]);

/**
 * Tidy pasted / edited HTML: only plain formatting tags stay, every attribute goes (except a link's http(s)/# href);
 * coloured-background spans become <mark>, bold spans <b>, italic spans <i>; div → p; H1 → H2 (the page title is H1).
 */
export function cleanHtml(html: string): string {
  const doc = new DOMParser().parseFromString(html, "text/html");
  const walk = (el: Element) => {
    for (const c of [...el.children]) {
      const tag = c.tagName;
      if (DROP.has(tag)) { c.remove(); continue; }
      walk(c);
      let keep: string | null = KEEP.has(tag) ? tag : null;
      if (tag === "DIV") keep = c.querySelector("p,div,ul,ol,table,h2,h3,blockquote") ? null : "P";
      if (tag === "H1") keep = "H2";
      if (tag === "SPAN" || tag === "FONT") {
        const st = (c as HTMLElement).style;
        const bg = st?.backgroundColor ?? "";
        if (bg && !/^(transparent|rgba\(0, 0, 0, 0\)|white|#fff(fff)?|rgb\(255, 255, 255\))$/i.test(bg)) keep = "MARK";
        else if (/^(bold|[6-9]00)$/.test(st?.fontWeight ?? "")) keep = "B";
        else if (st?.fontStyle === "italic") keep = "I";
      }
      if (!keep) { c.replaceWith(...c.childNodes); continue; }
      const out = keep === tag ? c : doc.createElement(keep);
      if (out !== c) { out.append(...c.childNodes); c.replaceWith(out); }
      const href = out.getAttribute("href");
      for (const a of [...out.attributes]) out.removeAttribute(a.name);
      if (keep === "A" && href && /^(https?:|#)/i.test(href.trim())) out.setAttribute("href", href.trim());
    }
  };
  walk(doc.body);
  // comments (Word / browser paste markers) and the empty paragraphs they leave
  const it = doc.createNodeIterator(doc.body, NodeFilter.SHOW_COMMENT);
  for (let c = it.nextNode(); c; c = it.nextNode()) c.parentNode?.removeChild(c);
  doc.body.querySelectorAll("p").forEach((p) => { if (!p.textContent?.trim() && !p.querySelector("br,hr")) p.remove(); });
  return doc.body.innerHTML.replace(/(<p><br><\/p>\s*)+$/i, "").trim();
}
