// Study notes (HTML) and quotes for the web — read from the community library (Supabase tables notes/quotes, readable
// by signed-in users) plus the user's own lists from the phone backup (kv notes.index / quotes / note.state.*).
import { db, kvGet, kvPut, metaGet, metaPut } from "./db";
import { supabase } from "./supabase";

export interface NoteRow { sha: string; title: string; subject: string; size: number; created_at: string }
export interface Quote { id: string; text: string; meaning: string; author: string; topic: string; origin?: string }

/** The phone's notes index (kv notes.index): its ids are where a note's saved state lives (note.state.<id>). */
interface PhoneNote { id: string; shareKey?: string | null; key?: string | null; hidden?: boolean }

async function phoneNotes(): Promise<PhoneNote[]> {
  try { return JSON.parse((await kvGet("notes.index")) ?? "[]"); } catch { return []; }
}

/** Same id the phone uses for this note: its own copy (shared from the phone) or "c-<sha12>" (CommunityKeys.noteId). */
export async function noteId(sha: string): Promise<string> {
  if (await db.localNotes.get(sha)) return "w-" + sha.slice(0, 12);
  const mine = (await phoneNotes()).find((n) => n.shareKey === sha || n.key === sha);
  return mine?.id ?? "c-" + sha.slice(0, 12);
}

const PAGE = 1000;
/** All notes in the library (cached for offline use). */
export async function listNotes(refresh = true): Promise<NoteRow[]> {
  const stored = await metaGet("notes.list");
  if (!refresh) return stored ? JSON.parse(stored) : [];
  try {
    const out: NoteRow[] = [];
    for (let from = 0; ; from += PAGE) {
      const { data, error } = await supabase.from("notes").select("sha,title,subject,size,created_at")
        .order("created_at", { ascending: true }).order("sha").range(from, from + PAGE - 1);
      if (error) throw error;
      out.push(...(data as NoteRow[]));
      if (!data || data.length < PAGE) break;
    }
    await metaPut("notes.list", JSON.stringify(out));
    return out;
  } catch (e) {
    if (stored) return JSON.parse(stored);
    throw e;
  }
}

export async function noteHtml(sha: string): Promise<string> {
  const local = await db.localNotes.get(sha);
  if (local) return local.html;
  const c = await db.noteHtml.get(sha);
  if (c) return c.html;
  const { data, error } = await supabase.from("notes").select("html").eq("sha", sha).single();
  if (error || !data) throw new Error(error?.message ?? "Note not found");
  await db.noteHtml.put({ sha, html: (data as { html: string }).html });
  return (data as { html: string }).html;
}

export const stateKey = (id: string) => `note.state.${id}`;
export async function noteState(id: string): Promise<unknown> {
  try { return JSON.parse((await kvGet(stateKey(id))) ?? "null"); } catch { return null; }
}
export async function saveNoteState(id: string, state: unknown): Promise<void> {
  await kvPut(stateKey(id), JSON.stringify(state ?? null));
}
export async function resetNote(id: string): Promise<void> {
  await db.kv.delete(stateKey(id));
  await db.meta.delete(`note.local.${id}`);
}
export async function noteLocal(id: string): Promise<Record<string, string>> {
  try { return JSON.parse((await metaGet(`note.local.${id}`)) ?? "{}"); } catch { return {}; }
}
export const saveNoteLocal = (id: string, v: Record<string, string>) => metaPut(`note.local.${id}`, JSON.stringify(v));

/**
 * The note page with the app's bridge at the top of <head>: window.notebookAppApi (getAppState / setAppState /
 * notifyAppReady, like the phone's NoteHtml.BRIDGE_JS — all return Promises, NotebookLM's API is async) and an in-memory localStorage (a sandboxed frame has none),
 * both reported to the parent with postMessage. [token] lets the parent ignore other messages.
 * Links: http(s) → new tab; "#section" → scroll inside the note (a srcdoc frame resolves "#x" against the SITE's
 * address, so the browser would load the whole site — and its sign-in page — into the frame); other relative links
 * are ignored (a note has no files next to it).
 */
