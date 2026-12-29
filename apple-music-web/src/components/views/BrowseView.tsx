import { Play } from 'lucide-react';
import { ALBUMS, EDITORIAL_PLAYLISTS, TRACKS } from '../../data/catalog';
import type { CollectionTarget } from '../../types/music';
import { formatTime } from '../../utils/musicLogic';
import { Artwork } from '../Artwork';

interface BrowseViewProps {
  currentTrackId: string;
  onOpenCollection: (target: CollectionTarget) => void;
  onPlayTrack: (trackId: string, queue?: string[]) => void;
}

export function BrowseView({
  currentTrackId,
  onOpenCollection,
  onPlayTrack,
}: BrowseViewProps) {
  const spotlights = [
    {
      label: 'Featured Album',
      album: ALBUMS[1],
      note: 'Widescreen nocturnal pop in Spatial Audio.',
    },
    {
      label: 'Premiere Release',
      album: ALBUMS[5],
      note: 'Minimalist dawn piano recorded in quiet stereo.',
    },
    {
      label: 'Late Night Essential',
      album: ALBUMS[0],
      note: 'Analog synths soaked in rain and crimson neon.',
    },
  ];

  const chartTracks = TRACKS.slice(0, 6);

  return (
    <div className="view-enter mx-auto max-w-[1220px] px-5 pt-6 pb-8 lg:px-9 lg:pt-8">
      <header className="mb-6 flex items-end justify-between border-b border-white/10 pb-3">
        <h1 className="text-[34px] font-bold tracking-tight leading-none text-white sm:text-[38px]">
          Browse
        </h1>
      </header>

      {/* Spotlight editorial cards */}
      <section className="mb-9" aria-label="Featured releases">
        <div className="no-scrollbar -mx-5 flex gap-5 overflow-x-auto px-5 pb-2 lg:mx-0 lg:grid lg:grid-cols-3 lg:px-0">
          {spotlights.map(({ label, album, note }) => (
            <article key={album.id} className="w-[300px] shrink-0 lg:w-auto">
              <p className="text-[12px] font-semibold text-[#1ed760]">{label}</p>
              <h2 className="mt-0.5 truncate text-[21px] font-bold leading-tight text-white">
                {album.title}
              </h2>
              <p className="mb-2.5 truncate text-[14px] text-white/60">
                {album.artist}
              </p>
              <button
                type="button"
                onClick={() => onOpenCollection({ kind: 'album', id: album.id })}
                className="group relative block w-full overflow-hidden rounded-[12px] text-left"
              >
                <div className="relative aspect-[16/10] w-full">
                  <Artwork
                    artwork={album.artwork}
                    className="h-full w-full transition-transform duration-300 group-hover:scale-[1.03]"
                    roundedClass="rounded-[12px]"
                  />
                  <div
                    aria-hidden="true"
                    className="absolute inset-0 bg-gradient-to-t from-black/82 via-black/22 to-transparent"
                  />
                  <p className="absolute inset-x-4 bottom-3.5 text-[13px] font-medium text-white/90">
                    {note}
                  </p>
                </div>
              </button>
            </article>
          ))}
        </div>
      </section>

      {/* New Releases horizontal strip */}
      <section className="mb-9" aria-labelledby="browse-new-releases">
        <h2
          id="browse-new-releases"
          className="mb-3.5 text-[22px] font-bold tracking-tight text-white"
        >
          New Releases
        </h2>
        <div className="no-scrollbar -mx-5 flex gap-4 overflow-x-auto px-5 pb-2 lg:mx-0 lg:px-0">
          {ALBUMS.map((album) => (
            <button
              key={album.id}
              type="button"
              onClick={() => onOpenCollection({ kind: 'album', id: album.id })}
              className="group flex w-[160px] shrink-0 flex-col text-left sm:w-[178px]"
            >
              <Artwork
                artwork={album.artwork}
                className="aspect-square w-full transition-transform duration-300 group-hover:scale-[1.03]"
                roundedClass="rounded-[12px]"
              />
              <p className="mt-2 truncate text-[14px] font-semibold text-white">
                {album.title}
              </p>
              <p className="mt-0.5 truncate text-[13px] text-white/55">
                {album.artist} · {album.genre}
              </p>
            </button>
          ))}
        </div>
      </section>

      {/* Top Songs chart list */}
      <section className="mb-9" aria-labelledby="browse-top-songs">
        <h2
          id="browse-top-songs"
          className="mb-3 text-[22px] font-bold tracking-tight text-white"
        >
          Top Songs
        </h2>
        <div className="grid grid-cols-1 gap-x-8 md:grid-cols-2">
          {chartTracks.map((track, idx) => {
            const active = track.id === currentTrackId;
            return (
              <button
                key={track.id}
                type="button"
                onClick={() =>
                  onPlayTrack(
                    track.id,
                    chartTracks.map((t) => t.id)
                  )
                }
                className="group flex min-h-[64px] items-center gap-3 border-b border-white/10 py-2 text-left transition-colors hover:bg-white/5"
              >
                <span className="w-5 text-center text-[14px] font-semibold text-white/50 tabular-nums">
                  {idx + 1}
                </span>
                <Artwork
                  artwork={track.artwork}
                  className="h-12 w-12 shrink-0"
                  roundedClass="rounded-[10px]"
                />
                <div className="min-w-0 flex-1">
                  <p
                    className={`truncate text-[15px] font-semibold ${
                      active ? 'text-[#1ed760]' : 'text-white'
                    }`}
                  >
                    {track.title}
                  </p>
                  <p className="truncate text-[13px] text-white/55">
                    {track.artist} · {track.albumTitle}
                  </p>
                </div>
                <span className="mr-1 text-[12px] text-white/45 tabular-nums">
                  {formatTime(track.duration)}
                </span>
                <Play
                  className="h-4 w-4 shrink-0 text-white/45 group-hover:text-[#1ed760]"
                  aria-hidden="true"
                />
              </button>
            );
          })}
        </div>
      </section>

      {/* Curated Editorial Playlists */}
      <section aria-labelledby="browse-playlists">
        <h2
          id="browse-playlists"
          className="mb-3.5 text-[22px] font-bold tracking-tight text-white"
        >
          Curated Playlists
        </h2>
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
          {EDITORIAL_PLAYLISTS.map((pl) => (
            <button
              key={pl.id}
              type="button"
              onClick={() => onOpenCollection({ kind: 'playlist', id: pl.id })}
              className="group flex flex-col text-left"
            >
              <Artwork
                artwork={pl.artwork}
                className="aspect-square w-full transition-transform duration-300 group-hover:scale-[1.03]"
                roundedClass="rounded-[12px]"
              />
              <p className="mt-2 truncate text-[14px] font-semibold text-white">
                {pl.title}
              </p>
              <p className="truncate text-[13px] text-white/55">{pl.curator}</p>
            </button>
          ))}
        </div>
      </section>
    </div>
  );
}
