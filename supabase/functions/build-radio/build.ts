// Pure logic of `build-radio`: turns the Firestore catalog into radio station rows.
// Kept free of Deno/Supabase APIs so it can be tested locally with Node.
//
// Station rules mirror the app (RadioStationRepository.kt, RadioMood.kt) so the stations look
// the same as before; the difference is that the server now fixes each station's song order.

export interface Song {
  id: string;
  title: string;
  nameSinger: string;
  thumbnailUrl: string;
  audioUrl: string;
  lyricUrl: string;
  durationSec: number;
  categoryId: string;
  categoryName: string;
  views: number;
}

/** A Firestore song plus the fields only needed to build stations. */
export interface CatalogSong extends Song {
  singerIds: string[];
  displaySingerIds: string[];
  createdAtMs: number;
}

export interface Category { id: string; name: string }
export interface Singer { id: string; name: string; avatarUrl: string }

export type Source = "TOP" | "CATEGORY" | "SINGER" | "MOOD";

export interface StationRow {
  id: string;
  sort_order: number;
  name: string;
  description: string;
  source: Source;
  source_id: string;
  cover_url: string;
  badge_url: string;
  sleep_timer_minutes: number;
  program_started_at: string;
  songs: Song[];
  updated_at: string;
}

const POOL_SIZE = 100;
const SONGS_PER_STATION = 50;
const MIN_SONGS = 3;
const MAX_PER_SOURCE = 6;
const MAX_STATIONS = 12;
const MOOD_SORT_BASE = 100;

// ---------------------------------------------------------------- Firestore REST parsing

// deno-lint-ignore no-explicit-any
type FsValue = any;

function fsValue(v: FsValue): unknown {
  if (v == null) return null;
  if ("stringValue" in v) return v.stringValue;
  if ("integerValue" in v) return Number(v.integerValue);
  if ("doubleValue" in v) return Number(v.doubleValue);
  if ("booleanValue" in v) return v.booleanValue;
  if ("timestampValue" in v) return Date.parse(v.timestampValue);
  if ("arrayValue" in v) return (v.arrayValue.values ?? []).map(fsValue);
  if ("nullValue" in v) return null;
  return null;
}

// deno-lint-ignore no-explicit-any
function fields(doc: any): Record<string, unknown> {
  const out: Record<string, unknown> = {};
  for (const [k, v] of Object.entries(doc.fields ?? {})) out[k] = fsValue(v);
  return out;
}

// deno-lint-ignore no-explicit-any
function docId(doc: any): string {
  return String(doc.name ?? "").split("/").pop() ?? "";
}

const str = (v: unknown) => (typeof v === "string" ? v : "");
const num = (v: unknown) => (typeof v === "number" && Number.isFinite(v) ? v : 0);
const strList = (v: unknown) => (Array.isArray(v) ? v.filter((x) => typeof x === "string") : []);

/** Same mapping as FirestoreSong + toDomainSong in the app. */
// deno-lint-ignore no-explicit-any
export function parseSong(doc: any): CatalogSong {
  const f = fields(doc);
  const singerIds = strList(f.singerIds);
  const singerNames = strList(f.singerNames);
  const singerId = str(f.singerId);
  const singerName = str(f.singerName);
  const displaySingerIds = singerIds.length ? singerIds : singerId ? [singerId] : [];
  const displayNames = singerNames.length ? singerNames : singerName ? [singerName] : [];
  const artistText = displayNames.join(", ");
  return {
    id: docId(doc),
    title: str(f.title),
    nameSinger: artistText || singerName,
    thumbnailUrl: str(f.thumbnailUrl),
    audioUrl: str(f.audioUrl),
    lyricUrl: str(f.lyricUrl),
    durationSec: num(f.duration),
    categoryId: str(f.categoryId),
    categoryName: str(f.categoryName),
    views: num(f.views),
    singerIds,
    displaySingerIds,
    createdAtMs: num(f.createdAt),
  };
}

// deno-lint-ignore no-explicit-any
export function parseCategory(doc: any): Category {
  return { id: docId(doc), name: str(fields(doc).name) };
}

// deno-lint-ignore no-explicit-any
export function parseSinger(doc: any): Singer {
  const f = fields(doc);
  return { id: docId(doc), name: str(f.name), avatarUrl: str(f.avatarUrl) };
}

// ---------------------------------------------------------------- Moods (port of RadioMood.kt)

