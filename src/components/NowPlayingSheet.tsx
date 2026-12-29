import { useEffect, useState } from 'react';
import {
  Airplay,
  Check,
  ChevronDown,
  FastForward,
  Headphones,
  Heart,
  ListMusic,
  MessageSquareQuote,
  Pause,
  Play,
  Plus,
  Repeat,
  Repeat1,
  Rewind,
  Shuffle,
  SlidersHorizontal,
  Speaker,
  Trash2,
  Volume1,
  Volume2,
  VolumeX,
} from 'lucide-react';
import { AUDIO_OUTPUT_DEVICES } from '../data/catalog';
import { getTrackSourceBadge } from '../hooks/useAudioPlayer';
import { useCoverPalette } from '../hooks/useCoverPalette';
import type {
  LyricLine,
  NowPlayingViewMode,
  RepeatMode,
  Track,
} from '../types/music';
import { formatTime, getActiveLyricIndex } from '../utils/musicLogic';
import { Artwork } from './Artwork';

interface NowPlayingSheetProps {
  open: boolean;
  track: Track;
  queueIds: string[];
  currentIndex: number;
  isPlaying: boolean;
  isCrossfading?: boolean;
  resolvingTrack?: boolean;
  isLiked: boolean;
  currentTime: number;
  duration: number;
  volume: number;
  shuffle: boolean;
  repeat: RepeatMode;
  selectedOutputId: string;
  audioError: string | null;
  activeLyrics: LyricLine[];
  lyricsLoading: boolean;
  lyricsSourceLabel: string | null;
  lookupTrack: (id: string) => Track | undefined;
  onClose: () => void;
  onOpenSettings: () => void;
  onTogglePlay: () => void;
  onNext: () => void;
  onPrev: () => void;
  onSeek: (time: number) => void;
  onVolumeChange: (val: number) => void;
  onToggleMute: () => void;
  onToggleShuffle: () => void;
  onCycleRepeat: () => void;
  onToggleLike: () => void;
  onOpenAddToPlaylist: (trackId: string) => void;
  onSelectOutput: (id: string) => void;
  onPlayQueueIndex: (index: number) => void;
  onRemoveQueueIndex: (index: number) => void;
}

