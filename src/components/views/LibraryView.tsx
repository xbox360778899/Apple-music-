import { useEffect, useRef, useState } from 'react';
import {
  Heart,
  ListPlus,
  Play,
  Plus,
  RefreshCw,
  Trash2,
  Upload,
  User,
} from 'lucide-react';
import { ALBUMS, ARTISTS, getTracksByIds } from '../../data/catalog';
import type {
  SpotifyLibraryData,
  SpotifyPlaylistItem,
  SpotifyTrackItem,
} from '../../hooks/useSpotifyAccount';
import type { CollectionTarget, LibraryState, Track } from '../../types/music';
import { formatTime } from '../../utils/musicLogic';
import { Artwork } from '../Artwork';

type LibrarySection = 'playlists' | 'songs' | 'albums' | 'artists';
type LibrarySource = 'local' | 'spotify';

interface LibraryViewProps {
  library: LibraryState;
  localTracks: Track[];
  currentTrackId: string;
  spotifyConnected: boolean;
  spotifySyncing: boolean;
  spotifyLibrary: SpotifyLibraryData | null;
  onSyncSpotify: () => void;
  onOpenAccount: () => void;
  onOpenCollection: (target: CollectionTarget) => void;
  onPlayTrack: (trackId: string, queue?: string[]) => void;
  onPlayLocalTrack: (track: Track) => void;
  onImportLocalFiles: (files: FileList) => void;
  onPlaySpotifyTrack: (track: SpotifyTrackItem) => void;
  onOpenSpotifyPlaylist: (playlist: SpotifyPlaylistItem) => void;
  onToggleLike: (trackId: string) => void;
  onOpenCreatePlaylist: () => void;
  onOpenAddToPlaylist: (trackId: string) => void;
  onDeletePlaylist: (playlistId: string) => void;
}

