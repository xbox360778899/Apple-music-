import type {
  Album,
  Artist,
  EditorialPlaylist,
  LibraryState,
  LyricLine,
  RepeatMode,
  SearchResults,
  Track,
} from '../types/music';

/** Formats seconds as m:ss with safe clamping for NaN or negative values. */
export function formatTime(seconds: number): string {
  if (!Number.isFinite(seconds) || seconds < 0) return '0:00';
  const total = Math.floor(seconds);
  const mins = Math.floor(total / 60);
  const secs = total % 60;
  return `${mins}:${secs.toString().padStart(2, '0')}`;
}

/** Filters songs, albums, artists, and playlists by case-insensitive query. */
export function searchCatalog(
  query: string,
  tracks: Track[],
  albums: Album[],
  artists: Artist[],
  playlists: EditorialPlaylist[]
): SearchResults {
  const q = query.trim().toLowerCase();
  if (!q) {
    return { songs: [], albums: [], artists: [], playlists: [] };
  }

  return {
    songs: tracks.filter(
      (t) =>
        t.title.toLowerCase().includes(q) ||
        t.artist.toLowerCase().includes(q) ||
        t.albumTitle.toLowerCase().includes(q) ||
        t.genre.toLowerCase().includes(q)
    ),
    albums: albums.filter(
      (a) =>
        a.title.toLowerCase().includes(q) ||
        a.artist.toLowerCase().includes(q) ||
        a.genre.toLowerCase().includes(q)
    ),
    artists: artists.filter(
      (ar) => ar.name.toLowerCase().includes(q) || ar.genre.toLowerCase().includes(q)
    ),
    playlists: playlists.filter(
      (p) =>
        p.title.toLowerCase().includes(q) ||
        p.curator.toLowerCase().includes(q) ||
        p.description.toLowerCase().includes(q)
    ),
  };
}

/** Computes the next track index in the queue respecting shuffle and repeat mode. */
export function getNextTrackIndex(
  currentIndex: number,
  queueLength: number,
  repeat: RepeatMode,
  shuffle: boolean,
  autoEnded: boolean,
  randomFn: () => number = Math.random
): number {
  if (queueLength <= 0) return -1;
  if (repeat === 'one' && autoEnded) return currentIndex;
  if (queueLength === 1) {
    return repeat === 'all' || !autoEnded ? 0 : -1;
  }

  if (shuffle) {
    let pick = Math.floor(randomFn() * queueLength);
    if (pick === currentIndex) {
      pick = (pick + 1) % queueLength;
    }
    return pick;
  }

  const next = currentIndex + 1;
  if (next < queueLength) return next;
  return repeat === 'all' || !autoEnded ? 0 : -1;
}

/** Computes the previous track index in the queue. */
export function getPrevTrackIndex(
  currentIndex: number,
  queueLength: number,
  currentTime: number
): number {
  if (queueLength <= 0) return -1;
  if (currentTime > 3) return currentIndex;
  if (currentIndex <= 0) return queueLength - 1;
  return currentIndex - 1;
}

/** Cycles repeat mode: off -> all -> one -> off. */
export function cycleRepeatMode(current: RepeatMode): RepeatMode {
  if (current === 'off') return 'all';
  if (current === 'all') return 'one';
  return 'off';
}

/** Returns index of active lyric line for the current playback time. */
export function getActiveLyricIndex(lyrics: LyricLine[], currentTime: number): number {
  if (lyrics.length === 0) return -1;
  let active = 0;
  for (let i = 0; i < lyrics.length; i++) {
    if (lyrics[i].time <= currentTime + 0.15) {
      active = i;
    } else {
      break;
    }
  }
  return active;
}

export function addSongToLibrary(state: LibraryState, trackId: string): LibraryState {
  if (state.likedTrackIds.includes(trackId)) return state;
  return {
    ...state,
    likedTrackIds: [trackId, ...state.likedTrackIds],
  };
}

export function removeSongFromLibrary(state: LibraryState, trackId: string): LibraryState {
  return {
    ...state,
    likedTrackIds: state.likedTrackIds.filter((id) => id !== trackId),
  };
}

export function recordRecentlyPlayed(
  state: LibraryState,
  trackId: string,
  maxItems = 12
): LibraryState {
  const deduped = [trackId, ...state.recentlyPlayedIds.filter((id) => id !== trackId)];
  return {
    ...state,
    recentlyPlayedIds: deduped.slice(0, maxItems),
  };
}

const CUSTOM_PLAYLIST_GRADIENTS = [
  'linear-gradient(135deg, #1ed760 0%, #7B1FA2 100%)',
  'linear-gradient(135deg, #1F3A5F 0%, #4A1942 100%)',
  'linear-gradient(135deg, #0F2027 0%, #2C5364 100%)',
  'linear-gradient(135deg, #3A1C71 0%, #D76D77 100%)',
  'linear-gradient(135deg, #232526 0%, #8E2DE2 100%)',
];

export function createPlaylist(
  state: LibraryState,
  name: string,
  description = '',
  initialTrackIds: string[] = []
): { state: LibraryState; playlist: EditorialPlaylist | null; error?: string } {
  const trimmed = name.trim();
  if (!trimmed) {
    return { state, playlist: null, error: 'Please enter a playlist name.' };
  }
  if (trimmed.length > 60) {
    return { state, playlist: null, error: 'Playlist name must be 60 characters or fewer.' };
  }

  const uniqueTracks = Array.from(new Set(initialTrackIds));
  const gradient =
    CUSTOM_PLAYLIST_GRADIENTS[state.customPlaylists.length % CUSTOM_PLAYLIST_GRADIENTS.length];
  const playlist: EditorialPlaylist = {
    id: `pl-custom-${Date.now()}-${Math.floor(Math.random() * 1000)}`,
    title: trimmed,
    curator: 'Your Library',
    description: description.trim() || 'Custom playlist created in Spotui.',
    artwork: {
      alt: `${trimmed} playlist cover`,
      gradient,
      monogram: trimmed
        .split(/\s+/)
        .slice(0, 2)
        .map((w) => w[0]?.toUpperCase() ?? '')
        .join(''),
      accentLabel: 'Playlist',
    },
    trackIds: uniqueTracks,
    accentColor: '#1ed760',
    isCustom: true,
    createdAt: Date.now(),
  };

  return {
    state: {
      ...state,
      customPlaylists: [playlist, ...state.customPlaylists],
    },
    playlist,
  };
}

export function deletePlaylist(state: LibraryState, playlistId: string): LibraryState {
  return {
    ...state,
    customPlaylists: state.customPlaylists.filter((p) => p.id !== playlistId),
  };
}

export function addSongToPlaylist(
  state: LibraryState,
  playlistId: string,
  trackId: string
): LibraryState {
  return {
    ...state,
    customPlaylists: state.customPlaylists.map((p) => {
      if (p.id !== playlistId || p.trackIds.includes(trackId)) return p;
      return { ...p, trackIds: [...p.trackIds, trackId] };
    }),
  };
}

export function removeSongFromPlaylist(
  state: LibraryState,
  playlistId: string,
  trackId: string
): LibraryState {
  return {
    ...state,
    customPlaylists: state.customPlaylists.map((p) => {
      if (p.id !== playlistId) return p;
      return { ...p, trackIds: p.trackIds.filter((id) => id !== trackId) };
    }),
  };
}
