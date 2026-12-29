import type { LyricLine } from '../types/music';
import {
  cleanTrackTitle,
  isPlausibleLyricMatch,
  parseLrc,
  upgradeCoverArtUrl,
} from '../utils/spotuiEngine';

/**
 * Client-side music system for the Apple Music-style app.
 *
 * Earlier this logic lived only in the Express server (server/spotuiMedia.ts),
 * which meant the Android APK could not play real music, show real cover art,
 * or fetch lyrics — the server does not run inside the APK.
 *
 * This module ports that server logic to run directly in the browser/WebView:
 * - Search + real cover art + playable previews: iTunes Search API
 *   (https://itunes.apple.com/search, public, no key, CORS-enabled)
 * - Synced/plain lyrics: LRCLIB API (https://lrclib.net/api, public)
 *
 * Results are cached in-memory, mirroring the server TTL behaviour.
 */

const LRCLIB_BASE = 'https://lrclib.net/api';
const ITUNES_SEARCH_BASE = 'https://itunes.apple.com/search';
const SPOTUI_UA = 'SpotuiAppleMusicWeb/1.0 (https://spotui.org)';

const MAX_CACHE_ENTRIES = 250;
const LYRICS_HIT_TTL_MS = 6 * 60 * 60 * 1000;
const LYRICS_MISS_TTL_MS = 2 * 60 * 1000;
const RESOLVE_TTL_MS = 30 * 60 * 1000;

export interface LyricsResult {
  synced: boolean;
  lines: LyricLine[];
  source: 'lrclib';
  trackName?: string;
  artistName?: string;
}

export interface ResolvedPreviewTrack {
  id: string;
  title: string;
  artist: string;
  albumTitle: string;
  duration: number;
  year: number;
  genre: string;
  artworkUrl?: string;
  previewUrl?: string;
  sourceLabel: string;
  qualityLabel: string;
}

interface CacheEntry<T> {
  value: T;
  expiresAt: number;
}

const lyricsCache = new Map<string, CacheEntry<LyricsResult | null>>();
const previewCache = new Map<string, CacheEntry<ResolvedPreviewTrack[]>>();

function cacheSet<T>(map: Map<string, CacheEntry<T>>, key: string, value: T, ttlMs: number) {
  if (map.size >= MAX_CACHE_ENTRIES) {
    const oldest = map.keys().next().value;
    if (oldest !== undefined) map.delete(oldest);
  }
  map.set(key, { value, expiresAt: Date.now() + ttlMs });
}

function cacheGet<T>(map: Map<string, CacheEntry<T>>, key: string): { hit: true; value: T } | { hit: false } {
  const entry = map.get(key);
  if (!entry) return { hit: false };
  if (Date.now() > entry.expiresAt) {
    map.delete(key);
    return { hit: false };
  }
  return { hit: true, value: entry.value };
}

function isSafeHttpUrl(value: unknown): value is string {
  return (
    typeof value === 'string' &&
    (value.startsWith('https://') || value.startsWith('http://'))
  );
}

interface RawLrcLibItem {
  trackName?: string;
  artistName?: string;
  duration?: number;
  syncedLyrics?: string | null;
  plainLyrics?: string | null;
}

function parseLrcLibItem(item: RawLrcLibItem | null | undefined): LyricsResult | null {
  if (!item) return null;
  if (typeof item.syncedLyrics === 'string' && item.syncedLyrics.trim().length > 0) {
    const lines = parseLrc(item.syncedLyrics);
    if (lines.length > 0) {
      return {
        synced: true,
        lines,
        source: 'lrclib',
        trackName: item.trackName,
        artistName: item.artistName,
      };
    }
  }
  if (typeof item.plainLyrics === 'string' && item.plainLyrics.trim().length > 0) {
    const lines = item.plainLyrics
      .split('\n')
      .map((line) => line.trim())
      .filter(Boolean)
      .map((text) => ({ time: 0, text }));
    if (lines.length > 0) {
      return {
        synced: false,
        lines,
        source: 'lrclib',
        trackName: item.trackName,
        artistName: item.artistName,
      };
    }
  }
  return null;
}

