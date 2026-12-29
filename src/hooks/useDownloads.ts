import { useCallback, useEffect, useRef, useState } from 'react';
import type { Track } from '../types/music';
import { getTrackAudioUrl } from '../utils/audioSynth';
import {
  deleteOfflineTrack,
  loadAllOfflineTracks,
  offlineRecordToTrack,
  saveOfflineTrack,
  type OfflineTrackMeta,
} from '../utils/offlineStore';

const DOWNLOAD_PROXY_HOSTS = new Set([
  'audio-ssl.itunes.apple.com',
  'p.scdn.co',
]);

function getFetchUrlForDownload(rawUrl: string): string {
  if (rawUrl.startsWith('blob:') || rawUrl.startsWith('/')) return rawUrl;
  try {
    const parsed = new URL(rawUrl);
    if (
      parsed.protocol === 'https:' &&
      DOWNLOAD_PROXY_HOSTS.has(parsed.hostname.toLowerCase())
    ) {
      return `/api/music/download?url=${encodeURIComponent(parsed.toString())}`;
    }
  } catch {
    // Fall through
  }
  return rawUrl;
}

function guessFormatLabel(track: Track, mimeType: string): string {
  if (track.qualityLabel && /flac|wav|alac/i.test(track.qualityLabel)) {
    return track.qualityLabel;
  }
  if (track.synth) return 'WAV Lossless';
  if (mimeType.includes('flac')) return 'FLAC Lossless';
  if (mimeType.includes('wav')) return 'WAV Lossless';
  if (mimeType.includes('mp4') || mimeType.includes('m4a') || mimeType.includes('aac')) {
    return 'AAC Offline';
  }
  return 'MP3 Offline';
}