interface Mood {
  id: string;
  name: string;
  keywords?: string[];
  categories?: string[];
  maxDurationSec?: number;
  durationCategories?: string[];
  sleepTimerMinutes?: number;
}

const MOODS: Mood[] = [
  {
    id: "chill", name: "Thư giãn",
    keywords: ["chill", "mưa", "nắng", "gió", "mơ", "hoàng hôn", "bình yên", "sing me to sleep"],
  },
  {
    id: "sad", name: "Nhạc Buồn",
    keywords: [
      "buồn", "khóc", "nước mắt", "cô đơn", "alone", "đau", "chia tay", "ly biệt",
      "lặng im", "bỏ quên", "người dưng", "xa", "muộn", "quên", "faded",
    ],
  },
  { id: "love", name: "Tình yêu", keywords: ["yêu", "tình yêu", "thương", "hôn", "vợ", "love"] },
  {
    id: "party", name: "Sôi động",
    keywords: ["đu đưa", "bùa", "rượu", "like", "điên", "party", "vui"],
    maxDurationSec: 220,
    durationCategories: ["Tiếng Anh", "Hàn Quốc"],
  },
  { id: "focus", name: "Tập trung", categories: ["Tiếng Anh", "Trung Quốc", "Hàn Quốc"] },
  {
    id: "sleep", name: "Ngủ ngon",
    keywords: ["sleep", "mơ", "mưa", "đêm", "ru", "bình yên", "âm thầm", "gác lại âu lo"],
    sleepTimerMinutes: 30,
  },
];

const NON_WORD = /[^\p{L}\p{N}]+/gu;

function moodMatches(mood: Mood, song: Song): boolean {
  if (mood.categories?.includes(song.categoryName)) return true;
  if (
    mood.maxDurationSec != null && song.durationSec >= 1 && song.durationSec <= mood.maxDurationSec &&
    (!mood.durationCategories?.length || mood.durationCategories.includes(song.categoryName))
  ) return true;
  if (!mood.keywords?.length) return false;
  const words = ` ${song.title.toLowerCase().replace(NON_WORD, " ")} `;
  return mood.keywords.some((k) => words.includes(` ${k} `));
}

// ---------------------------------------------------------------- Stations

/** A station before its song order and start time are fixed. */
export interface StationDraft {
  id: string;
  sort_order: number;
  name: string;
  description: string;
  source: Source;
  source_id: string;
  cover_url: string;
  badge_url: string;
  sleep_timer_minutes: number;
  songs: Song[];
}

const playable = (s: Song) => s.audioUrl.trim() !== "";
const timed = (s: Song) => s.durationSec > 0;
const byViews = (a: Song, b: Song) => b.views - a.views;
const byId = (a: Song, b: Song) => (a.id < b.id ? -1 : a.id > b.id ? 1 : 0);
const sumViews = (songs: Song[]) => songs.reduce((t, s) => t + s.views, 0);

function distinctById<T extends Song>(songs: T[]): T[] {
  const seen = new Set<string>();
  return songs.filter((s) => (seen.has(s.id) ? false : (seen.add(s.id), true)));
}

/** Only the fields the app reads. */
export function toSong(s: Song): Song {
  return {
    id: s.id, title: s.title, nameSinger: s.nameSinger, thumbnailUrl: s.thumbnailUrl,
    audioUrl: s.audioUrl, lyricUrl: s.lyricUrl, durationSec: s.durationSec,
    categoryId: s.categoryId, categoryName: s.categoryName, views: s.views,
  };
}

/** Songs a station can play live: playable, with a known length, at most SONGS_PER_STATION. */
function program(songs: Song[]): Song[] {
  return distinctById(songs).filter((s) => playable(s) && timed(s)).slice(0, SONGS_PER_STATION).map(toSong);
}

