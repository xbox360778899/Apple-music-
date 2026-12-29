import type { LyricLine } from '../types/music';

/**
 * Core audio-transition, synced-lyrics, and cover-art palette math ported
 * directly from Spotui (SongPlayer.kt, BiquadFilter.kt, LyricsApi.kt, Palette.kt).
 */

export const CF_LPF_START_HZ = 20000;
export const CF_LPF_END_HZ = 200;
export const CF_HPF_START_HZ = 2000;
export const CF_HPF_END_HZ = 20;
export const CF_SIGMOID_K = 6;
export const BUTTERWORTH_Q = 0.707;

export const CROSSFADE_MIN_MS = 0;
export const CROSSFADE_MAX_MS = 12000;
export const CROSSFADE_DEFAULT_MS = 6000;

export function clampUnit(t: number): number {
  if (!Number.isFinite(t)) return 0;
  return Math.max(0, Math.min(1, t));
}

export function sigmoid(t: number): number {
  const x = clampUnit(t);
  return 1 / (1 + Math.exp(-CF_SIGMOID_K * (x - 0.5)));
}

export function expInterpolate(start: number, end: number, t: number): number {
  if (start <= 0 || end <= 0) return end;
  const x = clampUnit(t);
  return Math.exp(Math.log(start) + (Math.log(end) - Math.log(start)) * x);
}

export function equalPowerGains(progress: number): { outGain: number; inGain: number } {
  const p = clampUnit(progress);
  const angle = (p * Math.PI) / 2;
  return {
    outGain: Math.cos(angle),
    inGain: Math.sin(angle),
  };
}

export function crossfadeFilterCutoffs(progress: number): { lpfHz: number; hpfHz: number } {
  const fp = sigmoid(progress);
  return {
    lpfHz: expInterpolate(CF_LPF_START_HZ, CF_LPF_END_HZ, fp),
    hpfHz: expInterpolate(CF_HPF_START_HZ, CF_HPF_END_HZ, fp),
  };
}

const FEAT_TAG_RE = /\s*[([]\s*(?:feat\.?|ft\.?|featuring)\b[^)\]]*[)\]]/gi;
const BRACKET_TAG_RE = /\s*[([]\s*(?:remaster(?:ed)?|radio edit|acoustic|live|deluxe|version|explicit|clean|bonus track|mono|stereo)[^)\]]*[)\]]/gi;

export function cleanTrackTitle(title: string): string {
  return title
    .split(' - ')[0]
    .replace(FEAT_TAG_RE, '')
    .replace(BRACKET_TAG_RE, '')
    .trim();
}

function matchKey(value: string): string {
  return value.toLowerCase().replace(/[^a-z0-9]/g, '');
}

function overlaps(a: string, b: string): boolean {
  return a.length > 0 && b.length > 0 && (a.includes(b) || b.includes(a));
}

export function isPlausibleLyricMatch(
  candTitle: string,
  candArtist: string,
  candDurationSec: number,
  title: string,
  artist: string,
  durationSec: number
): boolean {
  if (!overlaps(matchKey(candArtist), matchKey(artist))) return false;
  if (!overlaps(matchKey(cleanTrackTitle(candTitle)), matchKey(cleanTrackTitle(title)))) {
    return false;
  }
  if (durationSec > 0 && candDurationSec > 0) {
    return Math.abs(candDurationSec - durationSec) <= 10;
  }
  return true;
}

const LRC_TAG_RE = /\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]/g;

/**
 * Parses standard LRC synced lyrics ("[mm:ss.xx] line") into sorted LyricLine[]
 * with timestamps in seconds for the HTML5 Audio player.
 */
export function parseLrc(lrc: string): LyricLine[] {
  const out: LyricLine[] = [];
  for (const rawLine of lrc.split('\n')) {
    const matches = [...rawLine.matchAll(LRC_TAG_RE)];
    if (matches.length === 0) continue;
    const last = matches[matches.length - 1];
    const text = rawLine.slice((last.index ?? 0) + last[0].length).trim();
    if (!text) continue;
    for (const m of matches) {
      const min = Number(m[1]);
      const sec = Number(m[2]);
      const frac = m[3] || '';
      const ms =
        frac.length === 0
          ? 0
          : frac.length === 1
          ? Number(frac) * 100
          : frac.length === 2
          ? Number(frac) * 10
          : Number(frac.slice(0, 3));
      const timeSec = min * 60 + sec + ms / 1000;
      out.push({ time: Number(timeSec.toFixed(2)), text });
    }
  }
  return out.sort((a, b) => a.time - b.time);
}

