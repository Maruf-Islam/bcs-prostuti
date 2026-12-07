import { useState } from "react";
import { supabase } from "../data/supabase";
import { Card, Message } from "../ui/components";

/** Email + password. The book content downloads only for emails the owner added to web_allowed. */
export function SignIn() {
  const [mode, setMode] = useState<"in" | "up">("in");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState<{ text: string; kind?: "err" | "ok" } | null>(null);

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true); setMsg(null);
    const creds = { email: email.trim().toLowerCase(), password };
    const { data, error } = mode === "in"
      ? await supabase.auth.signInWithPassword(creds)
      : await supabase.auth.signUp(creds);
    setBusy(false);
    if (error) setMsg({ text: error.message, kind: "err" });
    else if (mode === "up" && !data.session) setMsg({ text: "Account created — check your email to confirm it, then sign in.", kind: "ok" });
  }

  return (
    <div className="app">
      <div className="center">
        <div style={{ width: "100%", maxWidth: 420, textAlign: "left" }}>
          <div style={{ textAlign: "center", marginBottom: 12 }}>
            <img src="./icon.svg" alt="" width={72} height={72} />
            <h1 style={{ margin: "8px 0 0", fontSize: 30 }}>BCS Prostuti</h1>
            <div className="muted">বিসিএস প্রস্তুতি — daily routine, question bank, mistakes and notes</div>
          </div>
          <Card>
            <h2>{mode === "in" ? "Sign in" : "Create account"}</h2>
            <form onSubmit={submit}>
              <label className="lbl" htmlFor="email">Email</label>
              <input id="email" className="field" type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
              <label className="lbl" htmlFor="pw">Password</label>
              <input id="pw" className="field" type="password" autoComplete={mode === "in" ? "current-password" : "new-password"} minLength={6} required
                value={password} onChange={(e) => setPassword(e.target.value)} />
              <button className="btn block" style={{ marginTop: 16 }} disabled={busy}>{busy ? "…" : mode === "in" ? "Sign in" : "Create account"}</button>
            </form>
            <button className="btn text" style={{ marginTop: 8 }} onClick={() => { setMode(mode === "in" ? "up" : "in"); setMsg(null); }}>
              {mode === "in" ? "New here? Create an account" : "Have an account? Sign in"}
            </button>
            <p className="muted small" style={{ marginBottom: 0 }}>
              The study content opens for accounts Maruf has added. Your progress stays in this browser; move it to or from the
              phone app with a backup file (Settings).
            </p>
          </Card>
          <Message text={msg?.text ?? null} kind={msg?.kind} />
        </div>
      </div>
    </div>
  );
}

export function NotAllowed({ email }: { email: string }) {
  return (
    <div className="app">
      <div className="center">
        <Card style={{ maxWidth: 440, textAlign: "left" }}>
          <h2>Almost there</h2>
          <p>You're signed in as <b>{email}</b>, but this account isn't on the list yet. Ask Maruf to add this email, then reload the page.</p>
          <div className="row">
            <button className="btn" onClick={() => location.reload()}>Reload</button>
            <button className="btn outline" onClick={() => supabase.auth.signOut()}>Sign out</button>
          </div>
        </Card>
      </div>
    </div>
  );
}
