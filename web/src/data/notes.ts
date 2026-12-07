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
 * notifyAppReady, like the phone's NoteHtml.BRIDGE_JS) and an in-memory localStorage (a sandboxed frame has none),
 * both reported to the parent with postMessage. [token] lets the parent ignore other messages.
 */
export function withBridge(html: string, state: unknown, local: Record<string, string>, token: string): string {
  const j = (v: unknown) => JSON.stringify(v).replace(/</g, "\\u003c");
  const js = `<script>(function(){var T=${j(token)},S=${j(state)},M=${j(local)};
function P(t,v){try{parent.postMessage({bcsNote:T,t:t,v:v},"*")}catch(e){}}
window.notebookAppApi={getAppState:function(){return S},setAppState:function(o){S=o===undefined?null:o;P("state",S)},notifyAppReady:function(){}};
function mk(save){var m=save?M:{};return{getItem:function(k){return Object.prototype.hasOwnProperty.call(m,k)?m[k]:null},
setItem:function(k,v){m[k]=String(v);if(save)P("local",m)},removeItem:function(k){delete m[k];if(save)P("local",m)},
clear:function(){for(var k in m)delete m[k];if(save)P("local",m)},key:function(i){return Object.keys(m)[i]||null},get length(){return Object.keys(m).length}}}
try{Object.defineProperty(window,"localStorage",{value:mk(true),configurable:true})}catch(e){}
try{Object.defineProperty(window,"sessionStorage",{value:mk(false),configurable:true})}catch(e){}
document.addEventListener("click",function(e){var a=e.target&&e.target.closest&&e.target.closest("a[href]");if(a&&/^https?:/i.test(a.getAttribute("href")||"")){a.target="_blank";a.rel="noopener"}},true);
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