export function buildStations(
  catalog: CatalogSong[],
  categories: Category[],
  singers: Singer[],
): StationDraft[] {
  const songs = catalog.filter(playable);
  const top = [...songs].sort(byViews).slice(0, POOL_SIZE);
  const latest = [...songs].sort((a, b) => b.createdAtMs - a.createdAtMs).slice(0, POOL_SIZE);
  const pool = distinctById([...top, ...latest]).sort(byViews);
  const categoryNames = new Map(categories.map((c) => [c.id, c.name]));
  const singerById = new Map(singers.map((s) => [s.id, s]));

  const drafts: StationDraft[] = [];

  if (top.length >= MIN_SONGS) {
    drafts.push({
      id: "top", sort_order: 0,
      name: "Top Hits", description: "Những bài hát được nghe nhiều nhất",
      source: "TOP", source_id: "",
      cover_url: top[0].thumbnailUrl, badge_url: top[1]?.thumbnailUrl ?? "",
      sleep_timer_minutes: 0,
      songs: program(top),
    });
  }

  const byCategory = new Map<string, CatalogSong[]>();
  for (const s of pool) {
    if (!s.categoryId) continue;
    byCategory.set(s.categoryId, [...(byCategory.get(s.categoryId) ?? []), s]);
  }
  [...byCategory.entries()]
    .filter(([, list]) => list.length >= MIN_SONGS)
    .sort(([, a], [, b]) => sumViews(b) - sumViews(a))
    .slice(0, MAX_PER_SOURCE)
    .forEach(([categoryId, list]) => {
      const name = categoryNames.get(categoryId) || list[0].categoryName || "Radio";
      drafts.push({
        id: `category_${categoryId}`, sort_order: 0,
        name, description: `Phòng nhạc ${name}`,
        source: "CATEGORY", source_id: categoryId,
        cover_url: list[0].thumbnailUrl, badge_url: list[1]?.thumbnailUrl ?? "",
        sleep_timer_minutes: 0,
        songs: program(songs.filter((s) => s.categoryId === categoryId).sort(byId)),
      });
    });

  const bySinger = new Map<string, CatalogSong[]>();
  for (const s of pool) {
    for (const id of s.displaySingerIds) bySinger.set(id, [...(bySinger.get(id) ?? []), s]);
  }
  [...bySinger.entries()]
    .filter(([, list]) => list.length >= MIN_SONGS)
    .sort(([, a], [, b]) => sumViews(b) - sumViews(a))
    .slice(0, MAX_PER_SOURCE)
    .forEach(([singerId, list]) => {
      const singer = singerById.get(singerId);
      if (!singer) return;
      drafts.push({
        id: `singer_${singerId}`, sort_order: 0,
        name: singer.name, description: `Tuyển tập ${singer.name}`,
        source: "SINGER", source_id: singerId,
        cover_url: list[0].thumbnailUrl, badge_url: singer.avatarUrl,
        sleep_timer_minutes: 0,
        songs: program(songs.filter((s) => s.singerIds.includes(singerId)).sort(byId)),
      });
    });

  const main = drafts.filter((d) => d.songs.length > 0).slice(0, MAX_STATIONS);
  main.forEach((d, i) => (d.sort_order = i));

  const moods: StationDraft[] = [];
  MOODS.forEach((mood, i) => {
    const matched = pool.filter((s) => moodMatches(mood, s));
    if (matched.length < MIN_SONGS) return;
    const list = program(matched);
    if (list.length === 0) return;
    moods.push({
      id: `mood_${mood.id}`, sort_order: MOOD_SORT_BASE + i,
      name: mood.name, description: mood.name,
      source: "MOOD", source_id: mood.id,
      cover_url: matched[0].thumbnailUrl, badge_url: "",
      sleep_timer_minutes: mood.sleepTimerMinutes ?? 0,
      songs: list,
    });
  });

  return [...main, ...moods];
}

// ---------------------------------------------------------------- Keeping programs stable

export interface ExistingRow {
  id: string;
  program_started_at: string;
  songs: Song[];
}

/**
 * Fixes order and start time. A station whose set of songs did not change keeps its order and
 * start time, so people listening are not thrown to another song when the job runs. A new or
 * changed station gets a fresh random order starting [nowIso].
 */
export function finalizeStations(
  drafts: StationDraft[],
  existing: ExistingRow[],
  nowIso: string,
  shuffle: <T>(list: T[]) => T[] = shuffleRandom,
): StationRow[] {
  const old = new Map(existing.map((r) => [r.id, r]));
  return drafts.map((d) => {
    const prev = old.get(d.id);
    const fresh = new Map(d.songs.map((s) => [s.id, s]));
    const sameSet = prev != null && prev.songs.length === d.songs.length &&
      prev.songs.every((s) => fresh.has(s.id));
    const songs = sameSet ? prev!.songs.map((s) => fresh.get(s.id)!) : shuffle(d.songs);
    return {
      ...d,
      songs,
      program_started_at: sameSet ? prev!.program_started_at : nowIso,
      updated_at: nowIso,
    };
  });
}

export function shuffleRandom<T>(list: T[]): T[] {
  const out = [...list];
  for (let i = out.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [out[i], out[j]] = [out[j], out[i]];
  }
  return out;
}
