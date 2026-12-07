import { createClient } from "@supabase/supabase-js";
import { config } from "./config";

// The community project (config.json → community): its public key is meant to be inside apps; what a signed-in user
// may download is decided by the storage policy in scripts/web/supabase_web.sql.
export const supabase = createClient(config.community.url, config.community.key, {
  auth: { persistSession: true, autoRefreshToken: true, storageKey: "bcs-web-auth" },
});

export const CONTENT_BUCKET = "web-content";

/** Dev server only (`npm run dev`): content is served from build/web-content without signing in. */
export const DEV_CONTENT = import.meta.env.DEV && new URLSearchParams(location.search).has("dev");

export async function isAllowed(): Promise<boolean> {
  if (DEV_CONTENT) return true;
  const { data, error } = await supabase.rpc("web_is_allowed");
  if (error) throw new Error(error.message);
  return data === true;
}
