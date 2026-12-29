import { Play, User } from 'lucide-react';
import {
  ALBUMS,
  EDITORIAL_PLAYLISTS,
  getTracksByIds,
} from '../../data/catalog';
import type { CollectionTarget } from '../../types/music';
import type { SpotifyAccountProfile } from '../../hooks/useSpotifyAccount';
import { Artwork } from '../Artwork';

interface ListenNowViewProps {
  recentlyPlayedIds: string[];
  currentTrackId: string;
  isPlaying: boolean;
  spotifyConnected: boolean;
  spotifyProfile: SpotifyAccountProfile | null;
  onOpenAccount: () => void;
  onOpenCollection: (target: CollectionTarget) => void;
  onPlayTrack: (trackId: string, queue?: string[]) => void;
}

export function ListenNowView({
  recentlyPlayedIds,
  currentTrackId,
  isPlaying,
  spotifyConnected,
  spotifyProfile,
  onOpenAccount,
  onOpenCollection,
  onPlayTrack,
}: ListenNowViewProps) {
  const topPicks = [
    { kind: 'album' as const, album: ALBUMS[0], kicker: 'Heavy Rotation' },
    { kind: 'album' as const, album: ALBUMS[2], kicker: 'Essential Listening' },
    { kind: 'album' as const, album: ALBUMS[1], kicker: 'New Release' },
    { kind: 'album' as const, album: ALBUMS[5], kicker: 'Spatial Audio' },
  ];

  const recentTracks = getTracksByIds(
    recentlyPlayedIds.length > 0
      ? recentlyPlayedIds
      : ['tr-after-rain', 'tr-sunday-groove', 'tr-dusk-lines', 'tr-stage-haze']
  );

  const madeForYou = EDITORIAL_PLAYLISTS;
  const newReleases = [ALBUMS[1], ALBUMS[5], ALBUMS[0], ALBUMS[2], ALBUMS[3], ALBUMS[4]];

  return (
    <div className="view-enter mx-auto max-w-[1220px] px-5 pt-6 pb-8 lg:px-9 lg:pt-8">
      <header className="mb-6 flex items-center justify-between gap-4 border-b border-white/10 pb-3">
        <h1 className="text-[34px] font-bold tracking-tight leading-none text-white sm:text-[38px]">
          Listen Now
        </h1>
        <button
          type="button"
          onClick={onOpenAccount}
          aria-label={spotifyConnected ? 'Open Spotify account' : 'Sign in with Spotify'}
          className="flex h-10 w-10 shrink-0 items-center justify-center overflow-hidden rounded-full bg-white/12 text-white transition-colors hover:bg-white/20"
        >
          {spotifyConnected && spotifyProfile?.imageUrl ? (
            <img
              src={spotifyProfile.imageUrl}
              alt={spotifyProfile.displayName}
              referrerPolicy="no-referrer"
              className="h-full w-full object-cover"
            />
          ) : (
            <User className="h-5 w-5 text-[#1ed760]" aria-hidden="true" />
          )}
        </button>
      </header>

      {/* Top Picks — Large editorial horizontal cards */}
      <section className="mb-9" aria-labelledby="heading-top-picks">
        <h2
          id="heading-top-picks"
          className="mb-3.5 text-[22px] font-bold tracking-tight text-white"
        >
          Top Picks
        </h2>
        <div className="no-scrollbar -mx-5 flex gap-4 overflow-x-auto px-5 pb-2 lg:mx-0 lg:px-0">
          {topPicks.map(({ album, kicker }) => (
            <article
              key={album.id}
              className="group flex w-[238px] shrink-0 flex-col sm:w-[258px]"
            >
              <p className="mb-1.5 text-[12px] font-medium text-white/55">
                {kicker}
              </p>
              <div className="relative overflow-hidden rounded-[12px] bg-[#1a1a1a]">
                <button
                  type="button"
                  onClick={() => onOpenCollection({ kind: 'album', id: album.id })}
                  className="block w-full text-left"
                  aria-label={`Open ${album.title} by ${album.artist}`}
                >
                  <div className="relative aspect-[4/4.3] w-full">
                    <Artwork
                      artwork={album.artwork}
                      className="h-full w-full"
                      roundedClass="rounded-[12px]"
                      priority
                    />
                    {/* Measured dark scrim for guaranteed WCAG contrast */}
                    <div
                      aria-hidden="true"
                      className="absolute inset-0 bg-gradient-to-t from-black/88 via-black/28 to-transparent"
                    />
                    <div className="absolute inset-x-0 bottom-0 p-4">
                      <p className="truncate text-[17px] font-bold leading-snug text-white">
                        {album.title}
                      </p>
                      <p className="truncate text-[13px] font-medium text-white/75">
                        {album.artist}
                      </p>
                    </div>
                  </div>
                </button>
                <button
                  type="button"
                  onClick={(e) => {
                    e.stopPropagation();
                    onPlayTrack(album.trackIds[0], album.trackIds);
                  }}
                  aria-label={`Play ${album.title}`}
                  className="absolute right-3 bottom-3 flex h-10 w-10 items-center justify-center rounded-full bg-white/22 text-white backdrop-blur-md transition-transform duration-150 hover:scale-105 hover:bg-[#1ed760] active:scale-95"
                >
                  <Play className="h-4 w-4 translate-x-[1px] fill-current" aria-hidden="true" />
                </button>
              </div>
            </article>
          ))}
        </div>
      </section>

      {/* Recently Played */}
      <section className="mb-9" aria-labelledby="heading-recently-played">
        <h2
          id="heading-recently-played"
          className="mb-3.5 text-[22px] font-bold tracking-tight text-white"
        >
          Recently Played
        </h2>
        <div className="no-scrollbar -mx-5 flex gap-4 overflow-x-auto px-5 pb-2 lg:mx-0 lg:px-0">
          {recentTracks.map((track) => {
            const active = track.id === currentTrackId;
            return (
              <div
                key={track.id}
                className="group flex w-[156px] shrink-0 flex-col sm:w-[172px]"
              >
                <button
                  type="button"
                  onClick={() => onPlayTrack(track.id, recentTracks.map((t) => t.id))}
                  aria-label={`Play ${track.title} by ${track.artist}`}
                  className="relative block w-full overflow-hidden rounded-[12px] text-left"
                >
                  <Artwork
                    artwork={track.artwork}
                    className="aspect-square w-full transition-transform duration-300 group-hover:scale-[1.03]"
                    roundedClass="rounded-[12px]"
                  />
                  {active && isPlaying && (
                    <span
                      aria-hidden="true"
                      className="absolute right-2.5 bottom-2.5 flex h-7 w-7 items-end justify-center gap-[2px] rounded-full bg-black/65 p-1.5 backdrop-blur-sm"
                    >
                      <span className="eq-bar h-3 w-[2.5px] rounded-full bg-[#1ed760]" />
                      <span
                        className="eq-bar h-3 w-[2.5px] rounded-full bg-[#1ed760]"
                        style={{ animationDelay: '180ms' }}
                      />
                      <span
                        className="eq-bar h-3 w-[2.5px] rounded-full bg-[#1ed760]"
                        style={{ animationDelay: '360ms' }}
                      />
                    </span>
                  )}
                </button>
                <button
                  type="button"
                  onClick={() => onOpenCollection({ kind: 'album', id: track.albumId })}
                  className="mt-2 text-left"
                >
                  <p
                    className={`truncate text-[14px] font-semibold leading-tight ${
                      active ? 'text-[#1ed760]' : 'text-white'
                    }`}
                  >
                    {track.title}
                  </p>
                  <p className="mt-0.5 truncate text-[13px] text-white/55">
                    {track.artist}
                  </p>
                </button>
              </div>
            );
          })}
        </div>
      </section>

      {/* Made For You */}
      <section className="mb-9" aria-labelledby="heading-made-for-you">
        <h2
          id="heading-made-for-you"
          className="mb-3.5 text-[22px] font-bold tracking-tight text-white"
        >
          Made For You
        </h2>
        <div className="no-scrollbar -mx-5 flex gap-4 overflow-x-auto px-5 pb-2 lg:mx-0 lg:px-0">
          {madeForYou.map((pl) => (
            <button
              key={pl.id}
              type="button"
              onClick={() => onOpenCollection({ kind: 'playlist', id: pl.id })}
              className="group flex w-[176px] shrink-0 flex-col text-left sm:w-[196px]"
            >
              <Artwork
                artwork={pl.artwork}
                className="aspect-square w-full transition-transform duration-300 group-hover:scale-[1.03]"
                roundedClass="rounded-[12px]"
              />
              <p className="mt-2 truncate text-[14px] font-semibold leading-tight text-white">
                {pl.title}
              </p>
              <p className="mt-0.5 truncate text-[13px] text-white/55">
                {pl.curator} · {pl.trackIds.length} songs
              </p>
            </button>
          ))}
        </div>
      </section>

      {/* New Releases */}
      <section aria-labelledby="heading-new-releases">
        <h2
          id="heading-new-releases"
          className="mb-3.5 text-[22px] font-bold tracking-tight text-white"
        >
          New Releases
        </h2>
        <div className="no-scrollbar -mx-5 flex gap-4 overflow-x-auto px-5 pb-2 lg:mx-0 lg:px-0">
          {newReleases.map((album) => (
            <button
              key={album.id}
              type="button"
              onClick={() => onOpenCollection({ kind: 'album', id: album.id })}
              className="group flex w-[156px] shrink-0 flex-col text-left sm:w-[172px]"
            >
              <Artwork
                artwork={album.artwork}
                className="aspect-square w-full transition-transform duration-300 group-hover:scale-[1.03]"
                roundedClass="rounded-[12px]"
              />
              <p className="mt-2 truncate text-[14px] font-semibold leading-tight text-white">
                {album.title}
              </p>
              <p className="mt-0.5 truncate text-[13px] text-white/55">
                {album.artist} · {album.year}
              </p>
            </button>
          ))}
        </div>
      </section>
    </div>
  );
}
