import { useEffect, useState } from 'react';
import { ChevronLeft, ExternalLink, Play } from 'lucide-react';
import type {
  SpotifyPlaylistItem,
  SpotifyTrackItem,
} from '../hooks/useSpotifyAccount';
import { formatTime } from '../utils/musicLogic';
import { Artwork } from './Artwork';

interface SpotifyPlaylistModalProps {
  playlist: SpotifyPlaylistItem | null;
  fetchTracks: (playlistId: string) => Promise<SpotifyTrackItem[]>;
  onClose: () => void;
  onPlaySpotifyTrack: (track: SpotifyTrackItem) => void;
}

export function SpotifyPlaylistModal({
  playlist,
  fetchTracks,
  onClose,
  onPlaySpotifyTrack,
}: SpotifyPlaylistModalProps) {
  const [tracks, setTracks] = useState<SpotifyTrackItem[]>([]);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!playlist) return;
    let active = true;
    setLoading(true);
    setTracks([]);
    fetchTracks(playlist.id).then((res) => {
      if (!active) return;
      setTracks(res);
      setLoading(false);
    });
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => {
      active = false;
      window.removeEventListener('keydown', onKey);
    };
  }, [playlist, fetchTracks, onClose]);

  if (!playlist) return null;

  return (
    <div
      className="fixed inset-0 z-40 flex flex-col bg-black/95 lg:left-[240px] lg:pb-[80px]"
      role="dialog"
      aria-modal="true"
      aria-label={playlist.title}
    >
      <div className="frosted-bar pt-safe sticky top-0 z-10 flex h-[56px] shrink-0 items-center justify-between border-b border-white/10 px-4">
        <button
          type="button"
          onClick={onClose}
          className="flex min-h-[44px] items-center gap-1 pr-3 text-[16px] font-medium text-[#FA2D48] whitespace-nowrap"
        >
          <ChevronLeft className="h-5 w-5" aria-hidden="true" />
          <span>Back</span>
        </button>

        {playlist.spotifyUrl && (
          <a
            href={playlist.spotifyUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="flex min-h-[44px] items-center gap-1.5 rounded-[10px] px-3 text-[14px] font-medium text-white/75 hover:bg-white/10 hover:text-white"
          >
            <span>Open in Spotify</span>
            <ExternalLink className="h-4 w-4" aria-hidden="true" />
          </a>
        )}
      </div>

      <div className="no-scrollbar flex-1 overflow-y-auto px-5 pt-6 pb-[148px] lg:px-10 lg:pb-12">
        <div className="mx-auto max-w-[960px]">
          <div className="flex flex-col items-center gap-6 text-center md:flex-row md:items-end md:text-left">
            <Artwork
              artwork={{
                src: playlist.artworkUrl,
                alt: `${playlist.title} cover`,
                gradient: 'linear-gradient(135deg, #FA2D48 0%, #3A1C71 100%)',
                monogram: playlist.title.slice(0, 2).toUpperCase(),
                accentLabel: 'Spotify Playlist',
              }}
              className="aspect-square w-[210px] shrink-0 sm:w-[240px]"
              roundedClass="rounded-[12px]"
              showShadow
              priority
            />
            <div className="min-w-0 flex-1">
              <h1 className="text-[28px] font-bold tracking-tight text-white sm:text-[34px] text-balance">
                {playlist.title}
              </h1>
              <p className="mt-1 text-[18px] font-medium text-[#FA2D48]">
                {playlist.curator}
              </p>
              <p className="mt-1 text-[13px] font-medium text-white/55">
                Spotify · {playlist.trackCount} songs
              </p>
              {playlist.description && (
                <p className="mt-3 max-w-[54ch] text-[14px] leading-relaxed text-white/70">
                  {playlist.description}
                </p>
              )}
            </div>
          </div>

          <div className="mt-8 border-t border-white/10">
            {loading ? (
              <p className="py-12 text-center text-[15px] text-white/60">
                Loading playlist tracks…
              </p>
            ) : tracks.length === 0 ? (
              <p className="py-12 text-center text-[15px] text-white/60">
                No tracks found in this Spotify playlist.
              </p>
            ) : (
              tracks.map((track, idx) => (
                <button
                  key={`${track.id}-${idx}`}
                  type="button"
                  onClick={() => onPlaySpotifyTrack(track)}
                  className="group flex min-h-[62px] w-full items-center gap-3 border-b border-white/8 px-1 py-2 text-left transition-colors hover:bg-white/5"
                >
                  <span className="w-6 text-center text-[13px] text-white/45 tabular-nums">
                    {idx + 1}
                  </span>
                  <Artwork
                    artwork={{
                      src: track.artworkUrl,
                      alt: `${track.title} cover`,
                      gradient: 'linear-gradient(135deg, #1c1c1e 0%, #5c1927 100%)',
                      monogram: track.title.slice(0, 1).toUpperCase(),
                    }}
                    className="h-11 w-11 shrink-0"
                    roundedClass="rounded-[8px]"
                  />
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-[15px] font-medium text-white">
                      {track.title}
                    </p>
                    <p className="truncate text-[13px] text-white/55">
                      {track.artist} · {track.albumTitle}
                    </p>
                  </div>
                  <span className="hidden text-[12px] text-white/45 tabular-nums sm:inline">
                    {formatTime(track.duration)}
                  </span>
                  <Play
                    className="h-4 w-4 shrink-0 text-white/45 group-hover:text-[#FA2D48]"
                    aria-hidden="true"
                  />
                </button>
              ))
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