async function fetchJsonWithTimeout<T>(url: string, headers?: Record<string, string>): Promise<T | null> {
  try {
    const resp = await fetch(url, {
      headers: { Accept: 'application/json', ...headers },
      signal: AbortSignal.timeout(8000),
    });
    if (!resp.ok) return null;
    return (await resp.json()) as T;
  } catch {
    return null;
  }
}

async function searchLrcLib(
  url: string,
  title: string,
  artist: string,
  durationSec: number
): Promise<LyricsResult | null> {
  const arr = await fetchJsonWithTimeout<RawLrcLibItem[]>(url, { 'User-Agent': SPOTUI_UA });
  if (!Array.isArray(arr)) return null;

  let best: RawLrcLibItem | null = null;
  let bestScore = Number.POSITIVE_INFINITY;

  for (const cand of arr) {
    const candDur = typeof cand.duration === 'number' ? Math.round(cand.duration) : 0;
    if (
      !isPlausibleLyricMatch(
        cand.trackName || '',
        cand.artistName || '',
        candDur,
        title,
        artist,
        durationSec
      )
    ) {
      continue;
    }
    const hasSynced = typeof cand.syncedLyrics === 'string' && cand.syncedLyrics.trim().length > 0;
    const diff = durationSec > 0 && candDur > 0 ? Math.abs(candDur - durationSec) : 0;
    const score = diff + (hasSynced ? 0 : 100_000);
    if (score < bestScore) {
      bestScore = score;
      best = cand;
    }
  }

  return parseLrcLibItem(best);
}

/**
 * Fetches synced or plain lyrics using the LRCLIB fallback strategy:
 * concurrent exact `/get` + fuzzy `/search`, then title-only fallback.
 * (Ported from server/spotuiMedia.ts `fetchLyricsFromLrcLib`.)
 */
export async function fetchLyrics(
  rawTitle: string,
  rawArtist: string,
  rawAlbum: string,
  durationSec: number
): Promise<LyricsResult | null> {
  const title = rawTitle.trim().slice(0, 160);
  const primaryArtist = rawArtist.split(',')[0].trim().slice(0, 160);
  const album = rawAlbum.trim().slice(0, 160);
  const clampedDuration = Number.isFinite(durationSec)
    ? Math.max(0, Math.min(3600, Math.round(durationSec)))
    : 0;
  // Preview clips are 30s long; ignoring exact 30s lets LRCLIB match the full studio track
  const safeDuration = clampedDuration === 30 ? 0 : clampedDuration;

  if (!title) return null;

  const cleaned = cleanTrackTitle(title) || title;
  const key = `${cleaned.toLowerCase()}|${primaryArtist.toLowerCase()}|${safeDuration}`;
  const cached = cacheGet(lyricsCache, key);
  if (cached.hit) return cached.value;

  const exactParams = new URLSearchParams({
    track_name: cleaned,
    ...(primaryArtist ? { artist_name: primaryArtist } : {}),
    ...(album ? { album_name: album } : {}),
    ...(safeDuration > 0 ? { duration: String(safeDuration) } : {}),
  });

  const fuzzyParams = new URLSearchParams({
    track_name: cleaned,
    ...(primaryArtist ? { artist_name: primaryArtist } : {}),
  });

  const [exactRaw, fuzzy] = await Promise.all([
    fetchJsonWithTimeout<RawLrcLibItem>(`${LRCLIB_BASE}/get?${exactParams.toString()}`, {
      'User-Agent': SPOTUI_UA,
    }),
    searchLrcLib(`${LRCLIB_BASE}/search?${fuzzyParams.toString()}`, cleaned, primaryArtist, safeDuration),
  ]);

  let result = parseLrcLibItem(exactRaw) || fuzzy;

  if (!result && primaryArtist) {
    const titleParams = new URLSearchParams({ track_name: cleaned });
    result = await searchLrcLib(
      `${LRCLIB_BASE}/search?${titleParams.toString()}`,
      cleaned,
      primaryArtist,
      safeDuration
    );
  }

  cacheSet(lyricsCache, key, result, result ? LYRICS_HIT_TTL_MS : LYRICS_MISS_TTL_MS);
  return result;
}