export function withBridge(html: string, state: unknown, local: Record<string, string>, token: string): string {
  const j = (v: unknown) => JSON.stringify(v).replace(/</g, "\\u003c");
  const js = `<script>(function(){var T=${j(token)},S=${j(state)},M=${j(local)};
function P(t,v){try{parent.postMessage({bcsNote:T,t:t,v:v},"*")}catch(e){}}
window.notebookAppApi={getAppState:function(){return Promise.resolve(S)},setAppState:function(o){S=o===undefined?null:o;P("state",S);return Promise.resolve()},notifyAppReady:function(){return Promise.resolve()}};
function mk(save){var m=save?M:{};return{getItem:function(k){return Object.prototype.hasOwnProperty.call(m,k)?m[k]:null},
setItem:function(k,v){m[k]=String(v);if(save)P("local",m)},removeItem:function(k){delete m[k];if(save)P("local",m)},
clear:function(){for(var k in m)delete m[k];if(save)P("local",m)},key:function(i){return Object.keys(m)[i]||null},get length(){return Object.keys(m).length}}}
try{Object.defineProperty(window,"localStorage",{value:mk(true),configurable:true})}catch(e){}
try{Object.defineProperty(window,"sessionStorage",{value:mk(false),configurable:true})}catch(e){}
window.addEventListener("click",function(e){var a=e.target&&e.target.closest&&e.target.closest("a[href]");if(!a)return;var h=a.getAttribute("href")||"";
if(/^https?:/i.test(h)){a.target="_blank";a.rel="noopener";return}
if(/^(mailto:|tel:|javascript:|blob:|data:)/i.test(h))return;
e.preventDefault();
if(h.charAt(0)!=="#")return;
var id="";try{id=decodeURIComponent(h.slice(1))}catch(x){id=h.slice(1)}
var el=id?(document.getElementById(id)||document.getElementsByName(id)[0]):null;
if(el&&el.scrollIntoView)el.scrollIntoView({behavior:"smooth",block:"start"});else if(!id)window.scrollTo({top:0,behavior:"smooth"});
try{if(id&&location.hash!==h)history.replaceState(null,"",h)}catch(x){}
try{window.dispatchEvent(new HashChangeEvent("hashchange"))}catch(x){}
},true);
})();</script>`;
  const head = /<head[^>]*>/i.exec(html);
  return head ? html.slice(0, head.index + head[0].length) + js + html.slice(head.index + head[0].length) : js + html;
}

// ---------- quotes ----------
/** CommunityKeys.quoteKey: NFC + lower-case, without spaces, quotes and punctuation (। … dashes). */
export const quoteKey = (t: string) => t.normalize("NFC").toLowerCase().replace(/[\s\p{P}\p{S}।…—–]+/gu, "");

/** The user's quotes (kv "quotes", from the phone) + the library's quotes not in that list. */
export async function quotes(): Promise<Quote[]> {
  let mine: Quote[] = [];
  try { mine = JSON.parse((await kvGet("quotes")) ?? "[]"); } catch { /* none */ }
  let lib: Quote[] = [];
  {
    try {
      for (let from = 0; ; from += PAGE) {
        const { data, error } = await supabase.from("quotes").select("norm,text,meaning,author,topic")
          .order("created_at", { ascending: true }).order("norm").range(from, from + PAGE - 1);
        if (error) throw error;
        lib.push(...(data as (Quote & { norm: string })[]).map((q) => ({ ...q, id: "cq-" + q.norm.slice(0, 12), origin: "community" })));
        if (!data || data.length < PAGE) break;
      }
      await metaPut("quotes.lib", JSON.stringify(lib));
    } catch { lib = JSON.parse((await metaGet("quotes.lib")) ?? "[]"); }
  }
  const have = new Set(mine.map((q) => quoteKey(q.text)));
  return [...mine, ...lib.filter((q) => !have.has(quoteKey(q.text)))];
}

// ---------- importing a note ----------
export const GENERAL = "General";
/** CommunityKeys.noteKey: SHA-256 of the HTML without ASCII whitespace (the server computes the same). */
export async function noteKey(html: string): Promise<string> {
  const h = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(html.replace(/[ \t\n\r\f\v]+/g, "")));
  return [...new Uint8Array(h)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

/** <title>, else the first <h1>, else null (like the phone's NoteHtml.title). */
export function titleOf(html: string): string | null {
  const strip = (s: string) => s.replace(/<[^>]+>/g, "").replace(/&nbsp;/g, " ").replace(/&amp;/g, "&").replace(/\s+/g, " ").trim();
  const t = /<title[^>]*>([\s\S]*?)<\/title>/i.exec(html)?.[1] ?? /<h1[^>]*>([\s\S]*?)<\/h1>/i.exec(html)?.[1];
  return t && strip(t) ? strip(t).slice(0, 200) : null;
}

export const MAX_NOTE_BYTES = 6_000_000;

/** Already here? Library notes and private ones. */
export async function findDuplicate(sha: string): Promise<string | null> {
  const local = await db.localNotes.get(sha);
  if (local) return local.title;
  const lib = (await listNotes(false)).find((n) => n.sha === sha);
  return lib?.title ?? null;
}

/**
 * Add an imported note. share = into the community library (everyone, the phone too — a note already there is not stored
 * twice); otherwise kept in this browser only. Returns a message.
 */
export async function addNote(html: string, title: string, subject: string, share: boolean): Promise<string> {
  const sha = await noteKey(html);
  if (!share) {
    await db.localNotes.put({ sha, title, subject, html, addedAt: new Date().toISOString() });
    return "Saved in this browser only (not shared).";
  }
  const { error } = await supabase.from("notes").insert({ title, subject, html });
  if (error) {
    if (error.code === "23505" || /duplicate/i.test(error.message)) return "Someone already shared this same note — it is in the list.";
    await db.localNotes.put({ sha, title, subject, html, addedAt: new Date().toISOString() });
    return `Couldn't share it (${error.message.slice(0, 80)}) — saved in this browser only.`;
  }
  await db.noteHtml.put({ sha, html });
  await listNotes(true);
  return "Shared with everyone ✓ — it also appears in the phone app's Notes.";
}

export const localNotes = () => db.localNotes.toArray();
export async function deleteLocalNote(sha: string): Promise<void> {
  const id = "w-" + sha.slice(0, 12);
  await db.localNotes.delete(sha);
  await resetNote(id);
}
