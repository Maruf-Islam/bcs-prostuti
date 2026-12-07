// Settings = config.json → settings (defaults) + the user's overrides in kv "settings.overrides" — the same key the
// phone uses, so a theme or exam date chosen on one side travels with the backup.
import { useLiveQuery } from "dexie-react-hooks";
import { config } from "./config";
import { db, kvGet, kvPut } from "./db";

export type Knobs = Record<string, unknown> & { theme?: string; examDate?: string | null; timezone?: string };
const KEY = "settings.overrides";

async function overrides(): Promise<Record<string, unknown>> {
  try { return JSON.parse((await kvGet(KEY)) ?? "{}"); } catch { return {}; }
}

export async function knobs(): Promise<Knobs> {
  return { ...config.settings, ...(await overrides()) } as Knobs;
}

export function useKnobs(): Knobs {
  return useLiveQuery(async () => {
    const row = await db.kv.get(KEY);
    let o = {};
    try { o = JSON.parse(row?.value ?? "{}"); } catch { /* keep defaults */ }
    return { ...config.settings, ...o } as Knobs;
  }, [], config.settings as Knobs);
}

/** Store one setting as an override (a value equal to the default removes the override). */
export async function setKnob(key: string, value: unknown): Promise<void> {
  const o = await overrides();
  if (JSON.stringify(config.settings[key]) === JSON.stringify(value)) delete o[key]; else o[key] = value;
  await kvPut(KEY, JSON.stringify(o));
}
