import { useEffect } from 'react';
import {
  ChevronLeft,
  Heart,
  ListPlus,
  Pause,
  Play,
  Shuffle,
  Trash2,
} from 'lucide-react';
import {
  ALBUMS,
  ARTISTS,
  EDITORIAL_PLAYLISTS,
  RADIO_STATIONS,
  getTracksByIds,
} from '../data/catalog';
import type { CollectionTarget, EditorialPlaylist } from '../types/music';
import { formatTime } from '../utils/musicLogic';
import { Artwork } from './Artwork';

interface AlbumDetailModalProps {
  target: CollectionTarget | null;
  customPlaylists: EditorialPlaylist[];
  currentTrackId: string;
  isPlaying: boolean;
  likedTrackIds: string[];
  onClose: () => void;
  onPlayQueue: (trackIds: string[], startIndex?: number, shuffle?: boolean) => void;
  onTogglePlay: () => void;
  onToggleLike: (trackId: string) => void;
  onAddToPlaylist: (trackId: string) => void;
  onRemoveFromCustomPlaylist: (playlistId: string, trackId: string) => void;
  onDeleteCustomPlaylist: (playlistId: string) => void;
}

export function AlbumDetailModal({
  target,
  customPlaylists,
  currentTrackId,
  isPlaying,
  likedTrackIds,
  onClose,
  onPlayQueue,
  onTogglePlay,
  onToggleLike,
  onAddToPlaylist,
  onRemoveFromCustomPlaylist,
  onDeleteCustomPlaylist,
}: AlbumDetailModalProps) {
  useEffect(() => {
    if (!target) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [target, onClose]);

  if (!target) return null;

  const allPlaylists = [...customPlaylists, ...EDITORIAL_PLAYLISTS];
  let title = '';
  let subtitle = '';
  let metaLine = '';
  let description = '';
  let artwork = ALBUMS[0].artwork;
  let trackIds: string[] = [];
  let isCustomPlaylist = false;
  let customPlaylistId = '';

  if (target.kind === 'album') {
    const album = ALBUMS.find((a) => a.id === target.id);
    if (!album) return null;
    title = album.title;
    subtitle = album.artist;
    metaLine = `${album.genre} · ${album.year}${album.spatial ? ' · Spatial Audio' : ''}`;
    description = album.description;
    artwork = album.artwork;
    trackIds = album.trackIds;
  } else if (target.kind === 'playlist') {
    const pl = allPlaylists.find((p) => p.id === target.id);
    if (!pl) return null;
    title = pl.title;
    subtitle = pl.curator;
    metaLine = `Playlist · ${pl.trackIds.length} ${pl.trackIds.length === 1 ? 'song' : 'songs'}`;
    description = pl.description;
    artwork = pl.artwork;
    trackIds = pl.trackIds;
    isCustomPlaylist = Boolean(pl.isCustom);
    customPlaylistId = pl.id;
  } else if (target.kind === 'radio') {
    const station = RADIO_STATIONS.find((s) => s.id === target.id);
    if (!station) return null;
    title = station.title;
    subtitle = station.host;
    metaLine = `Radio · ${station.schedule}`;
    description = station.tagline;
    artwork = station.artwork;
    trackIds = station.trackIds;
  } else {
    const artist = ARTISTS.find((ar) => ar.id === target.id);
    if (!artist) return null;
    title = artist.name;
    subtitle = artist.genre;
    metaLine = artist.monthlyListeners;
    description = `Top songs and studio releases from ${artist.name}.`;
    artwork = artist.artwork;
    trackIds = artist.topTrackIds;
  }

  const tracks = getTracksByIds(trackIds);

  return (
    <div
      className="fixed inset-0 z-40 flex flex-col bg-black/95 lg:left-[240px] lg:pb-[80px]"
      role="dialog"
      aria-modal="true"
      aria-label={title}
    >
      {/* Top sticky header */}
      <div className="frosted-bar pt-safe sticky top-0 z-10 flex h-[56px] shrink-0 items-center justify-between border-b border-white/10 px-4">
        <button
          type="button"
          onClick={onClose}
          className="flex min-h-[44px] items-center gap-1 pr-3 text-[16px] font-medium text-[#1ed760] whitespace-nowrap"
        >
          <ChevronLeft className="h-5 w-5" aria-hidden="true" />
          <span>Back</span>
        </button>

        {isCustomPlaylist && (
          <button
            type="button"
            onClick={() => {
              onDeleteCustomPlaylist(customPlaylistId);
              onClose();
            }}
            aria-label={`Delete playlist ${title}`}
            className="flex min-h-[44px] items-center gap-1.5 rounded-[10px] px-3 text-[14px] font-medium text-white/65 hover:bg-white/10 hover:text-[#FF4F6B]"
          >
            <Trash2 className="h-4 w-4" aria-hidden="true" />
            <span>Delete</span>
          </button>
        )}
      </div>

      {/* Scrollable detail body */}
      <div className="no-scrollbar flex-1 overflow-y-auto px-5 pt-6 pb-[148px] lg:px-10 lg:pb-12">
        <div className="mx-auto max-w-[960px]">
          <div className="flex flex-col items-center gap-6 text-center md:flex-row md:items-end md:text-left">
            <Artwork
              artwork={artwork}
              className="aspect-square w-[210px] shrink-0 sm:w-[240px]"
              roundedClass="rounded-[12px]"
              showShadow
              priority
            />
            <div className="min-w-0 flex-1">
              <h1 className="text-[28px] font-bold tracking-tight text-white sm:text-[34px] text-balance">
                {title}
              </h1>
              <p className="mt-1 text-[18px] font-medium text-[#1ed760]">{subtitle}</p>
              <p className="mt-1 text-[13px] font-medium text-white/55">{metaLine}</p>
              <p className="mt-3 max-w-[54ch] text-[14px] leading-relaxed text-white/70">
                {description}
              </p>

              <div className="mt-5 flex items-center justify-center gap-3 md:justify-start">
                <button
                  type="button"
                  disabled={tracks.length === 0}
                  onClick={() => onPlayQueue(trackIds, 0, false)}
                  className="flex min-h-[46px] min-w-[136px] items-center justify-center gap-2 rounded-[12px] bg-[#1ed760] px-6 text-[15px] font-semibold text-white transition-colors hover:bg-[#1fdf64] active:scale-[0.98] disabled:opacity-40"
                >
                  <Play className="h-4 w-4 fill-current" aria-hidden="true" />
                  <span>Play</span>
                </button>
                <button
                  type="button"
                  disabled={tracks.length === 0}
                  onClick={() => onPlayQueue(trackIds, 0, true)}
                  className="flex min-h-[46px] min-w-[136px] items-center justify-center gap-2 rounded-[12px] bg-white/12 px-6 text-[15px] font-semibold text-[#FF4F6B] transition-colors hover:bg-white/18 active:scale-[0.98] disabled:opacity-40"
                >
                  <Shuffle className="h-4 w-4" aria-hidden="true" />
                  <span>Shuffle</span>
                </button>
              </div>
            </div>
          </div>

          {/* Track list */}
          <div className="mt-8 border-t border-white/10">
            {tracks.length === 0 ? (
              <p className="py-10 text-center text-[15px] text-white/55">
                No songs in this playlist yet. Add songs from Search or Listen Now.
              </p>
            ) : (
              tracks.map((track, idx) => {
                const isCurrent = track.id === currentTrackId;
                const liked = likedTrackIds.includes(track.id);
                return (
                  <div
                    key={track.id}
                    className="flex min-h-[60px] items-center gap-3 border-b border-white/8 px-1 py-2 transition-colors hover:bg-white/5"
                  >
                    <button
                      type="button"
                      onClick={() => {
                        if (isCurrent) onTogglePlay();
                        else onPlayQueue(trackIds, idx, false);
                      }}
                      className="flex min-w-0 flex-1 items-center gap-3 text-left"
                    >
                      <span
                        className={`w-6 text-center text-[13px] font-medium tabular-nums ${
                          isCurrent ? 'text-[#1ed760]' : 'text-white/45'
                        }`}
                      >
                        {isCurrent && isPlaying ? (
                          <Pause className="mx-auto h-4 w-4 fill-current" aria-hidden="true" />
                        ) : (
                          idx + 1
                        )}
                      </span>
                      <div className="min-w-0 flex-1">
                        <p
                          className={`truncate text-[15px] font-medium ${
                            isCurrent ? 'text-[#1ed760]' : 'text-white'
                          }`}
                        >
                          {track.title}
                        </p>
                        <p className="truncate text-[13px] text-white/55">{track.artist}</p>
                      </div>
                    </button>

                    <span className="hidden text-[13px] text-white/45 tabular-nums sm:inline">
                      {formatTime(track.duration)}
                    </span>

                    <button
                      type="button"
                      onClick={() => onToggleLike(track.id)}
                      aria-label={liked ? `Remove ${track.title} from Library` : `Add ${track.title} to Library`}
                      className={`flex h-10 w-10 items-center justify-center rounded-full transition-colors ${
                        liked ? 'text-[#1ed760]' : 'text-white/55 hover:bg-white/10 hover:text-white'
                      }`}
                    >
                      <Heart className={`h-[18px] w-[18px] ${liked ? 'fill-current' : ''}`} aria-hidden="true" />
                    </button>

                    <button
                      type="button"
                      onClick={() => onAddToPlaylist(track.id)}
                      aria-label={`Add ${track.title} to playlist`}
                      className="flex h-10 w-10 items-center justify-center rounded-full text-white/55 transition-colors hover:bg-white/10 hover:text-white"
                    >
                      <ListPlus className="h-[18px] w-[18px]" aria-hidden="true" />
                    </button>

                    {isCustomPlaylist && (
                      <button
                        type="button"
                        onClick={() => onRemoveFromCustomPlaylist(customPlaylistId, track.id)}
                        aria-label={`Remove ${track.title} from ${title}`}
                        className="flex h-10 w-10 items-center justify-center rounded-full text-white/45 transition-colors hover:bg-white/10 hover:text-[#FF4F6B]"
                      >
                        <Trash2 className="h-4 w-4" aria-hidden="true" />
                      </button>
                    )}
                  </div>
                );
              })
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
