import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import "./ui/theme.css";
import { App } from "./App";

// The site loaded inside a note's frame (a link the note bridge didn't catch): never show the app or its sign-in there.
const framed = (() => { try { return window.self !== window.top; } catch { return true; } })();
createRoot(document.getElementById("root")!).render(
  framed
    ? <div style={{ padding: 24, fontFamily: "system-ui", textAlign: "center" }}>This link doesn't work inside a note. Use the back arrow above.</div>
    : <StrictMode><App /></StrictMode>,
);