export function LibraryView({
  library,
  localTracks,
  currentTrackId,
  spotifyConnected,
  spotifySyncing,
  spotifyLibrary,
  onSyncSpotify,
  onOpenAccount,
  onOpenCollection,
  onPlayTrack,
  onPlayLocalTrack,
  onImportLocalFiles,
  onPlaySpotifyTrack,
  onOpenSpotifyPlaylist,
  onToggleLike,
  onOpenCreatePlaylist,
  onOpenAddToPlaylist,
  onDeletePlaylist,
}: LibraryViewProps) {
  const [source, setSource] = useState<LibrarySource>(
    spotifyConnected ? 'spotify' : 'local'
  );
  const [section, setSection] = useState<LibrarySection>('playlists');
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    if (spotifyConnected && spotifyLibrary) {
      setSource('spotify');
    } else if (!spotifyConnected) {
      setSource('local');
    }
  }, [spotifyConnected, spotifyLibrary]);

  const likedTracks = getTracksByIds(library.likedTrackIds);

  const segments: { id: LibrarySection; label: string }[] = [
    { id: 'playlists', label: 'Playlists' },
    { id: 'songs', label: 'Songs' },
    { id: 'albums', label: 'Albums' },
    { id: 'artists', label: 'Artists' },
  ];

  const showSpotify = source === 'spotify' && spotifyConnected;

  return (
    <div className="view-enter mx-auto max-w-[1220px] px-5 pt-6 pb-8 lg:px-9 lg:pt-8">
      <header className="mb-5 flex items-center justify-between gap-3 border-b border-white/10 pb-3">
        <h1 className="text-[34px] font-bold tracking-tight leading-none text-white sm:text-[38px]">
          Library
        </h1>
        <div className="flex items-center gap-2">
          {showSpotify ? (
            <button
              type="button"
              onClick={onSyncSpotify}
              disabled={spotifySyncing}
              className="flex min-h-[40px] items-center gap-1.5 rounded-[10px] bg-white/12 px-3.5 text-[14px] font-semibold text-white whitespace-nowrap transition-colors hover:bg-white/18 disabled:opacity-50"
            >
              <RefreshCw
                className={`h-4 w-4 ${spotifySyncing ? 'animate-spin' : ''}`}
                aria-hidden="true"
              />
              <span>{spotifySyncing ? 'Syncing' : 'Sync'}</span>
            </button>
          ) : (
            <div className="flex items-center gap-2">
              <input
                ref={fileInputRef}
                type="file"
                accept="audio/*"
                multiple
                className="sr-only"
                onChange={(e) => {
                  if (e.target.files && e.target.files.length > 0) {
                    onImportLocalFiles(e.target.files);
                    setSource('local');
                    setSection('songs');
                    e.target.value = '';
                  }
                }}
              />
              <button
                type="button"
                onClick={() => fileInputRef.current?.click()}
                className="flex min-h-[40px] items-center gap-1.5 rounded-[10px] bg-white/12 px-3.5 text-[14px] font-semibold text-white whitespace-nowrap transition-colors hover:bg-white/18"
              >
                <Upload className="h-4 w-4" aria-hidden="true" />
                <span className="hidden sm:inline">Import Audio</span>
              </button>
              <button
                type="button"
                onClick={onOpenCreatePlaylist}
                className="flex min-h-[40px] items-center gap-1.5 rounded-[10px] bg-[#1ed760] px-4 text-[14px] font-semibold text-white whitespace-nowrap transition-colors hover:bg-[#1fdf64] active:scale-[0.98]"
              >
                <Plus className="h-4 w-4" aria-hidden="true" />
                <span>New Playlist</span>
              </button>
            </div>
          )}
          <button
            type="button"
            onClick={onOpenAccount}
            aria-label={spotifyConnected ? 'Open Spotify account' : 'Connect Spotify'}
            className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-white/12 text-white hover:bg-white/20"
          >
            <User className="h-5 w-5 text-[#1ed760]" aria-hidden="true" />
          </button>
        </div>
      </header>

      {/* Connect Spotify Prompt Card (when signed out) */}
      {!spotifyConnected && (
        <div className="mb-6 flex flex-col items-start justify-between gap-4 rounded-[16px] bg-gradient-to-r from-[#1a1a1a] to-[#2a1219] p-5 sm:flex-row sm:items-center">
          <div className="min-w-0">
            <p className="text-[17px] font-bold text-white">
              Sync Your Spotify Library
            </p>
            <p className="mt-0.5 text-[14px] text-white/65">
              Sign in with Spotify to bring your saved songs, playlists, albums, and artists into this Apple Music layout.
            </p>
          </div>
          <button
            type="button"
            onClick={onOpenAccount}
            className="shrink-0 rounded-[12px] bg-[#1ed760] px-5 py-2.5 text-[14px] font-semibold text-white whitespace-nowrap transition-colors hover:bg-[#1fdf64]"
          >
            Sign In with Spotify
          </button>
        </div>
      )}

      {/* Source switcher when Spotify is connected */}
      {spotifyConnected && (
        <div className="mb-4 inline-flex items-center gap-1 rounded-[10px] bg-white/8 p-1">
          <button
            type="button"
            onClick={() => setSource('spotify')}
            className={`min-h-[32px] rounded-[8px] px-3 text-[13px] font-semibold whitespace-nowrap transition-colors ${
              source === 'spotify'
                ? 'bg-[#1ed760] text-black'
                : 'text-white/65 hover:text-white'
            }`}
          >
            Spotify Library
          </button>
          <button
            type="button"
            onClick={() => setSource('local')}
            className={`min-h-[32px] rounded-[8px] px-3 text-[13px] font-semibold whitespace-nowrap transition-colors ${
              source === 'local'
                ? 'bg-white/18 text-white'
                : 'text-white/65 hover:text-white'
            }`}
          >
            Saved in App
          </button>
        </div>
      )}

      {/* Interactive segmented filter control */}
      <div
        role="tablist"
        aria-label="Library sections"
        className="mb-7 inline-flex w-full max-w-[420px] items-center gap-1 rounded-[10px] bg-[#1a1a1a] p-1"
      >
        {segments.map((seg) => {
          const active = section === seg.id;
          return (
            <button
              key={seg.id}
              type="button"
              role="tab"
              aria-selected={active}
              onClick={() => setSection(seg.id)}
              className={`min-h-[34px] flex-1 rounded-[8px] px-2.5 text-[13px] font-semibold whitespace-nowrap transition-colors ${
                active
                  ? 'bg-white/16 text-white shadow-sm'
                  : 'text-white/55 hover:text-white/90'
              }`}
            >
              {seg.label}
            </button>
          );
        })}
      </div>

      {/* ===== SPOTIFY SYNCED LIBRARY ===== */}
      {showSpotify && (
        <>
          {spotifySyncing && !spotifyLibrary ? (
            <div className="rounded-[16px] bg-[#161618] px-6 py-14 text-center text-[15px] text-white/65">
              Syncing your Spotify library…
            </div>
          ) : (
            <>
              {section === 'playlists' && (
                <section aria-label="Spotify playlists">
                  {!spotifyLibrary || spotifyLibrary.playlists.length === 0 ? (
                    <div className="rounded-[16px] bg-[#161618] px-6 py-12 text-center text-white/60">
                      No Spotify playlists found on this account.
                    </div>
                  ) : (
                    <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
                      {spotifyLibrary.playlists.map((pl) => (
                        <button
                          key={pl.id}
                          type="button"
                          onClick={() => onOpenSpotifyPlaylist(pl)}
                          className="group flex flex-col text-left"
                        >
                          <Artwork
                            artwork={{
                              src: pl.artworkUrl,
                              alt: `${pl.title} cover`,
                              gradient: 'linear-gradient(135deg, #1ed760 0%, #3A1C71 100%)',
                              monogram: pl.title.slice(0, 2).toUpperCase(),
                              accentLabel: 'Spotify',
                            }}
                            className="aspect-square w-full transition-transform duration-300 group-hover:scale-[1.02]"
                            roundedClass="rounded-[12px]"
                          />
                          <p className="mt-2 truncate text-[14px] font-semibold text-white">
                            {pl.title}
                          </p>
                          <p className="truncate text-[13px] text-white/55">
                            {pl.curator} · {pl.trackCount} songs
                          </p>
                        </button>
                      ))}
                    </div>
                  )}
                </section>
              )}

              {section === 'songs' && (
                <section aria-label="Spotify liked songs">
                  {!spotifyLibrary || spotifyLibrary.tracks.length === 0 ? (
                    <div className="rounded-[16px] bg-[#161618] px-6 py-12 text-center text-white/60">
                      No saved Spotify songs found on this account.
                    </div>
                  ) : (
                    <div className="border-t border-white/10">
                      {spotifyLibrary.tracks.map((track) => {
                        const active = track.id === currentTrackId;
                        return (
                          <button
                            key={track.id}
                            type="button"
                            onClick={() => onPlaySpotifyTrack(track)}
                            className="flex min-h-[64px] w-full items-center gap-3 border-b border-white/10 py-2 text-left transition-colors hover:bg-white/5"
                          >
                            <Artwork
                              artwork={{
                                src: track.artworkUrl,
                                alt: `${track.title} cover`,
                                gradient: 'linear-gradient(135deg, #1a1a1a 0%, #5c1927 100%)',
                                monogram: track.title.slice(0, 1).toUpperCase(),
                              }}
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
                            <span className="text-[12px] text-white/45 tabular-nums">
                              {formatTime(track.duration)}
                            </span>
                          </button>
                        );
                      })}
                    </div>
                  )}
                </section>
              )}

              {section === 'albums' && (
                <section aria-label="Spotify saved albums">
                  {!spotifyLibrary || spotifyLibrary.albums.length === 0 ? (
                    <div className="rounded-[16px] bg-[#161618] px-6 py-12 text-center text-white/60">
                      No saved albums found on this account.
                    </div>
                  ) : (
                    <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
                      {spotifyLibrary.albums.map((album) => (
                        <div key={album.id} className="flex flex-col text-left">
                          <Artwork
                            artwork={{
                              src: album.artworkUrl,
                              alt: `${album.title} cover`,
                              gradient: 'linear-gradient(135deg, #232526 0%, #414345 100%)',
                              monogram: album.title.slice(0, 2).toUpperCase(),
                            }}
                            className="aspect-square w-full"
                            roundedClass="rounded-[12px]"
                          />
                          <p className="mt-2 truncate text-[14px] font-semibold text-white">
                            {album.title}
                          </p>
                          <p className="truncate text-[13px] text-white/55">
                            {album.artist} · {album.year}
                          </p>
                        </div>
                      ))}
                    </div>
                  )}
                </section>
              )}

              {section === 'artists' && (
                <section aria-label="Spotify followed artists">
                  {!spotifyLibrary || spotifyLibrary.artists.length === 0 ? (
                    <div className="rounded-[16px] bg-[#161618] px-6 py-12 text-center text-white/60">
                      No followed artists found on this account.
                    </div>
                  ) : (
                    <div className="grid grid-cols-2 gap-5 sm:grid-cols-3 lg:grid-cols-5">
                      {spotifyLibrary.artists.map((artist) => (
                        <div
                          key={artist.id}
                          className="flex flex-col items-center text-center"
                        >
                          <Artwork
                            artwork={{
                              src: artist.artworkUrl,
                              alt: artist.name,
                              gradient: 'linear-gradient(135deg, #1ed760 0%, #1a1a1a 100%)',
                              monogram: artist.name.slice(0, 2).toUpperCase(),
                            }}
                            className="aspect-square w-full max-w-[168px]"
                            roundedClass="rounded-full"
                          />
                          <p className="mt-2.5 truncate text-[14px] font-semibold text-white">
                            {artist.name}
                          </p>
                          <p className="truncate text-[12px] text-white/55">
                            {artist.genre}
                          </p>
                        </div>
                      ))}
                    </div>
                  )}
                </section>
              )}
            </>
          )}
        </>
      )}

      {/* ===== LOCAL APP LIBRARY ===== */}
      {!showSpotify && (
        <>
          {section === 'playlists' && (
            <section aria-label="Your playlists">
              {library.customPlaylists.length === 0 ? (
                <div className="rounded-[16px] bg-[#161618] px-6 py-12 text-center">
                  <p className="text-[17px] font-semibold text-white">No playlists yet</p>
                  <p className="mt-1 text-[14px] text-white/55">
                    Create a custom playlist to organize your favorite tracks.
                  </p>
                  <button
                    type="button"
                    onClick={onOpenCreatePlaylist}
                    className="mt-5 inline-flex min-h-[42px] items-center gap-2 rounded-[10px] bg-[#1ed760] px-5 text-[14px] font-semibold text-white hover:bg-[#1fdf64]"
                  >
                    <Plus className="h-4 w-4" aria-hidden="true" />
                    <span>Create Playlist</span>
                  </button>
                </div>
              ) : (
                <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
                  <button
                    type="button"
                    onClick={onOpenCreatePlaylist}
                    className="flex aspect-square flex-col items-center justify-center gap-2 rounded-[12px] border border-dashed border-white/20 bg-[#161618] text-white/75 transition-colors hover:border-[#1ed760]/60 hover:text-white"
                  >
                    <Plus className="h-8 w-8 text-[#1ed760]" aria-hidden="true" />
                    <span className="text-[14px] font-semibold">New Playlist</span>
                  </button>

                  {library.customPlaylists.map((pl) => (
                    <div key={pl.id} className="group flex flex-col">
                      <div className="relative">
                        <button
                          type="button"
                          onClick={() => onOpenCollection({ kind: 'playlist', id: pl.id })}
                          className="block w-full text-left"
                        >
                          <Artwork
                            artwork={pl.artwork}
                            className="aspect-square w-full transition-transform duration-300 group-hover:scale-[1.02]"
                            roundedClass="rounded-[12px]"
                          />
                        </button>
                        <button
                          type="button"
                          onClick={() => onDeletePlaylist(pl.id)}
                          aria-label={`Delete playlist ${pl.title}`}
                          className="absolute top-2.5 right-2.5 flex h-9 w-9 items-center justify-center rounded-full bg-black/55 text-white/75 opacity-0 backdrop-blur-md transition-opacity hover:bg-[#1ed760] hover:text-white group-hover:opacity-100 focus:opacity-100"
                        >
                          <Trash2 className="h-4 w-4" aria-hidden="true" />
                        </button>
                      </div>
                      <p className="mt-2 truncate text-[14px] font-semibold text-white">
                        {pl.title}
                      </p>
                      <p className="truncate text-[13px] text-white/55">
                        {pl.trackIds.length} {pl.trackIds.length === 1 ? 'song' : 'songs'}
                      </p>
                    </div>
                  ))}
                </div>
              )}
            </section>
          )}

          {section === 'songs' && (
            <section aria-label="Saved songs" className="space-y-8">
              {localTracks.length > 0 && (
                <div>
                  <h2 className="mb-2.5 text-[18px] font-bold text-white">
                    Imported Local Audio
                  </h2>
                  <div className="border-t border-white/10">
                    {localTracks.map((track) => {
                      const active = track.id === currentTrackId;
                      return (
                        <button
                          key={track.id}
                          type="button"
                          onClick={() => onPlayLocalTrack(track)}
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
                                active ? 'text-[#1ed760]' : 'text-white'
                              }`}
                            >
                              {track.title}
                            </p>
                            <p className="truncate text-[13px] text-white/55">
                              {track.qualityLabel || 'Local File'} · {track.artist}
                            </p>
                          </div>
                          <span className="text-[12px] text-white/45 tabular-nums">
                            {track.duration > 0 ? formatTime(track.duration) : 'Local'}
                          </span>
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}

              <div>
              {likedTracks.length === 0 ? (
                <div className="rounded-[16px] bg-[#161618] px-6 py-12 text-center">
                  <p className="text-[17px] font-semibold text-white">Your song library is empty</p>
                  <p className="mt-1 text-[14px] text-white/55">
                    Tap the heart icon on any song or use Import Audio to add MP3, M4A, WAV, or FLAC files.
                  </p>
                </div>
              ) : (
                <>
                  <div className="border-t border-white/10">
                    {likedTracks.map((track) => {
                      const active = track.id === currentTrackId;
                      return (
                        <div
                          key={track.id}
                          className="flex min-h-[64px] items-center gap-3 border-b border-white/10 py-2 transition-colors hover:bg-white/5"
                        >
                          <button
                            type="button"
                            onClick={() =>
                              onPlayTrack(
                                track.id,
                                likedTracks.map((t) => t.id)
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
                                  active ? 'text-[#1ed760]' : 'text-white'
                                }`}
                              >
                                {track.title}
                              </p>
                              <p className="truncate text-[13px] text-white/55">
                                {track.artist} · {track.albumTitle}
                              </p>
                            </div>
                          </button>

                          <span className="hidden text-[12px] text-white/45 tabular-nums sm:inline">
                            {formatTime(track.duration)}
                          </span>

                          <button
                            type="button"
                            onClick={() => onOpenAddToPlaylist(track.id)}
                            aria-label={`Add ${track.title} to playlist`}
                            className="flex h-10 w-10 items-center justify-center rounded-full text-white/60 hover:bg-white/10 hover:text-white"
                          >
                            <ListPlus className="h-[18px] w-[18px]" aria-hidden="true" />
                          </button>
                          <button
                            type="button"
                            onClick={() => onToggleLike(track.id)}
                            aria-label={`Remove ${track.title} from Library`}
                            className="flex h-10 w-10 items-center justify-center rounded-full text-[#1ed760] hover:bg-white/10"
                          >
                            <Heart className="h-[18px] w-[18px] fill-current" aria-hidden="true" />
                          </button>
                        </div>
                      );
                    })}
                  </div>
                  <div className="mt-6">
                    <button
                      type="button"
                      onClick={() =>
                        onPlayTrack(
                          likedTracks[0].id,
                          likedTracks.map((t) => t.id)
                        )
                      }
                      className="inline-flex min-h-[44px] items-center gap-2 rounded-[12px] bg-white/12 px-5 text-[14px] font-semibold text-[#FF4F6B] hover:bg-white/18"
                    >
                      <Play className="h-4 w-4 fill-current" aria-hidden="true" />
                      <span>Play All Saved Songs</span>
                    </button>
                  </div>
                </>
              )}
              </div>
            </section>
          )}

          {section === 'albums' && (
            <section aria-label="Albums" className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
              {ALBUMS.map((album) => (
                <button
                  key={album.id}
                  type="button"
                  onClick={() => onOpenCollection({ kind: 'album', id: album.id })}
                  className="group flex flex-col text-left"
                >
                  <Artwork
                    artwork={album.artwork}
                    className="aspect-square w-full transition-transform duration-300 group-hover:scale-[1.03]"
                    roundedClass="rounded-[12px]"
                  />
                  <p className="mt-2 truncate text-[14px] font-semibold text-white">
                    {album.title}
                  </p>
                  <p className="truncate text-[13px] text-white/55">{album.artist}</p>
                </button>
              ))}
            </section>
          )}

          {section === 'artists' && (
            <section aria-label="Artists" className="grid grid-cols-2 gap-5 sm:grid-cols-3 lg:grid-cols-5">
              {ARTISTS.map((artist) => (
                <button
                  key={artist.id}
                  type="button"
                  onClick={() => onOpenCollection({ kind: 'artist', id: artist.id })}
                  className="group flex flex-col items-center text-center"
                >
                  <Artwork
                    artwork={artist.artwork}
                    className="aspect-square w-full max-w-[168px] transition-transform duration-300 group-hover:scale-[1.03]"
                    roundedClass="rounded-full"
                  />
                  <p className="mt-2.5 truncate text-[14px] font-semibold text-white">
                    {artist.name}
                  </p>
                  <p className="truncate text-[12px] text-white/55">{artist.genre}</p>
                </button>
              ))}
            </section>
          )}
        </>
      )}
    </div>
  );
}
