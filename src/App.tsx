/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import { useEffect, useRef, useState } from 'react';
import { AlbumDetailModal } from './components/AlbumDetailModal';
import { AudioSettingsModal } from './components/AudioSettingsModal';
import { MiniPlayer } from './components/MiniPlayer';
import { NowPlayingSheet } from './components/NowPlayingSheet';
import { PlaylistModal } from './components/PlaylistModal';
import { SpotifyAccountModal } from './components/SpotifyAccountModal';
import { SpotifyPlaylistModal } from './components/SpotifyPlaylistModal';
import { DesktopSidebar, MobileBottomTabs } from './components/TabNavigation';
import { BrowseView } from './components/views/BrowseView';
import { LibraryView } from './components/views/LibraryView';
import { ListenNowView } from './components/views/ListenNowView';
import { RadioView } from './components/views/RadioView';
import { SearchView } from './components/views/SearchView';
import { useAudioPlayer } from './hooks/useAudioPlayer';
import { useLibrary } from './hooks/useLibrary';
import {
  useSpotifyAccount,
  type SpotifyPlaylistItem,
  type SpotifyTrackItem,
} from './hooks/useSpotifyAccount';
import type { CollectionTarget, TabId, Track } from './types/music';

function spotifyToTrack(item: SpotifyTrackItem): Track {
  return {
    id: `spotify-${item.id}`,
    title: item.title,
    artist: item.artist,
    albumId: item.albumId || `sp-album-${item.id}`,
    albumTitle: item.albumTitle,
    duration: item.previewUrl ? 30 : item.duration,
    genre: 'Spotify',
    year: item.year,
    artwork: {
      src: item.artworkUrl,
      alt: `${item.title} cover art`,
      gradient: 'linear-gradient(145deg, #1ed760 0%, #3A1C71 58%, #09090b 100%)',
      monogram: item.title.slice(0, 2).toUpperCase(),
      accentLabel: 'Spotify',
    },
    lyrics: [],
    accentColor: '#1ed760',
    externalAudioUrl: item.previewUrl,
    sourceLabel: 'Spotify',
    qualityLabel: item.previewUrl ? '30s Web Preview' : 'Resolving preview',
    spotifyUrl: item.spotifyUrl,
  };
}

function detectAudioFormatLabel(fileName: string): { label: string; lossless: boolean } {
  const ext = fileName.split('.').pop()?.toUpperCase() || 'AUDIO';
  if (ext === 'FLAC' || ext === 'WAV' || ext === 'ALAC' || ext === 'AIFF') {
    return { label: `${ext} Lossless`, lossless: true };
  }
  return { label: `${ext} Local`, lossless: false };
}

