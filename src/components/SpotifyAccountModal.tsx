import { useEffect, useState } from 'react';
import {
  Check,
  Copy,
  Disc3,
  LogOut,
  RefreshCw,
  User,
  X,
} from 'lucide-react';
import type {
  SpotifyAccountProfile,
  SpotifyLibraryData,
} from '../hooks/useSpotifyAccount';

interface SpotifyAccountModalProps {
  open: boolean;
  connected: boolean;
  configured: boolean;
  connecting: boolean;
  syncing: boolean;
  error: string | null;
  callbackUrl: string;
  profile: SpotifyAccountProfile | null;
  spotifyLibrary: SpotifyLibraryData | null;
  onClose: () => void;
  onConnect: () => void;
  onLogout: () => void;
  onSync: () => void;
  onOpenSpotifyLibrary: () => void;
}

export function SpotifyAccountModal({
  open,
  connected,
  configured,
  connecting,
  syncing,
  error,
  callbackUrl,
  profile,
  spotifyLibrary,
  onClose,
  onConnect,
  onLogout,
  onSync,
  onOpenSpotifyLibrary,
}: SpotifyAccountModalProps) {
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open, onClose]);

  if (!open) return null;

  const displayCallback =
    callbackUrl ||
    (typeof window !== 'undefined'
      ? `${window.location.origin}/auth/callback`
      : '');

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(displayCallback);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      setCopied(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-[65] flex items-end justify-center bg-black/72 p-4 backdrop-blur-sm sm:items-center"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Account & Spotify Sync"
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-[440px] rounded-[22px] border border-white/12 bg-[#1c1c1e] p-5 shadow-2xl"
      >
        <div className="mb-5 flex items-center justify-between">
          <h2 className="text-[20px] font-bold tracking-tight text-white">Account</h2>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close account sheet"
            className="flex h-9 w-9 items-center justify-center rounded-full bg-white/10 text-white/80 hover:bg-white/20 hover:text-white"
          >
            <X className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>

        {/* Profile Card (Apple Music Account Header style) */}
        <div className="mb-5 flex items-center gap-3.5 rounded-[16px] bg-black/40 p-4">
          {connected && profile?.imageUrl ? (
            <img
              src={profile.imageUrl}
              alt={profile.displayName}
              referrerPolicy="no-referrer"
              className="h-14 w-14 shrink-0 rounded-full object-cover"
            />
          ) : (
            <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-[#FA2D48] to-[#8C1335] text-white">
              {connected ? (
                <Disc3 className="h-7 w-7" aria-hidden="true" />
              ) : (
                <User className="h-7 w-7" aria-hidden="true" />
              )}
            </div>
          )}

          <div className="min-w-0 flex-1">
            <p className="truncate text-[17px] font-bold text-white">
              {connected ? profile?.displayName || 'Spotify User' : 'Sign in with Spotify'}
            </p>
            <p
              className={
                connected
                  ? 'truncate text-[13px] text-white/60'
                  : 'mt-0.5 text-[13px] leading-snug text-white/60'
              }
            >
              {connected
                ? [profile?.email, profile?.product === 'premium' ? 'Premium' : profile?.product]
                    .filter(Boolean)
                    .join(' · ') || 'Connected to Spotify'
                : 'Sync your liked songs, playlists, albums, and artists into your library.'}
            </p>
          </div>
        </div>

        {error && (
          <p
            role="alert"
            className="mb-4 rounded-[12px] bg-[#FA2D48]/14 px-3.5 py-2.5 text-[13px] font-medium text-[#FF8AA0]"
          >
            {error}
          </p>
        )}

        {/* Connected View */}
        {connected ? (
          <div className="space-y-3">
            {spotifyLibrary && (
              <div className="grid grid-cols-3 gap-2 rounded-[14px] bg-white/5 p-3 text-center">
                <div>
                  <p className="text-[18px] font-bold text-white tabular-nums">
                    {spotifyLibrary.tracks.length}
                  </p>
                  <p className="text-[11px] text-white/55">Songs</p>
                </div>
                <div>
                  <p className="text-[18px] font-bold text-white tabular-nums">
                    {spotifyLibrary.playlists.length}
                  </p>
                  <p className="text-[11px] text-white/55">Playlists</p>
                </div>
                <div>
                  <p className="text-[18px] font-bold text-white tabular-nums">
                    {spotifyLibrary.albums.length}
                  </p>
                  <p className="text-[11px] text-white/55">Albums</p>
                </div>
              </div>
            )}

            <button
              type="button"
              onClick={() => {
                onOpenSpotifyLibrary();
                onClose();
              }}
              className="flex min-h-[46px] w-full items-center justify-center rounded-[12px] bg-[#FA2D48] text-[15px] font-semibold text-white transition-colors hover:bg-[#ff3b5c]"
            >
              View Spotify Library
            </button>

            <div className="flex gap-2.5">
              <button
                type="button"
                onClick={onSync}
                disabled={syncing}
                className="flex min-h-[44px] flex-1 items-center justify-center gap-2 rounded-[12px] bg-white/10 text-[14px] font-medium text-white transition-colors hover:bg-white/16 disabled:opacity-50"
              >
                <RefreshCw
                  className={`h-4 w-4 ${syncing ? 'animate-spin' : ''}`}
                  aria-hidden="true"
                />
                <span>{syncing ? 'Syncing…' : 'Sync Library'}</span>
              </button>
              <button
                type="button"
                onClick={onLogout}
                className="flex min-h-[44px] items-center justify-center gap-2 rounded-[12px] bg-white/10 px-4 text-[14px] font-medium text-[#FF6B85] transition-colors hover:bg-white/16"
              >
                <LogOut className="h-4 w-4" aria-hidden="true" />
                <span>Sign Out</span>
              </button>
            </div>
          </div>
        ) : (
          <div className="space-y-4">
            <button
              type="button"
              onClick={onConnect}
              disabled={connecting}
              className="flex min-h-[48px] w-full items-center justify-center gap-2 rounded-[12px] bg-[#FA2D48] text-[15px] font-semibold text-white transition-colors hover:bg-[#ff3b5c] active:scale-[0.99] disabled:opacity-60"
            >
              {connecting ? 'Connecting to Spotify…' : 'Connect Spotify Account'}
            </button>

            {!configured && (
              <div className="rounded-[14px] bg-white/6 p-3.5 text-[12px] leading-relaxed text-white/70">
                <p className="font-semibold text-white">One-time Spotify setup</p>
                <p className="mt-1">
                  Add <span className="font-mono text-white/90">SPOTIFY_CLIENT_ID</span> and{' '}
                  <span className="font-mono text-white/90">SPOTIFY_CLIENT_SECRET</span> in{' '}
                  Settings → Secrets, and register this Redirect URI in your Spotify Developer Dashboard:
                </p>
                <div className="mt-2 flex items-center gap-2 rounded-[10px] bg-black/50 px-2.5 py-2">
                  <code className="min-w-0 flex-1 truncate font-mono text-[11px] text-white/85">
                    {displayCallback}
                  </code>
                  <button
                    type="button"
                    onClick={handleCopy}
                    aria-label="Copy Spotify Redirect URI"
                    className="flex h-7 w-7 shrink-0 items-center justify-center rounded-[6px] bg-white/10 text-white hover:bg-white/20"
                  >
                    {copied ? (
                      <Check className="h-3.5 w-3.5 text-[#FA2D48]" aria-hidden="true" />
                    ) : (
                      <Copy className="h-3.5 w-3.5" aria-hidden="true" />
                    )}
                  </button>
                </div>
              </div>
            )}

            <p className="text-center text-[12px] text-white/45">
              Sign in happens directly with Spotify in a popup window. Your tokens stay securely on the server.
            </p>
          </div>
        )}
      </div>
    </div>
  );
}