interface RawItunesItem {
  trackId?: number;
  trackName?: string;
  artistName?: string;
  collectionName?: string;
  trackTimeMillis?: number;
  releaseDate?: string;
  primaryGenreName?: string;
  artworkUrl100?: string;
  artworkUrl60?: string;
  previewUrl?: string;
}

function formatItunesTrack(item: RawItunesItem): ResolvedPreviewTrack | null {
  if (!item.trackId || !item.trackName) return null;
  const rawArt = item.artworkUrl100 || item.artworkUrl60;
  const hiResArt = upgradeCoverArtUrl(rawArt, 600);
  const previewUrl = isSafeHttpUrl(item.previewUrl) ? item.previewUrl : undefined;
  const yearMatch = (item.releaseDate || '').slice(0, 4);
  const year = /^\d{4}$/.test(yearMatch) ? Number(yearMatch) : new Date().getFullYear();

  return {
    id: `itunes-${item.trackId}`,
    title: item.trackName,
    artist: item.artistName || 'Unknown Artist',
    albumTitle: item.collectionName || 'Single',
    duration: Math.max(1, Math.round((item.trackTimeMillis ?? 30000) / 1000)),
    year,
    genre: item.primaryGenreName || 'Music',
    artworkUrl: isSafeHttpUrl(hiResArt) ? hiResArt : undefined,
    previewUrl,
    sourceLabel: 'iTunes Catalog',
    qualityLabel: previewUrl ? 'AAC 256 kbps Preview' : 'Metadata Only',
  };
}

/**
 * Live catalog search via the official iTunes Search API.
 * Returns real songs with 600x600 cover art and playable AAC previews.
 * (Ported from server/spotuiMedia.ts `searchItunesTracks`.)
 */
export async function searchItunesTracks(
  rawQuery: string,
  limit = 16
): Promise<ResolvedPreviewTrack[]> {
  const query = rawQuery.trim().slice(0, 140);
  if (query.length < 2) return [];
  const safeLimit = Math.max(1, Math.min(25, Math.round(limit)));
  const key = `q:${query.toLowerCase()}|${safeLimit}`;

  const cached = cacheGet(previewCache, key);
  if (cached.hit) return cached.value;

  const params = new URLSearchParams({
    term: query,
    entity: 'song',
    media: 'music',
    limit: String(safeLimit),
  });

  const data = await fetchJsonWithTimeout<{ results?: RawItunesItem[] }>(
    `${ITUNES_SEARCH_BASE}?${params.toString()}`
  );

  const items = (data?.results ?? [])
    .map(formatItunesTrack)
    .filter((t): t is ResolvedPreviewTrack => Boolean(t));

  cacheSet(previewCache, key, items, RESOLVE_TTL_MS);
  return items;
}

/**
 * Resolves a high-res cover + playable preview for any title/artist.
 * (Ported from server/spotuiMedia.ts `resolveTrackPreviewAndCover`.)
 */
export async function resolveTrackPreview(
  rawTitle: string,
  rawArtist: string
): Promise<ResolvedPreviewTrack | null> {
  const cleaned = cleanTrackTitle(rawTitle.trim()).slice(0, 120);
  const artist = rawArtist.split(',')[0].trim().slice(0, 100);
  if (!cleaned) return null;

  const results = await searchItunesTracks([cleaned, artist].filter(Boolean).join(' '), 8);
  if (results.length === 0) return null;

  const withPreview = results.find((r) => {
    const titleOk = r.title.toLowerCase().includes(cleaned.toLowerCase()) || cleaned.toLowerCase().includes(r.title.toLowerCase());
    const artistOk = !artist || r.artist.toLowerCase().includes(artist.toLowerCase()) || artist.toLowerCase().includes(r.artist.toLowerCase());
    return Boolean(r.previewUrl) && titleOk && artistOk;
  });

  return withPreview || results.find((r) => Boolean(r.previewUrl)) || results[0];
}