export default function App() {
  const [activeTab, setActiveTab] = useState<TabId>('listen-now');
  const [nowPlayingOpen, setNowPlayingOpen] = useState(false);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [detailTarget, setDetailTarget] = useState<CollectionTarget | null>(null);
  const [playlistModalOpen, setPlaylistModalOpen] = useState(false);
  const [trackIdForPlaylist, setTrackIdForPlaylist] = useState<string | null>(null);
  const [accountModalOpen, setAccountModalOpen] = useState(false);
  const [activeSpotifyPlaylist, setActiveSpotifyPlaylist] =
    useState<SpotifyPlaylistItem | null>(null);
  const [localTracks, setLocalTracks] = useState<Track[]>([]);
  const createdObjectUrlsRef = useRef<string[]>([]);

  useEffect(() => {
    const urls = createdObjectUrlsRef.current;
    return () => {
      for (const u of urls) {
        URL.revokeObjectURL(u);
      }
    };
  }, []);

  const {
    library,
    toggleLiked,
    markRecentlyPlayed,
    addNewPlaylist,
    removePlaylist,
    addTrackToPlaylist,
    removeTrackFromPlaylist,
  } = useLibrary();

  const spotify = useSpotifyAccount();
  const player = useAudioPlayer(markRecentlyPlayed);

  const handleOpenCreatePlaylist = () => {
    setTrackIdForPlaylist(null);
    setPlaylistModalOpen(true);
  };

  const handleOpenAddToPlaylist = (trackId: string) => {
    setTrackIdForPlaylist(trackId);
    setPlaylistModalOpen(true);
  };

  const handleSelectTab = (tab: TabId) => {
    setDetailTarget(null);
    setActiveSpotifyPlaylist(null);
    setActiveTab(tab);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handlePlaySpotifyTrack = (item: SpotifyTrackItem) => {
    const contextList = (spotify.spotifyLibrary?.tracks ?? []).map(spotifyToTrack);
    void player.playExternalTrack(spotifyToTrack(item), contextList);
  };

  const handleImportLocalFiles = (files: FileList) => {
    const imported: Track[] = [];
    for (const file of Array.from(files)) {
      if (!file.type.startsWith('audio/') && !/\.(mp3|m4a|wav|flac|ogg|aac)$/i.test(file.name)) {
        continue;
      }
      const objectUrl = URL.createObjectURL(file);
      createdObjectUrlsRef.current.push(objectUrl);
      const baseName = file.name.replace(/\.[^.]+$/, '');
      const [maybeArtist, maybeTitle] = baseName.includes(' - ')
        ? baseName.split(' - ', 2)
        : ['Local Library', baseName];
      const fmt = detectAudioFormatLabel(file.name);

      imported.push({
        id: `local-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
        title: maybeTitle.trim() || baseName,
        artist: maybeArtist.trim() || 'Local Library',
        albumId: 'local-files',
        albumTitle: 'Imported Audio',
        duration: 0,
        genre: 'Local',
        year: new Date().getFullYear(),
        lossless: fmt.lossless,
        artwork: {
          alt: `${baseName} cover`,
          gradient: 'linear-gradient(145deg, #1ed760 0%, #2a1026 55%, #0a0a0c 100%)',
          monogram: (maybeTitle.trim() || baseName).slice(0, 2).toUpperCase(),
          accentLabel: fmt.label,
        },
        lyrics: [],
        accentColor: '#1ed760',
        externalAudioUrl: objectUrl,
        sourceLabel: 'Local File',
        qualityLabel: fmt.label,
        isLocalFile: true,
      });
    }

    if (imported.length > 0) {
      player.registerExternalTracks(imported);
      setLocalTracks((prev) => [...imported, ...prev]);
    }
  };

  return (
    <div className="min-h-screen bg-black text-white">
      {/* Desktop persistent left sidebar */}
      <DesktopSidebar
        activeTab={activeTab}
        onSelectTab={handleSelectTab}
        customPlaylists={library.customPlaylists}
        spotifyConnected={spotify.connected}
        spotifyProfile={spotify.profile}
        spotifyPlaylists={spotify.spotifyLibrary?.playlists ?? []}
        onOpenPlaylist={(id) => {
          setActiveSpotifyPlaylist(null);
          setDetailTarget({ kind: 'playlist', id });
        }}
        onOpenSpotifyPlaylist={(pl) => {
          setDetailTarget(null);
          setActiveSpotifyPlaylist(pl);
        }}
        onCreatePlaylist={handleOpenCreatePlaylist}
        onOpenAccount={() => setAccountModalOpen(true)}
      />

      {/* Main scrollable content with safe-area padding */}
      <main
        className="pt-safe min-h-screen pb-[138px] lg:pl-[240px] lg:pb-[96px]"
        style={{
          paddingBottom:
            'max(calc(132px + env(safe-area-inset-bottom, 0px)), 132px)',
        }}
      >
        {activeTab === 'listen-now' && (
          <ListenNowView
            recentlyPlayedIds={library.recentlyPlayedIds}
            currentTrackId={player.currentTrack.id}
            isPlaying={player.isPlaying}
            spotifyConnected={spotify.connected}
            spotifyProfile={spotify.profile}
            onOpenAccount={() => setAccountModalOpen(true)}
            onOpenCollection={setDetailTarget}
            onPlayTrack={player.playTrack}
          />
        )}

        {activeTab === 'browse' && (
          <BrowseView
            currentTrackId={player.currentTrack.id}
            onOpenCollection={setDetailTarget}
            onPlayTrack={player.playTrack}
          />
        )}

        {activeTab === 'radio' && (
          <RadioView
            onOpenCollection={setDetailTarget}
            onPlayQueue={player.playQueue}
          />
        )}

        {activeTab === 'library' && (
          <LibraryView
            library={library}
            localTracks={localTracks}
            currentTrackId={player.currentTrack.id}
            spotifyConnected={spotify.connected}
            spotifySyncing={spotify.syncing}
            spotifyLibrary={spotify.spotifyLibrary}
            onSyncSpotify={() => void spotify.syncLibrary()}
            onOpenAccount={() => setAccountModalOpen(true)}
            onOpenCollection={setDetailTarget}
            onPlayTrack={player.playTrack}
            onPlayLocalTrack={(track) => void player.playExternalTrack(track, localTracks)}
            onImportLocalFiles={handleImportLocalFiles}
            onPlaySpotifyTrack={handlePlaySpotifyTrack}
            onOpenSpotifyPlaylist={(pl) => setActiveSpotifyPlaylist(pl)}
            onToggleLike={(id) => toggleLiked(id)}
            onOpenCreatePlaylist={handleOpenCreatePlaylist}
            onOpenAddToPlaylist={handleOpenAddToPlaylist}
            onDeletePlaylist={removePlaylist}
          />
        )}

        {activeTab === 'search' && (
          <SearchView
            customPlaylists={library.customPlaylists}
            currentTrackId={player.currentTrack.id}
            likedTrackIds={library.likedTrackIds}
            onOpenCollection={setDetailTarget}
            onPlayTrack={player.playTrack}
            onPlayExternalTrack={(track, context) =>
              void player.playExternalTrack(track, context)
            }
            onToggleLike={toggleLiked}
            onOpenAddToPlaylist={handleOpenAddToPlaylist}
          />
        )}
      </main>

      {/* Album / Playlist / Radio / Artist Detail View */}
      <AlbumDetailModal
        target={detailTarget}
        customPlaylists={library.customPlaylists}
        currentTrackId={player.currentTrack.id}
        isPlaying={player.isPlaying}
        likedTrackIds={library.likedTrackIds}
        onClose={() => setDetailTarget(null)}
        onPlayQueue={player.playQueue}
        onTogglePlay={player.togglePlay}
        onToggleLike={toggleLiked}
        onAddToPlaylist={handleOpenAddToPlaylist}
        onRemoveFromCustomPlaylist={removeTrackFromPlaylist}
        onDeleteCustomPlaylist={removePlaylist}
      />

      {/* Synced Spotify Playlist Detail View */}
      <SpotifyPlaylistModal
        playlist={activeSpotifyPlaylist}
        fetchTracks={spotify.fetchPlaylistTracks}
        onClose={() => setActiveSpotifyPlaylist(null)}
        onPlaySpotifyTrack={handlePlaySpotifyTrack}
      />

      {/* Persistent frosted MiniPlayer (floating above bottom tabs on mobile; full bar on desktop) */}
      <MiniPlayer
        track={player.currentTrack}
        isPlaying={player.isPlaying}
        currentTime={player.currentTime}
        duration={player.duration}
        volume={player.volume}
        onTogglePlay={player.togglePlay}
        onNext={player.next}
        onPrev={player.prev}
        onSeek={player.seek}
        onVolumeChange={player.setVolume}
        onToggleMute={player.toggleMute}
        onOpenNowPlaying={() => setNowPlayingOpen(true)}
      />

      {/* Mobile iOS 5-tab frosted bottom navigation */}
      <MobileBottomTabs activeTab={activeTab} onSelectTab={handleSelectTab} />

      {/* Full-screen iOS Now Playing Sheet */}
      <NowPlayingSheet
        open={nowPlayingOpen}
        track={player.currentTrack}
        queueIds={player.queueIds}
        currentIndex={player.currentIndex}
        isPlaying={player.isPlaying}
        isCrossfading={player.isCrossfading}
        resolvingTrack={player.resolvingTrack}
        isLiked={library.likedTrackIds.includes(player.currentTrack.id)}
        currentTime={player.currentTime}
        duration={player.duration}
        volume={player.volume}
        shuffle={player.shuffle}
        repeat={player.repeat}
        selectedOutputId={player.selectedOutputId}
        audioError={player.audioError}
        activeLyrics={player.activeLyrics}
        lyricsLoading={player.lyricsLoading}
        lyricsSourceLabel={player.lyricsSourceLabel}
        lookupTrack={player.lookupTrack}
        onClose={() => setNowPlayingOpen(false)}
        onOpenSettings={() => setSettingsOpen(true)}
        onTogglePlay={player.togglePlay}
        onNext={player.next}
        onPrev={player.prev}
        onSeek={player.seek}
        onVolumeChange={player.setVolume}
        onToggleMute={player.toggleMute}
        onToggleShuffle={player.toggleShuffle}
        onCycleRepeat={player.cycleRepeat}
        onToggleLike={() => toggleLiked(player.currentTrack.id)}
        onOpenAddToPlaylist={handleOpenAddToPlaylist}
        onSelectOutput={player.setSelectedOutputId}
        onPlayQueueIndex={(idx) => player.playQueue(player.queueIds, idx, false)}
        onRemoveQueueIndex={player.removeFromQueue}
      />

      {/* Spotui Playback Engine / DJ Crossfade Settings */}
      <AudioSettingsModal
        open={settingsOpen}
        settings={player.audioSettings}
        onUpdate={player.updateAudioSettings}
        onClose={() => setSettingsOpen(false)}
      />

      {/* Create / Add to Playlist Modal */}
      <PlaylistModal
        open={playlistModalOpen}
        trackIdToAdd={trackIdForPlaylist}
        customPlaylists={library.customPlaylists}
        onClose={() => setPlaylistModalOpen(false)}
        onCreatePlaylist={addNewPlaylist}
        onAddTrackToPlaylist={addTrackToPlaylist}
      />

      {/* Account & Spotify OAuth Sync Modal */}
      <SpotifyAccountModal
        open={accountModalOpen}
        connected={spotify.connected}
        configured={spotify.configured}
        connecting={spotify.connecting}
        syncing={spotify.syncing}
        error={spotify.error}
        callbackUrl={spotify.callbackUrl}
        profile={spotify.profile}
        spotifyLibrary={spotify.spotifyLibrary}
        onClose={() => setAccountModalOpen(false)}
        onConnect={() => void spotify.connect()}
        onLogout={() => void spotify.logout()}
        onSync={() => void spotify.syncLibrary()}
        onOpenSpotifyLibrary={() => {
          setDetailTarget(null);
          setActiveSpotifyPlaylist(null);
          setActiveTab('library');
        }}
      />
    </div>
  );
}
