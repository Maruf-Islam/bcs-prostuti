import { defineConfig, type Plugin } from "vitest/config";
import react from "@vitejs/plugin-react";
import { existsSync, readFileSync } from "node:fs";
import { join } from "node:path";

// App version shown in Settings = the Android app's version (version.properties), so a backup says which build wrote it.
const props = readFileSync(new URL("../version.properties", import.meta.url), "utf-8");
const versionName = /versionName\s*=\s*(\S+)/.exec(props)?.[1] ?? "dev";
/** Unique per build: written to version.json, which the running app polls to notice a newer deploy (ui/update.ts). */
const buildId = String(Date.now());

function versionFile(): Plugin {
  return {
    name: "bcs-version-file",
    apply: "build",
    generateBundle() { this.emitFile({ type: "asset", fileName: "version.json", source: JSON.stringify({ build: buildId, version: versionName }) }); },
  };
}

/**
 * `npm run dev` only: serve build/web-content (scripts/web/build_content.sh --no-upload) at /__dev-content/ so the app
 * can be tried with http://localhost:5173/?dev without signing in. apply: "serve" — never part of `vite build`, so no
 * book content can end up in the public site.
 */
function devContent(): Plugin {
  const dir = new URL("../build/web-content/", import.meta.url).pathname;
  return {
    name: "bcs-dev-content",
    apply: "serve",
    configureServer(server) {
      server.middlewares.use("/__dev-content", (req, res) => {
        const name = (req.url ?? "").split("?")[0].replace(/^\/+/, "");
        const file = join(dir, name);
        if (!/^[\w.-]+\.json$/.test(name) || !existsSync(file)) { res.statusCode = 404; res.end(); return; }
        res.setHeader("Content-Type", "application/json");
        res.end(readFileSync(file));
      });
    },
  };
}

export default defineConfig({
  // GitHub Pages serves the site under /bcs-prostuti-web/ — relative asset paths work there and locally
  base: "./",
  plugins: [react(), devContent(), versionFile()],
  define: { __APP_VERSION__: JSON.stringify(versionName), __BUILD_ID__: JSON.stringify(buildId) },
  server: { fs: { allow: [".."] } }, // content/config.json lives outside web/
  test: { environment: "node", include: ["src/**/*.test.ts"] },
});
