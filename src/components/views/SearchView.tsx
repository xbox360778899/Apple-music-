import { useEffect, useMemo, useState } from 'react';
import {
  Heart,
  ListPlus,
  Play,
  Search as SearchIcon,
  X,
} from 'lucide-react';
import {
  ALBUMS,
  ARTISTS,
  EDITORIAL_PLAYLISTS,
  SEARCH_CATEGORIES,
  TRACKS,
} from '../../data/catalog';
import type { CollectionTarget, EditorialPlaylist, Track } from '../../types/music';
import { formatTime, searchCatalog } from '../../utils/musicLogic';
import { Artwork } from '../Artwork';

interface OnlineSearchResult {
  id: string;
  title: string;
  artist: string;
  albumTitle: string;
  duration: number;
  year: number;
  genre: string;
  artworkUrl?: string;
  previewUrl?: string;
  sourceLabel: string;
  qualityLabel: string;
}

interface SearchViewProps {
  customPlaylists: EditorialPlaylist[];
  currentTrackId: string;
  likedTrackIds: string[];
  onOpenCollection: (target: CollectionTarget) => void;
  onPlayTrack: (trackId: string, queue?: string[]) => void;
  onPlayExternalTrack: (track: Track, context?: Track[]) => void;
  onToggleLike: (trackId: string) => void;
  onOpenAddToPlaylist: (trackId: string) => void;
}

function toPlayableTrack(item: OnlineSearchResult): Track {
  return {
    id: item.id,
    title: item.title,
    artist: item.artist,
    albumId: `online-${item.id}`,
    albumTitle: item.albumTitle,
    duration: item.previewUrl ? 30 : item.duration,
    genre: item.genre,
    year: item.year,
    artwork: {
      src: item.artworkUrl,
      alt: `${item.title} cover art`,
      gradient: 'linear-gradient(145deg, #FA2D48 0%, #3A1C71 58%, #111113 100%)',
      monogram: item.title.slice(0, 2).toUpperCase(),
      accentLabel: 'Catalog',
    },
    lyrics: [],
    accentColor: '#FA2D48',
    externalAudioUrl: item.previewUrl,
    sourceLabel: item.sourceLabel,
    qualityLabel: item.qualityLabel,
  };
}

