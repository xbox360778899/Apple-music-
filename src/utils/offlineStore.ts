import type { ArtworkSpec, Track } from '../types/music';

const DB_NAME = 'spotui_offline_downloads_v1';
const DB_VERSION = 1;
const STORE_NAME = 'tracks';

export interface OfflineTrackRecord {
  id: string;
  title: string;
  artist: string;
  albumId: string;
  albumTitle: string;
  duration: number;
  genre: string;
  year: number;
  artwork: ArtworkSpec;
  accentColor: string;
  formatLabel: string;
  sizeBytes: number;
  downloadedAt: number;
  mimeType: string;
  blob: Blob;
  lossless?: boolean;
  spatial?: boolean;
  spotifyUrl?: string;
}

export interface OfflineTrackMeta extends Omit<OfflineTrackRecord, 'blob'> {
  objectUrl: string;
}

export function formatBytes(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return '0 KB';
  if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function openDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_NAME)) {
        db.createObjectStore(STORE_NAME, { keyPath: 'id' });
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error ?? new Error('IndexedDB unavailable'));
  });
}

export async function saveOfflineTrack(record: OfflineTrackRecord): Promise<void> {
  const db = await openDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readwrite');
    tx.objectStore(STORE_NAME).put(record);
    tx.oncomplete = () => {
      db.close();
      resolve();
    };
    tx.onerror = () => {
      db.close();
      reject(tx.error ?? new Error('Failed to save offline track'));
    };
  });
}

export async function loadAllOfflineTracks(): Promise<OfflineTrackRecord[]> {
  if (typeof indexedDB === 'undefined') return [];
  const db = await openDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readonly');
    const req = tx.objectStore(STORE_NAME).getAll();
    req.onsuccess = () => {
      db.close();
      const rows = (req.result as OfflineTrackRecord[]) ?? [];
      rows.sort((a, b) => b.downloadedAt - a.downloadedAt);
      resolve(rows);
    };
    req.onerror = () => {
      db.close();
      reject(req.error ?? new Error('Failed to load offline tracks'));
    };
  });
}

export async function deleteOfflineTrack(trackId: string): Promise<void> {
  const db = await openDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readwrite');
    tx.objectStore(STORE_NAME).delete(trackId);
    tx.oncomplete = () => {
      db.close();
      resolve();
    };
    tx.onerror = () => {
      db.close();
      reject(tx.error ?? new Error('Failed to remove offline track'));
    };
  });
}

export function offlineRecordToTrack(item: OfflineTrackMeta): Track {
  return {
    id: item.id,
    title: item.title,
    artist: item.artist,
    albumId: item.albumId,
    albumTitle: item.albumTitle,
    duration: item.duration,
    genre: item.genre,
    year: item.year,
    artwork: item.artwork,
    lyrics: [],
    accentColor: item.accentColor,
    lossless: item.lossless,
    spatial: item.spatial,
    spotifyUrl: item.spotifyUrl,
    externalAudioUrl: item.objectUrl,
    sourceLabel: 'Offline',
    qualityLabel: `${item.formatLabel} · ${formatBytes(item.sizeBytes)}`,
    isLocalFile: true,
  };
}