function rgbToHsl(r: number, g: number, b: number): [number, number, number] {
  const rn = r / 255;
  const gn = g / 255;
  const bn = b / 255;
  const max = Math.max(rn, gn, bn);
  const min = Math.min(rn, gn, bn);
  const d = max - min;
  const l = (max + min) / 2;
  if (d === 0) return [0, 0, l];
  const s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
  let h = 0;
  if (max === rn) h = ((gn - bn) / d + (gn < bn ? 6 : 0)) / 6;
  else if (max === gn) h = ((bn - rn) / d + 2) / 6;
  else h = ((rn - gn) / d + 4) / 6;
  return [h, s, l];
}

function toHex(r: number, g: number, b: number): string {
  const clamp = (n: number) => Math.max(0, Math.min(255, Math.round(n)));
  return `#${clamp(r).toString(16).padStart(2, '0')}${clamp(g).toString(16).padStart(2, '0')}${clamp(b).toString(16).padStart(2, '0')}`;
}

export interface CoverPalette {
  primaryHex: string;
  secondaryHex: string;
  gradient: string;
}

/**
 * Pure RGBA pixel-buffer palette extractor inspired by Spotui's Palette.kt:
 * selects a rich dark-vibrant primary tone and a muted ambient secondary tone.
 */
export function extractDominantPalette(pixels: Uint8ClampedArray): CoverPalette {
  let vibR = 140;
  let vibG = 28;
  let vibB = 56;
  let vibScore = -1;

  let mutSumR = 0;
  let mutSumG = 0;
  let mutSumB = 0;
  let mutCount = 0;

  let allSumR = 0;
  let allSumG = 0;
  let allSumB = 0;
  let allCount = 0;

  for (let i = 0; i + 3 < pixels.length; i += 4) {
    const a = pixels[i + 3];
    if (a < 180) continue;
    const r = pixels[i];
    const g = pixels[i + 1];
    const b = pixels[i + 2];
    allSumR += r;
    allSumG += g;
    allSumB += b;
    allCount += 1;

    const [, s, l] = rgbToHsl(r, g, b);
    // Prefer saturated, mid-to-dark tones for Spotui's darkVibrant ambient backdrop
    if (l >= 0.14 && l <= 0.62) {
      const score = s * (1 - Math.abs(l - 0.36) * 1.8);
      if (score > vibScore) {
        vibScore = score;
        vibR = r;
        vibG = g;
        vibB = b;
      }
    }
    if (s >= 0.12 && s <= 0.55 && l >= 0.12 && l <= 0.52) {
      mutSumR += r;
      mutSumG += g;
      mutSumB += b;
      mutCount += 1;
    }
  }

  if (vibScore < 0 && allCount > 0) {
    vibR = (allSumR / allCount) * 0.72;
    vibG = (allSumG / allCount) * 0.72;
    vibB = (allSumB / allCount) * 0.72;
  }

  const secR = mutCount > 0 ? mutSumR / mutCount : vibR * 0.42;
  const secG = mutCount > 0 ? mutSumG / mutCount : vibG * 0.42;
  const secB = mutCount > 0 ? mutSumB / mutCount : vibB * 0.42;

  const primaryHex = toHex(vibR * 0.78, vibG * 0.78, vibB * 0.78);
  const secondaryHex = toHex(secR * 0.52, secG * 0.52, secB * 0.52);

  return {
    primaryHex,
    secondaryHex,
    gradient: `linear-gradient(155deg, ${primaryHex} 0%, ${secondaryHex} 58%, #09090b 100%)`,
  };
}

export function upgradeCoverArtUrl(url: string | undefined, size = 600): string | undefined {
  if (!url) return undefined;
  let parsed: URL;
  try {
    parsed = new URL(url);
  } catch {
    return undefined;
  }
  if (parsed.protocol !== 'https:' && parsed.protocol !== 'http:') return undefined;
  const host = parsed.hostname.toLowerCase();
  if (host.endsWith('.mzstatic.com') && /\/\d+x\d+bb\./.test(parsed.pathname)) {
    const safeSize = Math.max(100, Math.min(1200, Math.round(size)));
    parsed.pathname = parsed.pathname.replace(/\/\d+x\d+bb\./, `/${safeSize}x${safeSize}bb.`);
    return parsed.toString();
  }
  return parsed.toString();
}

export function isSamePlayableId(id: string | undefined): boolean {
  return Boolean(id && id.trim().length > 0);
}
