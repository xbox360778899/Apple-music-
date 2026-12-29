import { useCallback, useEffect, useRef, useState } from 'react';
import { isTrustedOAuthOrigin } from '../lib/oauthOrigin';

export interface SpotifyAccountProfile {
  id: string;
  displayName: string;
  email?: string;
  imageUrl?: string;
  product?: string;
  followers?: number;
}

export interface SpotifyTrackItem {
  id: string;
  title: string;
  artist: string;
  albumId: string;
  albumTitle: string;
  duration: number;
  year: number;
  artworkUrl?: string;
  previewUrl?: string;
  spotifyUrl?: string;
}

export interface SpotifyPlaylistItem {
  id: string;
  title: string;
  curator: string;
  description: string;
  artworkUrl?: string;
  trackCount: number;
  spotifyUrl?: string;
}

export interface SpotifyAlbumItem {
  id: string;
  title: string;
  artist: string;
  year: number;
  trackCount: number;
  artworkUrl?: string;
}

export interface SpotifyArtistItem {
  id: string;
  name: string;
  genre: string;
  followers: number;
  artworkUrl?: string;
}

export interface SpotifyLibraryData {
  profile: SpotifyAccountProfile | null;
  syncedAt: number;
  tracks: SpotifyTrackItem[];
  playlists: SpotifyPlaylistItem[];
  albums: SpotifyAlbumItem[];
  artists: SpotifyArtistItem[];
  recentlyPlayed: SpotifyTrackItem[];
}

