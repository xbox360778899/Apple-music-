import {
  FastForward,
  Pause,
  Play,
  Rewind,
  Volume2,
  VolumeX,
} from 'lucide-react';
import type { Track } from '../types/music';
import { formatTime } from '../utils/musicLogic';
import { Artwork } from './Artwork';

interface MiniPlayerProps {
  track: Track;
  isPlaying: boolean;
  currentTime: number;
  duration: number;
  volume: number;
  onTogglePlay: () => void;
  onNext: () => void;
  onPrev: () => void;
  onSeek: (time: number) => void;
  onVolumeChange: (val: number) => void;
  onToggleMute: () => void;
  onOpenNowPlaying: () => void;
}

/**
 * Persistent frosted-glass player:
 * - Mobile/tablet: authentic iOS floating mini-player right above the 5-tab bar.
 * - Desktop: full-width bottom bar spanning the content area with scrubber & volume.
 */
export function MiniPlayer({
  track,
  isPlaying,
  currentTime,
  duration,
  volume,
  onTogglePlay,
  onNext,
  onPrev,
  onSeek,
  onVolumeChange,
  onToggleMute,
  onOpenNowPlaying,
}: MiniPlayerProps) {
  const progressPct = duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;

  return (
    <>
      {/* Mobile / Tablet persistent floating mini-player above the tab bar */}
      <div
        className="fixed inset-x-0 z-40 px-2.5 lg:hidden"
        style={{ bottom: 'calc(56px + env(safe-area-inset-bottom, 0px) + 8px)' }}
      >
        <div className="frosted-bar relative flex h-[56px] items-center gap-2.5 overflow-hidden rounded-[14px] border border-white/12 px-2.5 shadow-[0_10px_30px_rgba(0,0,0,0.55)]">
          {/* Thin edge progress hairline */}
          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-x-3 bottom-0 h-[2px] overflow-hidden rounded-full bg-white/12"
          >
            <div
              className="h-full rounded-full bg-[#FA2D48] transition-transform duration-200 ease-linear origin-left"
              style={{ transform: `scaleX(${progressPct / 100})` }}
            />
          </div>

          <button
            type="button"
            onClick={onOpenNowPlaying}
            aria-label={`Open Now Playing for ${track.title} by ${track.artist}`}
            className="flex min-w-0 flex-1 items-center gap-3 py-1 text-left"
          >
            <Artwork
              artwork={track.artwork}
              className="h-10 w-10 shrink-0"
              roundedClass="rounded-[8px]"
            />
            <div className="min-w-0 flex-1">
              <p className="truncate text-[14px] font-semibold leading-tight text-white">
                {track.title}
              </p>
              <p className="truncate text-[12px] leading-tight text-white/60">
                {track.artist}
              </p>
            </div>
          </button>

          <div className="flex shrink-0 items-center">
            <button
              type="button"
              onClick={onTogglePlay}
              aria-label={isPlaying ? 'Pause' : 'Play'}
              className="flex h-11 w-11 items-center justify-center rounded-full text-white transition-transform active:scale-90"
            >
              {isPlaying ? (
                <Pause className="h-[22px] w-[22px] fill-current" aria-hidden="true" />
              ) : (
                <Play className="h-[22px] w-[22px] translate-x-[1px] fill-current" aria-hidden="true" />
              )}
            </button>
            <button
              type="button"
              onClick={onNext}
              aria-label="Next track"
              className="flex h-11 w-11 items-center justify-center rounded-full text-white/90 transition-transform active:scale-90"
            >
              <FastForward className="h-[22px] w-[22px] fill-current" aria-hidden="true" />
            </button>
          </div>
        </div>
      </div>

      {/* Desktop full-width frosted bottom player bar */}
      <div className="frosted-bar fixed inset-x-0 bottom-0 z-40 hidden h-[80px] items-center justify-between gap-6 border-t border-white/10 px-6 lg:flex">
        {/* Left: Track info */}
        <button
          type="button"
          onClick={onOpenNowPlaying}
          aria-label={`Open Now Playing for ${track.title}`}
          className="flex w-[260px] shrink-0 items-center gap-3 rounded-[10px] p-1 text-left transition-colors hover:bg-white/6"
        >
          <Artwork
            artwork={track.artwork}
            className="h-12 w-12 shrink-0"
            roundedClass="rounded-[8px]"
          />
          <div className="min-w-0 flex-1">
            <p className="truncate text-[14px] font-semibold text-white">
              {track.title}
            </p>
            <p className="truncate text-[12px] text-white/60">
              {track.artist} · {track.albumTitle}
            </p>
          </div>
        </button>

        {/* Center: Transport + seek bar */}
        <div className="flex max-w-[560px] flex-1 flex-col items-center gap-1">
          <div className="flex items-center gap-4">
            <button
              type="button"
              onClick={onPrev}
              aria-label="Previous track"
              className="flex h-9 w-9 items-center justify-center rounded-full text-white/80 transition-colors hover:bg-white/10 hover:text-white active:scale-95"
            >
              <Rewind className="h-[18px] w-[18px] fill-current" aria-hidden="true" />
            </button>
            <button
              type="button"
              onClick={onTogglePlay}
              aria-label={isPlaying ? 'Pause' : 'Play'}
              className="flex h-10 w-10 items-center justify-center rounded-full bg-white text-black transition-transform hover:scale-105 active:scale-95"
            >
              {isPlaying ? (
                <Pause className="h-[18px] w-[18px] fill-current" aria-hidden="true" />
              ) : (
                <Play className="h-[18px] w-[18px] translate-x-[1px] fill-current" aria-hidden="true" />
              )}
            </button>
            <button
              type="button"
              onClick={onNext}
              aria-label="Next track"
              className="flex h-9 w-9 items-center justify-center rounded-full text-white/80 transition-colors hover:bg-white/10 hover:text-white active:scale-95"
            >
              <FastForward className="h-[18px] w-[18px] fill-current" aria-hidden="true" />
            </button>
          </div>

          <div className="flex w-full items-center gap-2.5 text-[11px] text-white/55 tabular-nums">
            <span className="w-8 text-right">{formatTime(currentTime)}</span>
            <input
              type="range"
              min={0}
              max={duration || 1}
              step={0.1}
              value={currentTime}
              onChange={(e) => onSeek(Number(e.target.value))}
              aria-label="Seek track progress"
              className="am-slider h-4"
              style={
                {
                  '--slider-pct': `${progressPct}%`,
                  '--slider-fill': '#FA2D48',
                } as React.CSSProperties
              }
            />
            <span className="w-8">{formatTime(duration)}</span>
          </div>
        </div>

        {/* Right: Volume + Expand */}
        <div className="flex w-[220px] shrink-0 items-center justify-end gap-2">
          <button
            type="button"
            onClick={onToggleMute}
            aria-label={volume <= 0.01 ? 'Unmute' : 'Mute'}
            className="flex h-9 w-9 items-center justify-center rounded-full text-white/70 transition-colors hover:bg-white/10 hover:text-white"
          >
            {volume <= 0.01 ? (
              <VolumeX className="h-[18px] w-[18px]" aria-hidden="true" />
            ) : (
              <Volume2 className="h-[18px] w-[18px]" aria-hidden="true" />
            )}
          </button>
          <input
            type="range"
            min={0}
            max={1}
            step={0.01}
            value={volume}
            onChange={(e) => onVolumeChange(Number(e.target.value))}
            aria-label="Volume"
            className="am-slider w-24"
            style={
              {
                '--slider-pct': `${Math.round(volume * 100)}%`,
                '--slider-fill': 'rgba(255,255,255,0.9)',
              } as React.CSSProperties
            }
          />
          <button
            type="button"
            onClick={onOpenNowPlaying}
            className="ml-1 rounded-[8px] px-2.5 py-1.5 text-[12px] font-medium text-[#FA2D48] whitespace-nowrap transition-colors hover:bg-white/8"
          >
            Full Player
          </button>
        </div>
      </div>
    </>
  );
}
