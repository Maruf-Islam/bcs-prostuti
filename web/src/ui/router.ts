// Tiny hash router (GitHub Pages serves one index.html, so routes live after "#"): "#/bank/bcs?subject=…".
import { useEffect, useState } from "react";

export interface Route { path: string[]; query: URLSearchParams }

function parse(): Route {
  const h = location.hash.replace(/^#\/?/, "");
  const [p, q = ""] = h.split("?");
  return { path: p.split("/").filter(Boolean).map(decodeURIComponent), query: new URLSearchParams(q) };
}

export function useRoute(): Route {
  const [r, setR] = useState(parse);
  useEffect(() => {
    const on = () => { setR(parse()); window.scrollTo(0, 0); };
    window.addEventListener("hashchange", on);
    return () => window.removeEventListener("hashchange", on);
  }, []);
  return r;
}

/** go(["bank", "bcs"], {subject: "…"}) */
export function go(path: string[], query?: Record<string, string | undefined>) {
  const q = new URLSearchParams();
  Object.entries(query ?? {}).forEach(([k, v]) => { if (v) q.set(k, v); });
  const s = q.toString();
  location.hash = "/" + path.map(encodeURIComponent).join("/") + (s ? "?" + s : "");
}

export const back = () => history.back();
