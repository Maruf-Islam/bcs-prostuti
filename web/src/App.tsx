import { useEffect, useState } from "react";
import type { Session } from "@supabase/supabase-js";
import { DEV_CONTENT, isAllowed, supabase } from "./data/supabase";
import { hasContent, syncContent } from "./data/contentSync";
import { useKnobs } from "./data/settings";
import { Icon, type IconName } from "./ui/icons";
import { Card, Loading, Message } from "./ui/components";
import { go, useRoute } from "./ui/router";
import { NotAllowed, SignIn } from "./screens/SignIn";
import { VocabScreen } from "./screens/Vocab";
import { recordOpen } from "./data/activity";
import { reloadTo, useNewerBuild } from "./ui/update";
import { ExamsScreen } from "./screens/Exams";
import { NoteViewer, NotesScreen } from "./screens/Notes";
import { NoteEditor } from "./screens/NoteEditor";
import { ProgressScreen } from "./screens/Progress";
import { SettingsScreen } from "./screens/Settings";
import { BankScreen } from "./screens/Bank";
import { QuizScreen } from "./screens/Quiz";
import { CustomExamScreen } from "./screens/CustomExam";
import { MistakesScreen } from "./screens/Mistakes";

const TABS: { route: string; label: string; icon: IconName }[] = [
  { route: "vocab", label: "Vocab", icon: "book" },
  { route: "exams", label: "Exams", icon: "edit" },
  { route: "notes", label: "Notes", icon: "list" },
  { route: "progress", label: "Progress", icon: "date" },
  { route: "settings", label: "Settings", icon: "settings" },
];

type Gate = { s: "loading" } | { s: "signedOut" } | { s: "notAllowed"; email: string } | { s: "error"; msg: string } | { s: "ready"; email: string };

export function App() {
  const knobs = useKnobs();
  const newer = useNewerBuild();
  useEffect(() => {
    const t = knobs.theme;
    if (t === "light" || t === "dark") document.documentElement.dataset.theme = t;
    else delete document.documentElement.dataset.theme;
  }, [knobs.theme]);

  const [gate, setGate] = useState<Gate>({ s: "loading" });
  useEffect(() => {
    if (DEV_CONTENT) { setGate({ s: "ready", email: "dev (local content)" }); return; }
    const check = async (session: Session | null) => {
      if (!session) { setGate({ s: "signedOut" }); return; }
      const email = session.user.email ?? "";
      try { setGate((await isAllowed()) ? { s: "ready", email } : { s: "notAllowed", email }); }
      catch (e) {
        // offline with content already here: keep studying
        if (await hasContent()) setGate({ s: "ready", email }); else setGate({ s: "error", msg: String((e as Error).message ?? e) });
      }
    };
    supabase.auth.getSession().then(({ data }) => check(data.session));
    const { data: sub } = supabase.auth.onAuthStateChange((event, session) => {
      if (event === "SIGNED_IN" || event === "SIGNED_OUT") check(session);
    });
    return () => sub.subscription.unsubscribe();
  }, []);

  if (gate.s === "loading") return <Loading />;
  if (gate.s === "signedOut") return <SignIn />;
  if (gate.s === "notAllowed") return <NotAllowed email={gate.email} />;
  if (gate.s === "error") return <div className="app"><Message text={`Can't reach the server: ${gate.msg}`} kind="err" /></div>;
  return (
    <>
      {newer && (
        <div className="update-bar">
          <span>A newer version of the site is ready.</span>
          <button className="btn" onClick={() => reloadTo(newer)}>Reload</button>
        </div>
      )}
      <ContentGate email={gate.email} />
    </>
  );
}

/** First start downloads the content; later starts check for new content in the background. */
function ContentGate({ email }: { email: string }) {
  const [ready, setReady] = useState<boolean | null>(null);
  const [progress, setProgress] = useState("Preparing…");
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  useEffect(() => {
    (async () => {
      const have = await hasContent();
      setReady(have);
      try {
        const r = await syncContent(have ? () => {} : setProgress);
        if (have && r.changed.length) setNotice(`New content downloaded (${r.changed.length} file${r.changed.length > 1 ? "s" : ""}).`);
        setReady(true);
      } catch (e) {
        if (!have) setError(String((e as Error).message ?? e));
      }
    })();
  }, []);

  if (error) return (
    <div className="app"><div className="center"><Card style={{ maxWidth: 440 }}>
      <h2>Download failed</h2><p className="muted">{error}</p>
      <button className="btn" onClick={() => location.reload()}>Try again</button>
    </Card></div></div>
  );
  if (!ready) return <Loading text={progress} />;
  return <Shell email={email} notice={notice} onNotice={() => setNotice(null)} />;
}

function Shell({ email, notice, onNotice }: { email: string; notice: string | null; onNotice: () => void }) {
  const route = useRoute();
  const top = route.path[0] ?? "vocab";
  // the heatmap: every day the app is opened (also when it stays open past midnight) turns green
  useEffect(() => {
    recordOpen();
    const on = () => { if (document.visibilityState === "visible") recordOpen(); };
    document.addEventListener("visibilitychange", on);
    return () => document.removeEventListener("visibilitychange", on);
  }, []);
  const tab = TABS.some((t) => t.route === top) ? top : null;
  let screen;
  switch (top) {
    case "exams": screen = <ExamsScreen />; break;
    case "notes": screen = <NotesScreen />; break;
    case "progress": screen = <ProgressScreen />; break;
    case "settings": screen = <SettingsScreen email={email} />; break;
    case "bank": screen = <BankScreen key={route.path.join("/")} exam={route.path[1] ?? "all"} subject={route.path[2]} topic={route.path[3]} />; break;
    case "quiz": screen = <QuizScreen key={route.path.join("/") + "?" + route.query} mode={route.path[1] ?? "practice"} query={route.query} />; break;
    case "custom": screen = <CustomExamScreen />; break;
    case "note-edit": screen = <NoteEditor key={route.path[1]} id={route.path[1] ?? "new"} />; break;
    case "note": screen = <NoteViewer key={route.path[1]} sha={route.path[1] ?? ""} title={route.query.get("t") ?? ""} />; break;
    case "mistakes": screen = <MistakesScreen key={route.path.join("/")} subject={route.path[1]} topic={route.path[2]} />; break;
    default: screen = <VocabScreen />;
  }
  return (
    <div className="app">
      <Message text={notice} kind="ok" onClose={onNotice} />
      <main className={`screen ${tab ? "" : "notab"}`}>{screen}</main>
      {tab && (
        <div className="bottom-bar">
          <nav>
            {TABS.map((t) => (
              <button key={t.route} className={`tab ${tab === t.route ? "on" : ""}`} onClick={() => go([t.route])}>
                <span className="pill"><Icon name={t.icon} /></span>
                {t.label}
              </button>
            ))}
          </nav>
        </div>
      )}
    </div>
  );
}