export function NowPlayingSheet({
  open,
  track,
  queueIds,
  currentIndex,
  isPlaying,
  isCrossfading = false,
  resolvingTrack = false,
  isLiked,
  currentTime,
  duration,
  volume,
  shuffle,
  repeat,
  selectedOutputId,
  audioError,
  activeLyrics,
  lyricsLoading,
  lyricsSourceLabel,
  lookupTrack,
  onClose,
  onOpenSettings,
  onTogglePlay,
  onNext,
  onPrev,
  onSeek,
  onVolumeChange,
  onToggleMute,
  onToggleShuffle,
  onCycleRepeat,
  onToggleLike,
  onOpenAddToPlaylist,
  onSelectOutput,
  onPlayQueueIndex,
  onRemoveQueueIndex,
}: NowPlayingSheetProps) {
  const [viewMode, setViewMode] = useState<NowPlayingViewMode>('controls');
  const [showAirPlay, setShowAirPlay] = useState(false);

  useEffect(() => {
    if (!open) {
      setShowAirPlay(false);
      return;
    }
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        if (showAirPlay) setShowAirPlay(false);
        else onClose();
      }
    };
    window.addEventListener('keydown', onKey);
    document.body.style.overflow = 'hidden';
    return () => {
      window.removeEventListener('keydown', onKey);
      document.body.style.overflow = '';
    };
  }, [open, onClose, showAirPlay]);

  const progressPct = duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;
  const remaining = Math.max(0, duration - currentTime);
  const activeLyricIdx = getActiveLyricIndex(activeLyrics, currentTime);
  const selectedDevice =
    AUDIO_OUTPUT_DEVICES.find((d) => d.id === selectedOutputId) ?? AUDIO_OUTPUT_DEVICES[0];
  const palette = useCoverPalette(
    track.artwork.src,
    track.artwork.gradient,
    track.accentColor
  );
  const badge = getTrackSourceBadge(track);

  return (
    <div
      aria-hidden={!open}
      className={`fixed inset-0 z-50 ${open ? 'pointer-events-auto' : 'pointer-events-none'}`}
    >
      {/* Dimmed backdrop */}
      <div
        onClick={onClose}
        className={`sheet-backdrop absolute inset-0 bg-black/70 ${
          open ? 'opacity-100' : 'opacity-0'
        }`}
      />

      {/* Full-screen iOS Now Playing sheet */}
      <section
        role="dialog"
        aria-modal={open}
        aria-label="Now Playing"
        className={`sheet-panel pt-safe pb-safe absolute inset-0 flex flex-col overflow-hidden bg-[#0a0a0c] ${
          open ? 'translate-y-0 opacity-100' : 'translate-y-full opacity-0'
        }`}
      >
        {/* Dynamic cover-art palette backdrop (Spotui Palette.kt + blurred artwork) */}
        <div
          aria-hidden="true"
          className="pointer-events-none absolute inset-0 scale-125 overflow-hidden transition-[background] duration-700"
          style={{ background: palette.gradient }}
        >
          {track.artwork.src && (
            <img
              src={track.artwork.src}
              alt=""
              referrerPolicy="no-referrer"
              className="h-full w-full scale-110 object-cover opacity-72 blur-[68px] saturate-150"
            />
          )}
          <div
            className="absolute inset-0 transition-[background] duration-700"
            style={{
              background: `radial-gradient(circle at 50% 24%, ${palette.primaryHex}66 0%, transparent 56%), linear-gradient(180deg, rgba(0,0,0,0.32) 0%, rgba(0,0,0,0.5) 52%, rgba(0,0,0,0.84) 100%)`,
            }}
          />
        </div>

        {/* Sheet header / grab handle */}
        <div className="relative z-10 flex shrink-0 flex-col items-center px-5 pt-2.5 pb-2">
          <button
            type="button"
            onClick={onClose}
            aria-label="Dismiss Now Playing"
            className="flex h-7 w-16 items-center justify-center rounded-full"
          >
            <span className="h-[5px] w-10 rounded-full bg-white/40" />
          </button>

          <div className="flex w-full max-w-[960px] items-center justify-between">
            <button
              type="button"
              onClick={onClose}
              aria-label="Close Now Playing"
              className="flex h-10 w-10 items-center justify-center rounded-full text-white/80 transition-colors hover:bg-white/10 hover:text-white"
            >
              <ChevronDown className="h-6 w-6" aria-hidden="true" />
            </button>
            <span className="truncate text-[13px] font-medium text-white/75">
              {viewMode === 'lyrics'
                ? 'Lyrics'
                : viewMode === 'queue'
                ? 'Playing Next'
                : 'Now Playing'}
            </span>
            <div className="flex items-center gap-1">
              <button
                type="button"
                onClick={onOpenSettings}
                aria-label="Playback and crossfade settings"
                className="flex h-10 w-10 items-center justify-center rounded-full text-white/80 transition-colors hover:bg-white/10 hover:text-white"
              >
                <SlidersHorizontal className="h-[18px] w-[18px]" aria-hidden="true" />
              </button>
              <button
                type="button"
                onClick={() => onOpenAddToPlaylist(track.id)}
                aria-label="Add track to playlist"
                className="flex h-10 w-10 items-center justify-center rounded-full text-white/80 transition-colors hover:bg-white/10 hover:text-white"
              >
                <Plus className="h-5 w-5" aria-hidden="true" />
              </button>
            </div>
          </div>
        </div>

        {/* Main body */}
        <div className="relative z-10 mx-auto flex min-h-0 w-full max-w-[960px] flex-1 flex-col justify-between px-6 pb-6 lg:grid lg:grid-cols-2 lg:items-center lg:gap-12 lg:px-10">
          {/* Album Art pane */}
          <div
            className={`flex flex-col items-center justify-center ${
              viewMode !== 'controls' ? 'hidden lg:flex' : 'flex-1'
            }`}
          >
            <div className="w-full max-w-[330px] sm:max-w-[370px] lg:max-w-[400px]">
              <div
                className={`artwork-zoom ${
                  isPlaying
                    ? 'scale-100 shadow-[0_28px_70px_rgba(0,0,0,0.62)]'
                    : 'scale-[0.88] shadow-[0_14px_34px_rgba(0,0,0,0.45)]'
                } rounded-[14px]`}
              >
                <Artwork
                  artwork={track.artwork}
                  className="aspect-square w-full"
                  roundedClass="rounded-[14px]"
                  priority
                />
              </div>
            </div>
          </div>

          {/* Right/Bottom pane: Lyrics, Queue, or Main Controls */}
          <div className="flex min-h-0 flex-1 flex-col justify-end gap-5 lg:h-[600px] lg:justify-between">
            {viewMode === 'lyrics' && (
              <div className="no-scrollbar min-h-0 flex-1 space-y-4 overflow-y-auto py-3">
                {lyricsLoading ? (
                  <p className="text-[16px] font-medium text-white/60">
                    Fetching synced lyrics…
                  </p>
                ) : activeLyrics.length === 0 ? (
                  <p className="text-[18px] font-medium text-white/60">
                    Synced lyrics are not available for this track yet.
                  </p>
                ) : (
                  <>
                    {lyricsSourceLabel && (
                      <p className="text-[11px] font-semibold tracking-wider text-white/45 uppercase">
                        {lyricsSourceLabel}
                      </p>
                    )}
                    {activeLyrics.map((line, idx) => {
                      const active = line.time > 0 ? idx === activeLyricIdx : false;
                      const past = line.time > 0 ? idx < activeLyricIdx : false;
                      return (
                        <button
                          key={`${line.time}-${idx}`}
                          type="button"
                          onClick={() => {
                            if (line.time > 0) onSeek(line.time);
                          }}
                          className={`block w-full text-left text-[22px] font-bold leading-snug tracking-tight transition-all duration-300 sm:text-[26px] ${
                            active
                              ? 'scale-[1.01] text-white opacity-100'
                              : past
                              ? 'text-white/50 hover:text-white/80'
                              : line.time === 0
                              ? 'text-white/82'
                              : 'text-white/38 hover:text-white/75'
                          }`}
                        >
                          {line.text}
                        </button>
                      );
                    })}
                  </>
                )}
              </div>
            )}

            {viewMode === 'queue' && (
              <div className="no-scrollbar min-h-0 flex-1 overflow-y-auto py-2">
                <p className="mb-3 text-[13px] font-semibold text-white/65">
                  Playing Next · {queueIds.length} tracks
                </p>
                <div className="space-y-1">
                  {queueIds.map((id, idx) => {
                    const item = lookupTrack(id);
                    if (!item) return null;
                    const active = idx === currentIndex;
                    return (
                      <div
                        key={`${id}-${idx}`}
                        className={`flex items-center gap-3 rounded-[10px] p-2 transition-colors ${
                          active ? 'bg-white/14' : 'hover:bg-white/8'
                        }`}
                      >
                        <button
                          type="button"
                          onClick={() => onPlayQueueIndex(idx)}
                          className="flex min-w-0 flex-1 items-center gap-3 text-left"
                        >
                          <Artwork
                            artwork={item.artwork}
                            className="h-11 w-11 shrink-0"
                            roundedClass="rounded-[8px]"
                          />
                          <div className="min-w-0 flex-1">
                            <p
                              className={`truncate text-[15px] font-semibold ${
                                active ? 'text-[#FF4F6B]' : 'text-white'
                              }`}
                            >
                              {item.title}
                            </p>
                            <p className="truncate text-[13px] text-white/60">
                              {item.artist}
                            </p>
                          </div>
                        </button>
                        <span className="text-[12px] text-white/45 tabular-nums">
                          {formatTime(item.duration)}
                        </span>
                        {!active && (
                          <button
                            type="button"
                            onClick={() => onRemoveQueueIndex(idx)}
                            aria-label={`Remove ${item.title} from queue`}
                            className="flex h-9 w-9 items-center justify-center rounded-full text-white/50 hover:bg-white/10 hover:text-white"
                          >
                            <Trash2 className="h-4 w-4" aria-hidden="true" />
                          </button>
                        )}
                      </div>
                    );
                  })}
                </div>
              </div>
            )}

            {/* Track Meta + Controls block (always visible on controls mode and pinned below lyrics/queue) */}
            <div className="flex shrink-0 flex-col gap-4">
              {/* Track title + favorite */}
              <div className="flex items-center justify-between gap-4">
                <div className="min-w-0">
                  <h2 className="truncate text-[22px] font-bold tracking-tight text-white sm:text-[24px]">
                    {track.title}
                  </h2>
                  <p className="truncate text-[16px] text-white/70">
                    {track.artist}
                    <span className="mx-2 text-white/40" aria-hidden="true">
                      ·
                    </span>
                    <span className="text-[14px] text-white/55">{track.albumTitle}</span>
                  </p>
                </div>
                <button
                  type="button"
                  onClick={onToggleLike}
                  aria-label={isLiked ? 'Remove from Library' : 'Add to Library'}
                  aria-pressed={isLiked}
                  className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-full transition-colors active:scale-90 ${
                    isLiked
                      ? 'bg-[#1ed760]/22 text-[#FF4F6B]'
                      : 'bg-white/12 text-white/80 hover:bg-white/20 hover:text-white'
                  }`}
                >
                  <Heart
                    className={`h-5 w-5 ${isLiked ? 'fill-current' : ''}`}
                    aria-hidden="true"
                  />
                </button>
              </div>

              {audioError && (
                <p role="alert" className="text-[13px] font-medium text-[#FF9FB0]">
                  {audioError}
                </p>
              )}

              {/* Seek bar */}
              <div className="flex flex-col gap-1">
                <input
                  type="range"
                  min={0}
                  max={duration || 1}
                  step={0.1}
                  value={currentTime}
                  onChange={(e) => onSeek(Number(e.target.value))}
                  aria-label="Playback progress"
                  className="am-slider"
                  style={{ '--slider-pct': `${progressPct}%` } as React.CSSProperties}
                />
                <div className="flex items-center justify-between text-[12px] font-medium text-white/60 tabular-nums">
                  <span>{formatTime(currentTime)}</span>
                  <span className="max-w-[200px] truncate text-[11px] text-white/55">
                    {resolvingTrack
                      ? 'Resolving preview…'
                      : isCrossfading
                      ? 'Crossfading · DJ Filter'
                      : `${badge.source} · ${badge.quality}`}
                  </span>
                  <span>-{formatTime(remaining)}</span>
                </div>
              </div>

              {/* Transport row */}
              <div className="flex items-center justify-between px-1 py-1">
                <button
                  type="button"
                  onClick={onToggleShuffle}
                  aria-label={shuffle ? 'Disable shuffle' : 'Enable shuffle'}
                  aria-pressed={shuffle}
                  className={`flex h-11 w-11 items-center justify-center rounded-full transition-colors ${
                    shuffle
                      ? 'bg-white/18 text-[#FF4F6B]'
                      : 'text-white/65 hover:bg-white/10 hover:text-white'
                  }`}
                >
                  <Shuffle className="h-[19px] w-[19px]" aria-hidden="true" />
                </button>

                <button
                  type="button"
                  onClick={onPrev}
                  aria-label="Previous track"
                  className="flex h-14 w-14 items-center justify-center rounded-full text-white transition-transform hover:bg-white/10 active:scale-90"
                >
                  <Rewind className="h-8 w-8 fill-current" aria-hidden="true" />
                </button>

                <button
                  type="button"
                  onClick={onTogglePlay}
                  aria-label={isPlaying ? 'Pause' : 'Play'}
                  className="flex h-[70px] w-[70px] items-center justify-center rounded-full bg-white text-black shadow-[0_10px_28px_rgba(0,0,0,0.45)] transition-transform hover:scale-105 active:scale-92"
                >
                  {isPlaying ? (
                    <Pause className="h-8 w-8 fill-current" aria-hidden="true" />
                  ) : (
                    <Play className="h-8 w-8 translate-x-[2px] fill-current" aria-hidden="true" />
                  )}
                </button>

                <button
                  type="button"
                  onClick={onNext}
                  aria-label="Next track"
                  className="flex h-14 w-14 items-center justify-center rounded-full text-white transition-transform hover:bg-white/10 active:scale-90"
                >
                  <FastForward className="h-8 w-8 fill-current" aria-hidden="true" />
                </button>

                <button
                  type="button"
                  onClick={onCycleRepeat}
                  aria-label={`Repeat mode: ${repeat}`}
                  className={`flex h-11 w-11 items-center justify-center rounded-full transition-colors ${
                    repeat !== 'off'
                      ? 'bg-white/18 text-[#FF4F6B]'
                      : 'text-white/65 hover:bg-white/10 hover:text-white'
                  }`}
                >
                  {repeat === 'one' ? (
                    <Repeat1 className="h-[19px] w-[19px]" aria-hidden="true" />
                  ) : (
                    <Repeat className="h-[19px] w-[19px]" aria-hidden="true" />
                  )}
                </button>
              </div>

              {/* Volume row */}
              <div className="flex items-center gap-3">
                <button
                  type="button"
                  onClick={onToggleMute}
                  aria-label={volume <= 0.01 ? 'Unmute volume' : 'Mute volume'}
                  className="flex h-8 w-8 shrink-0 items-center justify-center text-white/65 hover:text-white"
                >
                  {volume <= 0.01 ? (
                    <VolumeX className="h-4 w-4" aria-hidden="true" />
                  ) : (
                    <Volume1 className="h-4 w-4" aria-hidden="true" />
                  )}
                </button>
                <input
                  type="range"
                  min={0}
                  max={1}
                  step={0.01}
                  value={volume}
                  onChange={(e) => onVolumeChange(Number(e.target.value))}
                  aria-label="Master volume"
                  className="am-slider"
                  style={
                    { '--slider-pct': `${Math.round(volume * 100)}%` } as React.CSSProperties
                  }
                />
                <Volume2 className="h-4 w-4 shrink-0 text-white/65" aria-hidden="true" />
              </div>

              {/* Bottom action icons: Lyrics / AirPlay / Queue */}
              <div className="flex items-center justify-around pt-1">
                <button
                  type="button"
                  onClick={() => setViewMode((m) => (m === 'lyrics' ? 'controls' : 'lyrics'))}
                  aria-label="Toggle lyrics"
                  aria-pressed={viewMode === 'lyrics'}
                  className={`flex h-11 min-w-[44px] items-center justify-center gap-2 rounded-[10px] px-3 text-[13px] font-medium transition-colors ${
                    viewMode === 'lyrics'
                      ? 'bg-white/22 text-white'
                      : 'text-white/70 hover:bg-white/10 hover:text-white'
                  }`}
                >
                  <MessageSquareQuote className="h-5 w-5" aria-hidden="true" />
                  <span className="hidden sm:inline">Lyrics</span>
                </button>

                <button
                  type="button"
                  onClick={() => setShowAirPlay((s) => !s)}
                  aria-label={`AirPlay output: ${selectedDevice.name}`}
                  aria-expanded={showAirPlay}
                  className={`flex h-11 min-w-[44px] items-center justify-center gap-2 rounded-[10px] px-3 text-[13px] font-medium transition-colors ${
                    showAirPlay || selectedOutputId !== 'device'
                      ? 'bg-white/22 text-[#FF4F6B]'
                      : 'text-white/70 hover:bg-white/10 hover:text-white'
                  }`}
                >
                  <Airplay className="h-5 w-5" aria-hidden="true" />
                  <span className="hidden sm:inline">{selectedDevice.name}</span>
                </button>

                <button
                  type="button"
                  onClick={() => setViewMode((m) => (m === 'queue' ? 'controls' : 'queue'))}
                  aria-label="Toggle up next queue"
                  aria-pressed={viewMode === 'queue'}
                  className={`flex h-11 min-w-[44px] items-center justify-center gap-2 rounded-[10px] px-3 text-[13px] font-medium transition-colors ${
                    viewMode === 'queue'
                      ? 'bg-white/22 text-white'
                      : 'text-white/70 hover:bg-white/10 hover:text-white'
                  }`}
                >
                  <ListMusic className="h-5 w-5" aria-hidden="true" />
                  <span className="hidden sm:inline">Queue</span>
                </button>
              </div>
            </div>
          </div>
        </div>

        {/* AirPlay Output Picker Drawer */}
        {showAirPlay && (
          <div
            className="absolute inset-0 z-20 flex items-end justify-center bg-black/45 p-4 sm:items-center"
            onClick={() => setShowAirPlay(false)}
          >
            <div
              onClick={(e) => e.stopPropagation()}
              role="menu"
              aria-label="Audio output devices"
              className="frosted-card w-full max-w-[360px] rounded-[20px] border border-white/12 p-4 shadow-2xl"
            >
              <p className="mb-3 px-2 text-[14px] font-semibold text-white">
                AirPlay Audio Output
              </p>
              <div className="space-y-1">
                {AUDIO_OUTPUT_DEVICES.map((device) => {
                  const selected = device.id === selectedOutputId;
                  return (
                    <button
                      key={device.id}
                      type="button"
                      role="menuitemradio"
                      aria-checked={selected}
                      onClick={() => {
                        onSelectOutput(device.id);
                        setShowAirPlay(false);
                      }}
                      className={`flex min-h-[52px] w-full items-center gap-3 rounded-[12px] px-3 text-left transition-colors ${
                        selected ? 'bg-white/14 text-white' : 'text-white/80 hover:bg-white/8'
                      }`}
                    >
                      {device.kind === 'headphones' ? (
                        <Headphones className="h-5 w-5 shrink-0 text-white/75" aria-hidden="true" />
                      ) : (
                        <Speaker className="h-5 w-5 shrink-0 text-white/75" aria-hidden="true" />
                      )}
                      <div className="min-w-0 flex-1">
                        <p className="truncate text-[14px] font-semibold">{device.name}</p>
                        <p className="truncate text-[12px] text-white/55">{device.detail}</p>
                      </div>
                      {selected && (
                        <Check className="h-4 w-4 shrink-0 text-[#1ed760]" aria-hidden="true" />
                      )}
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        )}
      </section>
    </div>
  );
}