export function SearchView({
  customPlaylists,
  currentTrackId,
  likedTrackIds,
  onOpenCollection,
  onPlayTrack,
  onPlayExternalTrack,
  onToggleLike,
  onOpenAddToPlaylist,
}: SearchViewProps) {
  const [query, setQuery] = useState('');
  const [onlineResults, setOnlineResults] = useState<OnlineSearchResult[]>([]);
  const [searchingOnline, setSearchingOnline] = useState(false);
  const allPlaylists = useMemo(
    () => [...customPlaylists, ...EDITORIAL_PLAYLISTS],
    [customPlaylists]
  );

  const results = useMemo(
    () => searchCatalog(query, TRACKS, ALBUMS, ARTISTS, allPlaylists),
    [query, allPlaylists]
  );

  const hasQuery = query.trim().length > 0;
  const totalResults =
    results.songs.length +
    results.albums.length +
    results.artists.length +
    results.playlists.length;

  useEffect(() => {
    const trimmed = query.trim();
    if (trimmed.length < 2) {
      setOnlineResults([]);
      setSearchingOnline(false);
      return;
    }
    let cancelled = false;
    setSearchingOnline(true);
    const timer = window.setTimeout(() => {
      fetch(`/api/music/search?q=${encodeURIComponent(trimmed)}`)
        .then((res) => (res.ok ? res.json() : { results: [] }))
        .then((data: { results?: OnlineSearchResult[] }) => {
          if (!cancelled) setOnlineResults(Array.isArray(data.results) ? data.results : []);
        })
        .catch(() => {
          if (!cancelled) setOnlineResults([]);
        })
        .finally(() => {
          if (!cancelled) setSearchingOnline(false);
        });
    }, 320);

    return () => {
      cancelled = true;
      window.clearTimeout(timer);
    };
  }, [query]);

  return (
    <div className="view-enter mx-auto max-w-[1220px] px-5 pt-6 pb-8 lg:px-9 lg:pt-8">
      <header className="mb-5">
        <h1 className="mb-4 text-[34px] font-bold tracking-tight leading-none text-white sm:text-[38px]">
          Search
        </h1>

        <div className="relative max-w-[600px]">
          <SearchIcon
            className="pointer-events-none absolute top-1/2 left-3.5 h-[18px] w-[18px] -translate-y-1/2 text-white/50"
            aria-hidden="true"
          />
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Artists, Songs, Albums, and Playlists"
            aria-label="Search music catalog"
            className="h-[46px] w-full rounded-[12px] bg-[#1c1c1e] pr-10 pl-10 text-[16px] text-white placeholder:text-white/45 focus:ring-2 focus:ring-[#FA2D48]/70 focus:outline-none"
          />
          {hasQuery && (
            <button
              type="button"
              onClick={() => setQuery('')}
              aria-label="Clear search"
              className="absolute top-1/2 right-2.5 flex h-8 w-8 -translate-y-1/2 items-center justify-center rounded-full text-white/60 hover:bg-white/10 hover:text-white"
            >
              <X className="h-4 w-4" aria-hidden="true" />
            </button>
          )}
        </div>
      </header>

      {/* Default Browse Categories */}
      {!hasQuery && (
        <section aria-labelledby="browse-categories-heading">
          <h2
            id="browse-categories-heading"
            className="mb-3.5 text-[20px] font-bold tracking-tight text-white"
          >
            Browse Categories
          </h2>
          <div className="grid grid-cols-2 gap-3.5 sm:grid-cols-3 lg:grid-cols-3">
            {SEARCH_CATEGORIES.map((cat) => (
              <button
                key={cat.id}
                type="button"
                onClick={() => setQuery(cat.query)}
                style={{ background: cat.gradient }}
                className="relative flex h-[112px] items-end overflow-hidden rounded-[12px] p-4 text-left transition-transform duration-150 hover:scale-[1.015] active:scale-[0.985]"
              >
                <div
                  aria-hidden="true"
                  className="pointer-events-none absolute inset-0 bg-gradient-to-t from-black/40 to-transparent"
                />
                <span className="relative text-[17px] font-bold text-white">
                  {cat.label}
                </span>
              </button>
            ))}
          </div>
        </section>
      )}

      {/* No Results */}
      {hasQuery && totalResults === 0 && onlineResults.length === 0 && !searchingOnline && (
        <div className="mt-10 rounded-[16px] bg-[#161618] px-6 py-12 text-center">
          <p className="text-[18px] font-semibold text-white">No Results for “{query}”</p>
          <p className="mt-1 text-[14px] text-white/55">
            Try searching for another song title, artist, album, or genre.
          </p>
        </div>
      )}

      {/* Live Online Catalog Results (real 600x600 cover art + playable AAC previews) */}
      {hasQuery && (searchingOnline || onlineResults.length > 0) && (
        <section aria-labelledby="online-catalog-heading" className="mb-8">
          <h2
            id="online-catalog-heading"
            className="mb-2 text-[20px] font-bold text-white"
          >
            {searchingOnline ? 'Searching Catalog…' : 'Top Catalog Matches'}
          </h2>
          {onlineResults.length > 0 && (
            <div className="border-t border-white/10">
              {onlineResults.map((item) => {
                const active = item.id === currentTrackId;
                const track = toPlayableTrack(item);
                const queue = onlineResults
                  .filter((r) => Boolean(r.previewUrl))
                  .map(toPlayableTrack);
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => onPlayExternalTrack(track, queue)}
                    className="flex min-h-[64px] w-full items-center gap-3 border-b border-white/10 py-2 text-left transition-colors hover:bg-white/5"
                  >
                    <Artwork
                      artwork={track.artwork}
                      className="h-12 w-12 shrink-0"
                      roundedClass="rounded-[10px]"
                    />
                    <div className="min-w-0 flex-1">
                      <p
                        className={`truncate text-[15px] font-semibold ${
                          active ? 'text-[#FA2D48]' : 'text-white'
                        }`}
                      >
                        {item.title}
                      </p>
                      <p className="truncate text-[13px] text-white/55">
                        {item.artist} · {item.albumTitle}
                      </p>
                    </div>
                    <span className="hidden text-[12px] text-white/45 sm:inline">
                      {item.previewUrl ? 'Preview' : 'Info'}
                    </span>
                    <Play
                      className={`h-4 w-4 shrink-0 ${
                        active ? 'fill-[#FA2D48] text-[#FA2D48]' : 'text-white/60'
                      }`}
                      aria-hidden="true"
                    />
                  </button>
                );
              })}
            </div>
          )}
        </section>
      )}

      {/* Live Filtered Results */}
      {hasQuery && totalResults > 0 && (
        <div className="space-y-8">
          {results.songs.length > 0 && (
            <section aria-labelledby="search-songs-heading">
              <h2
                id="search-songs-heading"
                className="mb-2 text-[20px] font-bold text-white"
              >
                Songs
              </h2>
              <div className="border-t border-white/10">
                {results.songs.map((track) => {
                  const active = track.id === currentTrackId;
                  const liked = likedTrackIds.includes(track.id);
                  return (
                    <div
                      key={track.id}
                      className="flex min-h-[62px] items-center gap-3 border-b border-white/10 py-2 hover:bg-white/5"
                    >
                      <button
                        type="button"
                        onClick={() =>
                          onPlayTrack(
                            track.id,
                            results.songs.map((t) => t.id)
                          )
                        }
                        className="flex min-w-0 flex-1 items-center gap-3 text-left"
                      >
                        <Artwork
                          artwork={track.artwork}
                          className="h-12 w-12 shrink-0"
                          roundedClass="rounded-[10px]"
                        />
                        <div className="min-w-0 flex-1">
                          <p
                            className={`truncate text-[15px] font-semibold ${
                              active ? 'text-[#FA2D48]' : 'text-white'
                            }`}
                          >
                            {track.title}
                          </p>
                          <p className="truncate text-[13px] text-white/55">
                            Song · {track.artist} · {track.albumTitle}
                          </p>
                        </div>
                      </button>

                      <span className="hidden text-[12px] text-white/45 tabular-nums sm:inline">
                        {formatTime(track.duration)}
                      </span>

                      <button
                        type="button"
                        onClick={() => onToggleLike(track.id)}
                        aria-label={
                          liked
                            ? `Remove ${track.title} from Library`
                            : `Add ${track.title} to Library`
                        }
                        className={`flex h-10 w-10 items-center justify-center rounded-full ${
                          liked ? 'text-[#FA2D48]' : 'text-white/55 hover:text-white'
                        }`}
                      >
                        <Heart
                          className={`h-[18px] w-[18px] ${liked ? 'fill-current' : ''}`}
                          aria-hidden="true"
                        />
                      </button>
                      <button
                        type="button"
                        onClick={() => onOpenAddToPlaylist(track.id)}
                        aria-label={`Add ${track.title} to playlist`}
                        className="flex h-10 w-10 items-center justify-center rounded-full text-white/55 hover:text-white"
                      >
                        <ListPlus className="h-[18px] w-[18px]" aria-hidden="true" />
                      </button>
                    </div>
                  );
                })}
              </div>
            </section>
          )}

          {results.albums.length > 0 && (
            <section aria-labelledby="search-albums-heading">
              <h2
                id="search-albums-heading"
                className="mb-3 text-[20px] font-bold text-white"
              >
                Albums
              </h2>
              <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
                {results.albums.map((album) => (
                  <button
                    key={album.id}
                    type="button"
                    onClick={() => onOpenCollection({ kind: 'album', id: album.id })}
                    className="flex flex-col text-left"
                  >
                    <Artwork
                      artwork={album.artwork}
                      className="aspect-square w-full"
                      roundedClass="rounded-[12px]"
                    />
                    <p className="mt-2 truncate text-[14px] font-semibold text-white">
                      {album.title}
                    </p>
                    <p className="truncate text-[13px] text-white/55">{album.artist}</p>
                  </button>
                ))}
              </div>
            </section>
          )}

          {results.artists.length > 0 && (
            <section aria-labelledby="search-artists-heading">
              <h2
                id="search-artists-heading"
                className="mb-3 text-[20px] font-bold text-white"
              >
                Artists
              </h2>
              <div className="grid grid-cols-2 gap-4 sm:grid-cols-4 lg:grid-cols-5">
                {results.artists.map((artist) => (
                  <button
                    key={artist.id}
                    type="button"
                    onClick={() => onOpenCollection({ kind: 'artist', id: artist.id })}
                    className="flex flex-col items-center text-center"
                  >
                    <Artwork
                      artwork={artist.artwork}
                      className="aspect-square w-full max-w-[152px]"
                      roundedClass="rounded-full"
                    />
                    <p className="mt-2 truncate text-[14px] font-semibold text-white">
                      {artist.name}
                    </p>
                    <p className="truncate text-[12px] text-white/55">{artist.genre}</p>
                  </button>
                ))}
              </div>
            </section>
          )}

          {results.playlists.length > 0 && (
            <section aria-labelledby="search-playlists-heading">
              <h2
                id="search-playlists-heading"
                className="mb-3 text-[20px] font-bold text-white"
              >
                Playlists
              </h2>
              <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
                {results.playlists.map((pl) => (
                  <button
                    key={pl.id}
                    type="button"
                    onClick={() => onOpenCollection({ kind: 'playlist', id: pl.id })}
                    className="flex flex-col text-left"
                  >
                    <Artwork
                      artwork={pl.artwork}
                      className="aspect-square w-full"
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
          )}
        </div>
      )}
    </div>
  );
}