export function useDownloads(onTracksLoaded?: (tracks: Track[]) => void) {
  const [items, setItems] = useState<OfflineTrackMeta[]>([]);
  const [progressById, setProgressById] = useState<Record<string, number>>({});
  const [downloadError, setDownloadError] = useState<string | null>(null);
  const objectUrlsRef = useRef<Map<string, string>>(new Map());
  const onTracksLoadedRef = useRef(onTracksLoaded);
  onTracksLoadedRef.current = onTracksLoaded;

  // Hydrate persisted offline downloads from IndexedDB on app start
  useEffect(() => {
    let active = true;
    loadAllOfflineTracks()
      .then((records) => {
        if (!active) return;
        const hydrated: OfflineTrackMeta[] = records.map(({ blob, ...meta }) => {
          const url = URL.createObjectURL(blob);
          objectUrlsRef.current.set(meta.id, url);
          return { ...meta, objectUrl: url };
        });
        setItems(hydrated);
        if (hydrated.length > 0) {
          onTracksLoadedRef.current?.(hydrated.map(offlineRecordToTrack));
        }
      })
      .catch(() => {
        // IndexedDB blocked in restricted private browsing
      });

    return () => {
      active = false;
      for (const u of objectUrlsRef.current.values()) {
        URL.revokeObjectURL(u);
      }
      objectUrlsRef.current.clear();
    };
  }, []);

  const isDownloaded = useCallback(
    (trackId: string) => items.some((item) => item.id === trackId),
    [items]
  );

  const getDownloadedTrack = useCallback(
    (trackId: string): Track | undefined => {
      const found = items.find((i) => i.id === trackId);
      return found ? offlineRecordToTrack(found) : undefined;
    },
    [items]
  );

  const downloadTrack = useCallback(async (track: Track): Promise<boolean> => {
    setDownloadError(null);
    let sourceUrl = track.externalAudioUrl;
    if (!sourceUrl && track.synth) {
      sourceUrl = getTrackAudioUrl(track.id, track.synth);
    }

    if (!sourceUrl) {
      setDownloadError(
        `No offline stream is available for "${track.title}".`
      );
      return false;
    }

    setProgressById((prev) => ({ ...prev, [track.id]: 1 }));

    try {
      const targetUrl = getFetchUrlForDownload(sourceUrl);
      const resp = await fetch(targetUrl);
      if (!resp.ok) {
        throw new Error('Could not download audio stream.');
      }

      const contentType = resp.headers.get('content-type') || 'audio/wav';
      const total = Number(resp.headers.get('content-length') || 0);
      let blob: Blob;

      if (resp.body) {
        const reader = resp.body.getReader();
        const chunks: BlobPart[] = [];
        let received = 0;

        while (true) {
          const { done, value } = await reader.read();
          if (done) break;
          chunks.push(value);
          received += value.byteLength;
          if (total > 0) {
            const pct = Math.min(99, Math.max(5, Math.round((received / total) * 100)));
            setProgressById((prev) => ({ ...prev, [track.id]: pct }));
          } else {
            setProgressById((prev) => ({
              ...prev,
              [track.id]: Math.min(92, (prev[track.id] ?? 10) + 12),
            }));
          }
        }
        blob = new Blob(chunks, { type: contentType });
      } else {
        blob = await resp.blob();
      }

      const formatLabel = guessFormatLabel(track, blob.type || contentType);
      const record = {
        id: track.id,
        title: track.title,
        artist: track.artist,
        albumId: track.albumId,
        albumTitle: track.albumTitle,
        duration: track.duration,
        genre: track.genre,
        year: track.year,
        artwork: track.artwork,
        accentColor: track.accentColor,
        formatLabel,
        sizeBytes: blob.size,
        downloadedAt: Date.now(),
        mimeType: blob.type || contentType,
        blob,
        lossless: track.lossless || /lossless|flac|wav/i.test(formatLabel),
        spatial: track.spatial,
        spotifyUrl: track.spotifyUrl,
      };

      await saveOfflineTrack(record);

      const oldUrl = objectUrlsRef.current.get(track.id);
      if (oldUrl) URL.revokeObjectURL(oldUrl);
      const nextUrl = URL.createObjectURL(blob);
      objectUrlsRef.current.set(track.id, nextUrl);

      const { blob: _discard, ...meta } = record;
      void _discard;
      const nextMeta: OfflineTrackMeta = { ...meta, objectUrl: nextUrl };

      setItems((prev) => [nextMeta, ...prev.filter((i) => i.id !== track.id)]);
      setProgressById((prev) => ({ ...prev, [track.id]: 100 }));
      window.setTimeout(() => {
        setProgressById((prev) => {
          const copy = { ...prev };
          delete copy[track.id];
          return copy;
        });
      }, 600);
      return true;
    } catch (err) {
      setProgressById((prev) => {
        const copy = { ...prev };
        delete copy[track.id];
        return copy;
      });
      setDownloadError(
        err instanceof Error ? err.message : 'Download failed. Please try again.'
      );
      return false;
    }
  }, []);

  /** Persists an imported local audio File (MP3/M4A/FLAC/WAV) into IndexedDB immediately. */
  const saveImportedLocalFile = useCallback(
    async (track: Track, file: File): Promise<OfflineTrackMeta | null> => {
      try {
        const record = {
          id: track.id,
          title: track.title,
          artist: track.artist,
          albumId: track.albumId,
          albumTitle: track.albumTitle,
          duration: track.duration,
          genre: track.genre,
          year: track.year,
          artwork: track.artwork,
          accentColor: track.accentColor,
          formatLabel: track.qualityLabel || 'Local Audio',
          sizeBytes: file.size,
          downloadedAt: Date.now(),
          mimeType: file.type || 'audio/mpeg',
          blob: file,
          lossless: track.lossless,
          spatial: track.spatial,
        };
        await saveOfflineTrack(record);
        const url = URL.createObjectURL(file);
        objectUrlsRef.current.set(track.id, url);
        const { blob: _discard, ...meta } = record;
        void _discard;
        const nextMeta: OfflineTrackMeta = { ...meta, objectUrl: url };
        setItems((prev) => [nextMeta, ...prev.filter((i) => i.id !== track.id)]);
        return nextMeta;
      } catch {
        return null;
      }
    },
    []
  );

  const removeDownload = useCallback(async (trackId: string) => {
    try {
      await deleteOfflineTrack(trackId);
      const url = objectUrlsRef.current.get(trackId);
      if (url) {
        URL.revokeObjectURL(url);
        objectUrlsRef.current.delete(trackId);
      }
      setItems((prev) => prev.filter((i) => i.id !== trackId));
    } catch {
      setDownloadError('Could not delete downloaded track.');
    }
  }, []);

  const totalBytes = items.reduce((sum, i) => sum + i.sizeBytes, 0);

  return {
    items,
    downloadedTracks: items.map(offlineRecordToTrack),
    progressById,
    totalBytes,
    downloadError,
    isDownloaded,
    getDownloadedTrack,
    downloadTrack,
    saveImportedLocalFile,
    removeDownload,
  };
}
