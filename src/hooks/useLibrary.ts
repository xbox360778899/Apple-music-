import { useCallback, useEffect, useState } from 'react';
import type { LibraryState } from '../types/music';
import {
  addSongToLibrary,
  addSongToPlaylist,
  createPlaylist,
  deletePlaylist,
  recordRecentlyPlayed,
  removeSongFromLibrary,
  removeSongFromPlaylist,
} from '../utils/musicLogic';

const LIBRARY_STORAGE_KEY = 'spotui_library_v1';

const DEFAULT_LIBRARY: LibraryState = {
  likedTrackIds: ['tr-after-rain', 'tr-dusk-lines', 'tr-sunday-groove'],
  customPlaylists: [
    {
      id: 'pl-custom-favorites',
      title: 'Late Night Drives',
      curator: 'Your Library',
      description: 'Saved tracks for quiet midnight sessions.',
      artwork: {
        alt: 'Late Night Drives playlist cover',
        gradient: 'linear-gradient(135deg, #FA2D48 0%, #4A1942 100%)',
        monogram: 'LN',
        accentLabel: 'Playlist',
      },
      trackIds: ['tr-after-rain', 'tr-neon-harbor', 'tr-stage-haze'],
      accentColor: '#FA2D48',
      isCustom: true,
      createdAt: 1730000000000,
    },
  ],
  recentlyPlayedIds: [
    'tr-after-rain',
    'tr-sunday-groove',
    'tr-dusk-lines',
    'tr-stage-haze',
    'tr-blue-hour',
  ],
};

function loadLibrary(): LibraryState {
  try {
    const raw = localStorage.getItem(LIBRARY_STORAGE_KEY);
    if (!raw) return DEFAULT_LIBRARY;
    const parsed = JSON.parse(raw) as Partial<LibraryState>;
    return {
      likedTrackIds: Array.isArray(parsed.likedTrackIds)
        ? parsed.likedTrackIds
        : DEFAULT_LIBRARY.likedTrackIds,
      customPlaylists: Array.isArray(parsed.customPlaylists)
        ? parsed.customPlaylists
        : DEFAULT_LIBRARY.customPlaylists,
      recentlyPlayedIds: Array.isArray(parsed.recentlyPlayedIds)
        ? parsed.recentlyPlayedIds
        : DEFAULT_LIBRARY.recentlyPlayedIds,
    };
  } catch {
    return DEFAULT_LIBRARY;
  }
}

export function useLibrary() {
  const [library, setLibrary] = useState<LibraryState>(loadLibrary);

  useEffect(() => {
    try {
      localStorage.setItem(LIBRARY_STORAGE_KEY, JSON.stringify(library));
    } catch {
      // Ignore quota issues
    }
  }, [library]);

  const toggleLiked = useCallback((trackId: string) => {
    setLibrary((prev) =>
      prev.likedTrackIds.includes(trackId)
        ? removeSongFromLibrary(prev, trackId)
        : addSongToLibrary(prev, trackId)
    );
  }, []);

  const addLiked = useCallback((trackId: string) => {
    setLibrary((prev) => addSongToLibrary(prev, trackId));
  }, []);

  const markRecentlyPlayed = useCallback((trackId: string) => {
    setLibrary((prev) => recordRecentlyPlayed(prev, trackId));
  }, []);

  const addNewPlaylist = useCallback(
    (name: string, description = '', initialTrackIds: string[] = []) => {
      const res = createPlaylist(library, name, description, initialTrackIds);
      if (res.error) {
        return { error: res.error };
      }
      setLibrary(res.state);
      return { id: res.playlist?.id };
    },
    [library]
  );

  const removePlaylist = useCallback((playlistId: string) => {
    setLibrary((prev) => deletePlaylist(prev, playlistId));
  }, []);

  const addTrackToPlaylist = useCallback((playlistId: string, trackId: string) => {
    setLibrary((prev) => addSongToPlaylist(prev, playlistId, trackId));
  }, []);

  const removeTrackFromPlaylist = useCallback((playlistId: string, trackId: string) => {
    setLibrary((prev) => removeSongFromPlaylist(prev, playlistId, trackId));
  }, []);

  return {
    library,
    toggleLiked,
    addLiked,
    markRecentlyPlayed,
    addNewPlaylist,
    removePlaylist,
    addTrackToPlaylist,
    removeTrackFromPlaylist,
  };
}
