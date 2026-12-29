import assert from 'node:assert/strict';
import test from 'node:test';
import { formatBytes, offlineRecordToTrack, type OfflineTrackMeta } from './offlineStore.ts';

test('formatBytes formats zero, KB, and MB accurately', () => {
  assert.equal(formatBytes(0), '0 KB');
  assert.equal(formatBytes(-50), '0 KB');
  assert.equal(formatBytes(512), '1 KB');
  assert.equal(formatBytes(2048), '2 KB');
  assert.equal(formatBytes(1024 * 1024 * 2.5), '2.5 MB');
});

test('offlineRecordToTrack converts persisted metadata into an offline playable Track', () => {
  const sample: OfflineTrackMeta = {
    id: 'tr-test-offline',
    title: 'Midnight Echo',
    artist: 'Luna',
    albumId: 'alb-1',
    albumTitle: 'Night Tapes',
    duration: 185,
    genre: 'Electronic',
    year: 2025,
    artwork: {
      alt: 'Midnight Echo cover',
      gradient: 'linear-gradient(145deg, #FA2D48, #000)',
      monogram: 'ME',
    },
    accentColor: '#FA2D48',
    formatLabel: 'FLAC Lossless',
    sizeBytes: 1024 * 1024 * 4.2,
    downloadedAt: 1735450000000,
    mimeType: 'audio/flac',
    lossless: true,
    objectUrl: 'blob:http://localhost:3000/abc-123',
  };

  const track = offlineRecordToTrack(sample);
  assert.equal(track.id, 'tr-test-offline');
  assert.equal(track.sourceLabel, 'Offline');
  assert.equal(track.isLocalFile, true);
  assert.equal(track.externalAudioUrl, 'blob:http://localhost:3000/abc-123');
  assert.equal(track.lossless, true);
  assert.equal(track.qualityLabel, 'FLAC Lossless · 4.2 MB');
});
