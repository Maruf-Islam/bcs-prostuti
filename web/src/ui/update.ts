// GitHub Pages lets browsers keep index.html for 10 minutes, so after a deploy a reload can still show the old site.
// version.json (written by every build) is fetched without cache; if its build id differs from this bundle's, the page
// is opened again under a new URL (?v=<build>), which no cache has seen.
import { useEffect, useState } from "react";

async function latestBuild(): Promise<string | null> {
  if (import.meta.env.DEV) return null;
  try {
    const r = await fetch(`./version.json?t=${Date.now()}`, { cache: "no-store" });
    return r.ok ? ((await r.json()).build as string) : null;
  } catch { return null; }
}

export function reloadTo(build: string) {
  const q = new URLSearchParams(location.search);
  q.set("v", build);
  location.replace(`${location.pathname}?${q}${location.hash}`);
}

/** On start: jump to a newer deploy straight away. Later (tab shown again): offer it, never interrupt a quiz. */
export function useNewerBuild(): string | null {
  const [newer, setNewer] = useState<string | null>(null);
  useEffect(() => {
    latestBuild().then((b) => { if (b && b !== __BUILD_ID__) reloadTo(b); });
    const on = () => {
      if (document.visibilityState !== "visible") return;
      latestBuild().then((b) => { if (b && b !== __BUILD_ID__) setNewer(b); });
    };
    document.addEventListener("visibilitychange", on);
    return () => document.removeEventListener("visibilitychange", on);
  }, []);
  return newer;
}
