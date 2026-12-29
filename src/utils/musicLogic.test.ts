import test from 'node:test';
import assert from 'node:assert/strict';
import {
  addSongToLibrary,
  addSongToPlaylist,
  createPlaylist,
  cycleRepeatMode,
  deletePlaylist,
  formatTime,
  getActiveLyricIndex,
  getNextTrackIndex,
  getPrevTrackIndex,
  recordRecentlyPlayed,
  removeSongFromLibrary,
  removeSongFromPlaylist,
  searchCatalog,
} from './musicLogic';
import type { Album, Artist, EditorialPlaylist, LibraryState, Track } from '../types/music';

const sampleTracks: Track[] = [
  {
    id: 't1',
    title: 'After Rain',
    artist: 'Maren Sol',
    albumId: 'a1',
    albumTitle: 'Midnight Drive',
    duration: 36,
    genre: 'Electronic',
    year: 2025,
    artwork: { alt: 'a', gradient: '#000' },
    lyrics: [
      { time: 0, text: 'Line one' },
      { time: 10, text: 'Line two' },
      { time: 20, text: 'Line three' },
    ],
    synth: {
      bpm: 96,
      keyFreqs: [[220, 261.63, 329.63]],
      waveform: 'warm',
      bassGain: 0.2,
      padGain: 0.15,
      pulse: 'steady',
      durationSec: 36,
    },
    accentColor: '#FA2D48',
  },
  {
    id: 't2',
    title: 'Crimson Glass',
    artist: 'Dario Vance',
    albumId: 'a2',
    albumTitle: 'Velvet Horizon',
    duration: 32,
    genre: 'Indie Soul',
    year: 2026,
    artwork: { alt: 'b', gradient: '#111' },
    lyrics: [],
    synth: {
      bpm: 84,
      keyFreqs: [[261.63, 329.63, 392]],
      waveform: 'sine',
      bassGain: 0.2,
      padGain: 0.15,
      pulse: 'ambient',
      durationSec: 32,
    },
    accentColor: '#FF375F',
  },
];

const sampleAlbums: Album[] = [
  {
    id: 'a1',
    title: 'Midnight Drive',
    artist: 'Maren Sol',
    year: 2025,
    genre: 'Electronic',
    subtitle: 'Late-night synth reflections',
    description: 'Warm analog synth compositions.',
    artwork: { alt: 'a', gradient: '#000' },
    trackIds: ['t1'],
    accentColor: '#FA2D48',
    section: 'top-picks',
  },
];

const sampleArtists: Artist[] = [
  {
    id: 'ar1',
    name: 'Maren Sol',
    genre: 'Electronic',
    monthlyListeners: '4.2M',
    artwork: { alt: 'ar', gradient: '#000' },
    topTrackIds: ['t1'],
  },
];

const samplePlaylists: EditorialPlaylist[] = [
  {
    id: 'p1',
    title: 'Midnight Essential',
    curator: 'Spotui Editorial',
    description: 'Nocturnal grooves and warm synths.',
    artwork: { alt: 'p', gradient: '#000' },
    trackIds: ['t1', 't2'],
    accentColor: '#FA2D48',
  },
];

test('formatTime handles normal, zero, negative, and NaN values', () => {
  assert.equal(formatTime(0), '0:00');
  assert.equal(formatTime(65.9), '1:05');
  assert.equal(formatTime(-10), '0:00');
  assert.equal(formatTime(Number.NaN), '0:00');
});

test('searchCatalog filters across songs, albums, artists, and playlists', () => {
  const empty = searchCatalog('   ', sampleTracks, sampleAlbums, sampleArtists, samplePlaylists);
  assert.equal(empty.songs.length, 0);

  const hit = searchCatalog('midnight', sampleTracks, sampleAlbums, sampleArtists, samplePlaylists);
  assert.equal(hit.songs.length, 1);
  assert.equal(hit.albums.length, 1);
  assert.equal(hit.playlists.length, 1);

  const artistHit = searchCatalog('dario', sampleTracks, sampleAlbums, sampleArtists, samplePlaylists);
  assert.equal(artistHit.songs[0].id, 't2');
});

test('getNextTrackIndex respects repeat mode and shuffle deterministically', () => {
  assert.equal(getNextTrackIndex(0, 3, 'one', false, true), 0);
  assert.equal(getNextTrackIndex(0, 3, 'one', false, false), 1);
  assert.equal(getNextTrackIndex(2, 3, 'off', false, true), -1);
  assert.equal(getNextTrackIndex(2, 3, 'all', false, true), 0);
  assert.equal(getNextTrackIndex(1, 3, 'off', true, false, () => 0.4), 2);
});

test('getPrevTrackIndex restarts track after 3 seconds otherwise wraps back', () => {
  assert.equal(getPrevTrackIndex(1, 3, 5), 1);
  assert.equal(getPrevTrackIndex(1, 3, 1.2), 0);
  assert.equal(getPrevTrackIndex(0, 3, 0.5), 2);
});

test('cycleRepeatMode transitions off -> all -> one -> off', () => {
  assert.equal(cycleRepeatMode('off'), 'all');
  assert.equal(cycleRepeatMode('all'), 'one');
  assert.equal(cycleRepeatMode('one'), 'off');
});

test('getActiveLyricIndex tracks playback timestamp', () => {
  assert.equal(getActiveLyricIndex([], 5), -1);
  assert.equal(getActiveLyricIndex(sampleTracks[0].lyrics, 0), 0);
  assert.equal(getActiveLyricIndex(sampleTracks[0].lyrics, 12), 1);
  assert.equal(getActiveLyricIndex(sampleTracks[0].lyrics, 29), 2);
});

test('library and playlist CRUD state transitions stay pure and validated', () => {
  let state: LibraryState = { likedTrackIds: [], customPlaylists: [], recentlyPlayedIds: [] };
  state = addSongToLibrary(state, 't1');
  state = addSongToLibrary(state, 't1');
  assert.deepEqual(state.likedTrackIds, ['t1']);

  state = recordRecentlyPlayed(state, 't1');
  state = recordRecentlyPlayed(state, 't2');
  state = recordRecentlyPlayed(state, 't1');
  assert.deepEqual(state.recentlyPlayedIds, ['t1', 't2']);

  const invalid = createPlaylist(state, '   ');
  assert.equal(invalid.playlist, null);
  assert.ok(invalid.error);

  const created = createPlaylist(state, 'Late Drive', 'Night cuts', ['t1']);
  assert.ok(created.playlist);
  state = created.state;
  const pid = created.playlist!.id;

  state = addSongToPlaylist(state, pid, 't2');
  state = addSongToPlaylist(state, pid, 't2');
  assert.deepEqual(state.customPlaylists[0].trackIds, ['t1', 't2']);

  state = removeSongFromPlaylist(state, pid, 't1');
  assert.deepEqual(state.customPlaylists[0].trackIds, ['t2']);

  state = removeSongFromLibrary(state, 't1');
  assert.deepEqual(state.likedTrackIds, []);

  state = deletePlaylist(state, pid);
  assert.equal(state.customPlaylists.length, 0);
});