export function useSpotifyAccount() {
  const [connected, setConnected] = useState(false);
  const [configured, setConfigured] = useState(true);
  const [checking, setChecking] = useState(true);
  const [connecting, setConnecting] = useState(false);
  const [syncing, setSyncing] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [callbackUrl, setCallbackUrl] = useState<string>(() =>
    typeof window !== 'undefined' ? `${window.location.origin}/auth/callback` : ''
  );
  const [profile, setProfile] = useState<SpotifyAccountProfile | null>(null);
  const [spotifyLibrary, setSpotifyLibrary] = useState<SpotifyLibraryData | null>(null);

  const popupRef = useRef<Window | null>(null);
  const pollTimerRef = useRef<number | null>(null);

  const stopPolling = useCallback(() => {
    if (pollTimerRef.current !== null) {
      window.clearInterval(pollTimerRef.current);
      pollTimerRef.current = null;
    }
  }, []);

  const syncLibrary = useCallback(async (): Promise<boolean> => {
    setSyncing(true);
    setError(null);
    try {
      const resp = await fetch('/api/spotify/library', { credentials: 'include' });
      if (resp.status === 401) {
        setConnected(false);
        setProfile(null);
        setSpotifyLibrary(null);
        setError('Your Spotify session expired. Please sign in again.');
        return false;
      }
      if (!resp.ok) {
        throw new Error('Could not sync your Spotify library right now.');
      }
      const data = (await resp.json()) as SpotifyLibraryData;
      setSpotifyLibrary(data);
      if (data.profile) setProfile(data.profile);
      setConnected(true);
      return true;
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to sync Spotify library.');
      return false;
    } finally {
      setSyncing(false);
    }
  }, []);

  const refreshStatus = useCallback(async () => {
    setChecking(true);
    try {
      const resp = await fetch('/api/auth/status', { credentials: 'include' });
      if (!resp.ok) return;
      const data = (await resp.json()) as {
        connected: boolean;
        configured: boolean;
        callbackUrl?: string;
        profile?: SpotifyAccountProfile | null;
      };
      setConfigured(Boolean(data.configured));
      if (data.callbackUrl) setCallbackUrl(data.callbackUrl);
      setConnected(Boolean(data.connected));
      setProfile(data.profile ?? null);
      if (data.connected) {
        await syncLibrary();
      } else {
        setSpotifyLibrary(null);
      }
    } catch {
      // Leave defaults if server is restarting
    } finally {
      setChecking(false);
    }
  }, [syncLibrary]);

  useEffect(() => {
    refreshStatus();
  }, [refreshStatus]);

  useEffect(() => {
    const handleMessage = (event: MessageEvent) => {
      if (!isTrustedOAuthOrigin(event.origin)) return;
      if (!popupRef.current || event.source !== popupRef.current) return;

      if (event.data?.type === 'OAUTH_AUTH_SUCCESS') {
        stopPolling();
        popupRef.current = null;
        setConnecting(false);
        setError(null);
        setConnected(true);
        syncLibrary();
      } else if (event.data?.type === 'OAUTH_AUTH_ERROR') {
        stopPolling();
        popupRef.current = null;
        setConnecting(false);
        setError(
          typeof event.data?.error === 'string'
            ? event.data.error
            : 'Spotify sign-in failed. Please try again.'
        );
      }
    };

    window.addEventListener('message', handleMessage);
    return () => {
      window.removeEventListener('message', handleMessage);
      stopPolling();
    };
  }, [stopPolling, syncLibrary]);

  const connect = useCallback(async () => {
    setError(null);
    setConnecting(true);
    try {
      const resp = await fetch('/api/auth/url', { credentials: 'include' });
      const body = (await resp.json()) as { url?: string; error?: string; configured?: boolean };
      if (!resp.ok || !body.url) {
        if (body.configured === false) setConfigured(false);
        setConnecting(false);
        setError(body.error || 'Could not start Spotify sign-in.');
        return;
      }

      const popup = window.open(body.url, 'spotui_spotify_oauth', 'width=560,height=720');
      if (!popup) {
        setConnecting(false);
        setError('Popups were blocked. Please allow popups for this site and try again.');
        return;
      }

      popupRef.current = popup;
      stopPolling();
      pollTimerRef.current = window.setInterval(async () => {
        if (!popup.closed) return;
        stopPolling();
        popupRef.current = null;
        setConnecting(false);
        try {
          const statusRes = await fetch('/api/auth/status', { credentials: 'include' });
          if (statusRes.ok) {
            const data = (await statusRes.json()) as { connected: boolean };
            if (data.connected) {
              setConnected(true);
              await syncLibrary();
            }
          }
        } catch {
          // Ignore transient close check error
        }
      }, 500);
    } catch (err) {
      setConnecting(false);
      setError(err instanceof Error ? err.message : 'Unable to open Spotify login.');
    }
  }, [stopPolling, syncLibrary]);

  const logout = useCallback(async () => {
    setError(null);
    try {
      await fetch('/api/auth/logout', {
        method: 'POST',
        credentials: 'include',
      });
    } catch {
      // Clear local session view regardless
    }
    setConnected(false);
    setProfile(null);
    setSpotifyLibrary(null);
  }, []);

  const fetchPlaylistTracks = useCallback(
    async (playlistId: string): Promise<SpotifyTrackItem[]> => {
      try {
        const resp = await fetch(
          `/api/spotify/playlists/${encodeURIComponent(playlistId)}/tracks`,
          { credentials: 'include' }
        );
        if (!resp.ok) return [];
        const data = (await resp.json()) as { tracks?: SpotifyTrackItem[] };
        return data.tracks ?? [];
      } catch {
        return [];
      }
    },
    []
  );

  const syncTrackSaved = useCallback(
    async (trackId: string, saved: boolean): Promise<boolean> => {
      if (!connected) return false;
      try {
        const resp = await fetch(
          `/api/spotify/library/tracks/${encodeURIComponent(trackId)}`,
          {
            method: saved ? 'PUT' : 'DELETE',
            credentials: 'include',
          }
        );
        return resp.ok;
      } catch {
        return false;
      }
    },
    [connected]
  );

  return {
    connected,
    configured,
    checking,
    connecting,
    syncing,
    error,
    callbackUrl,
    profile,
    spotifyLibrary,
    connect,
    logout,
    syncLibrary,
    refreshStatus,
    fetchPlaylistTracks,
    syncTrackSaved,
  };
}
