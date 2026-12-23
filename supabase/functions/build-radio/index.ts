// Edge Function `build-radio`: rebuilds the live radio stations from the Firestore catalog
// and stores them in public.radio_stations. Called once a day by pg_cron (see supabase/cron.sql).
//
// Secrets (supabase secrets set ...):
//   FIREBASE_PROJECT_ID, FIREBASE_API_KEY  read the catalog through the Firestore REST API
//   RADIO_CRON_SECRET                      must match the x-cron-secret header sent by pg_cron
// Provided by Supabase: SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY.
//
// Deploy with --no-verify-jwt: the caller is checked with RADIO_CRON_SECRET instead.

import {
  buildStations,
  type CatalogSong,
  type Category,
  type ExistingRow,
  finalizeStations,
  parseCategory,
  parseSinger,
  parseSong,
  type Singer,
} from "./build.ts";

const env = (name: string) => {
  const value = Deno.env.get(name);
  if (!value) throw new Error(`Missing secret ${name}`);
  return value;
};

// deno-lint-ignore no-explicit-any
async function firestoreList(collection: string): Promise<any[]> {
  const project = env("FIREBASE_PROJECT_ID");
  const key = env("FIREBASE_API_KEY");
  // deno-lint-ignore no-explicit-any
  const docs: any[] = [];
  let pageToken = "";
  do {
    const url = new URL(
      `https://firestore.googleapis.com/v1/projects/${project}/databases/(default)/documents/${collection}`,
    );
    url.searchParams.set("pageSize", "300");
    url.searchParams.set("key", key);
    if (pageToken) url.searchParams.set("pageToken", pageToken);
    const res = await fetch(url);
    if (!res.ok) throw new Error(`Firestore ${collection}: ${res.status} ${await res.text()}`);
    const json = await res.json();
    docs.push(...(json.documents ?? []));
    pageToken = json.nextPageToken ?? "";
  } while (pageToken);
  return docs;
}

function restHeaders(): Record<string, string> {
  const key = env("SUPABASE_SERVICE_ROLE_KEY");
  const headers: Record<string, string> = { apikey: key, "Content-Type": "application/json" };
  // Legacy keys are JWTs and also go in Authorization; new sb_secret_ keys must not.
  if (key.startsWith("eyJ")) headers.Authorization = `Bearer ${key}`;
  return headers;
}

const restUrl = (path: string) => `${env("SUPABASE_URL")}/rest/v1/${path}`;

async function rest(path: string, init: RequestInit = {}): Promise<Response> {
  const res = await fetch(restUrl(path), {
    ...init,
    headers: { ...restHeaders(), ...(init.headers ?? {}) },
  });
  if (!res.ok) throw new Error(`${init.method ?? "GET"} ${path}: ${res.status} ${await res.text()}`);
  return res;
}

Deno.serve(async (req) => {
  if (req.headers.get("x-cron-secret") !== env("RADIO_CRON_SECRET")) {
    return new Response("Unauthorized", { status: 401 });
  }
  try {
    const [songDocs, categoryDocs, singerDocs] = await Promise.all([
      firestoreList("songs"),
      firestoreList("categories"),
      firestoreList("singers"),
    ]);
    const catalog: CatalogSong[] = songDocs.map(parseSong);
    const categories: Category[] = categoryDocs.map(parseCategory);
    const singers: Singer[] = singerDocs.map(parseSinger);

    const existing: ExistingRow[] = await (
      await rest("radio_stations?select=id,program_started_at,songs")
    ).json();

    const now = new Date().toISOString();
    const rows = finalizeStations(buildStations(catalog, categories, singers), existing, now);
    if (rows.length === 0) throw new Error("No station could be built; keeping the old ones.");

    await rest("radio_stations?on_conflict=id", {
      method: "POST",
      headers: { Prefer: "resolution=merge-duplicates,return=minimal" },
      body: JSON.stringify(rows),
    });

    const keep = rows.map((r) => `"${r.id.replaceAll('"', '\\"')}"`).join(",");
    await rest(`radio_stations?id=not.in.(${encodeURIComponent(keep)})`, {
      method: "DELETE",
      headers: { Prefer: "return=minimal" },
    });

    const changed = rows.filter((r) => r.program_started_at === now).map((r) => r.id);
    return Response.json({ stations: rows.length, changed, songs: catalog.length });
  } catch (e) {
    console.error(e);
    return Response.json({ error: String(e) }, { status: 500 });
  }
});
