import { useEffect } from 'react';
import { SlidersHorizontal, X } from 'lucide-react';
import type { SpotuiAudioSettings, StreamQualityTier } from '../types/music';
import { CROSSFADE_MAX_MS, CROSSFADE_MIN_MS } from '../utils/spotuiEngine';

interface AudioSettingsModalProps {
  open: boolean;
  settings: SpotuiAudioSettings;
  onUpdate: (patch: Partial<SpotuiAudioSettings>) => void;
  onClose: () => void;
}

const QUALITY_OPTIONS: { id: StreamQualityTier; label: string; detail: string }[] = [
  { id: 'normal', label: 'Normal', detail: 'Balanced data usage' },
  { id: 'high', label: 'High', detail: 'Best compressed audio' },
  { id: 'lossless', label: 'Lossless', detail: 'Hi-res / FLAC when available' },
];

export function AudioSettingsModal({
  open,
  settings,
  onUpdate,
  onClose,
}: AudioSettingsModalProps) {
  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open, onClose]);

  if (!open) return null;

  const crossfadeSec = Math.round(settings.crossfadeMs / 1000);
  const crossfadePct =
    ((settings.crossfadeMs - CROSSFADE_MIN_MS) / (CROSSFADE_MAX_MS - CROSSFADE_MIN_MS)) * 100;

  return (
    <div
      className="fixed inset-0 z-[70] flex items-end justify-center bg-black/72 p-4 backdrop-blur-sm sm:items-center"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Audio & Crossfade Settings"
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-[440px] rounded-[22px] border border-white/12 bg-[#1c1c1e] p-5 shadow-2xl"
      >
        <div className="mb-5 flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            <SlidersHorizontal className="h-5 w-5 text-[#FA2D48]" aria-hidden="true" />
            <h2 className="text-[20px] font-bold tracking-tight text-white">
              Playback Engine
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close playback settings"
            className="flex h-9 w-9 items-center justify-center rounded-full bg-white/10 text-white/80 hover:bg-white/20 hover:text-white"
          >
            <X className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>

        <div className="space-y-5">
          {/* Crossfade Duration (Spotui SettingsPref.kt: 0s..12s) */}
          <section className="rounded-[16px] bg-black/35 p-4">
            <div className="mb-2 flex items-center justify-between">
              <div>
                <p className="text-[15px] font-semibold text-white">Crossfade</p>
                <p className="text-[12px] text-white/55">
                  Equal-power blend between tracks
                </p>
              </div>
              <span className="text-[15px] font-semibold text-[#FA2D48] tabular-nums">
                {crossfadeSec === 0 ? 'Off' : `${crossfadeSec}s`}
              </span>
            </div>
            <input
              type="range"
              min={CROSSFADE_MIN_MS}
              max={CROSSFADE_MAX_MS}
              step={1000}
              value={settings.crossfadeMs}
              onChange={(e) => onUpdate({ crossfadeMs: Number(e.target.value) })}
              aria-label="Crossfade duration"
              className="am-slider mt-2"
              style={
                {
                  '--slider-pct': `${crossfadePct}%`,
                  '--slider-fill': '#FA2D48',
                } as React.CSSProperties
              }
            />
            <div className="mt-1.5 flex justify-between text-[11px] text-white/40 tabular-nums">
              <span>Off</span>
              <span>6s</span>
              <span>12s</span>
            </div>
          </section>

          {/* DJ Crossfade Filter Toggle (Spotui CrossfadeFilterAudioProcessor.kt) */}
          <div className="flex items-center justify-between gap-4 rounded-[16px] bg-black/35 p-4">
            <div>
              <p className="text-[15px] font-semibold text-white">
                DJ Filter Crossfade
              </p>
              <p className="text-[12px] text-white/55">
                Low-pass / high-pass Butterworth sweep during transitions
              </p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={settings.djCrossfade}
              onClick={() => onUpdate({ djCrossfade: !settings.djCrossfade })}
              className={`relative h-7 w-12 shrink-0 rounded-full transition-colors ${
                settings.djCrossfade ? 'bg-[#FA2D48]' : 'bg-white/20'
              }`}
            >
              <span
                className={`absolute top-0.5 left-0.5 h-6 w-6 rounded-full bg-white shadow transition-transform ${
                  settings.djCrossfade ? 'translate-x-5' : 'translate-x-0'
                }`}
              />
            </button>
          </div>

          {/* Audio Quality Preference (Spotui StreamQuality) */}
          <section className="rounded-[16px] bg-black/35 p-4">
            <p className="mb-2.5 text-[15px] font-semibold text-white">
              Audio Quality
            </p>
            <div className="grid grid-cols-3 gap-1.5 rounded-[10px] bg-white/8 p-1">
              {QUALITY_OPTIONS.map((opt) => {
                const active = settings.streamQuality === opt.id;
                return (
                  <button
                    key={opt.id}
                    type="button"
                    onClick={() => onUpdate({ streamQuality: opt.id })}
                    className={`min-h-[34px] rounded-[8px] px-2 text-[13px] font-semibold transition-colors ${
                      active
                        ? 'bg-[#FA2D48] text-white'
                        : 'text-white/65 hover:text-white'
                    }`}
                  >
                    {opt.label}
                  </button>
                );
              })}
            </div>
            <p className="mt-2 text-[12px] text-white/50">
              {QUALITY_OPTIONS.find((q) => q.id === settings.streamQuality)?.detail}
            </p>
          </section>

          {/* Auto-resolve Preview & High-Res Cover Art */}
          <div className="flex items-center justify-between gap-4 rounded-[16px] bg-black/35 p-4">
            <div>
              <p className="text-[15px] font-semibold text-white">
                Auto-Resolve Previews & Covers
              </p>
              <p className="text-[12px] text-white/55">
                Match missing Spotify web clips with high-res catalog previews
              </p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={settings.autoResolvePreviews}
              onClick={() =>
                onUpdate({ autoResolvePreviews: !settings.autoResolvePreviews })
              }
              className={`relative h-7 w-12 shrink-0 rounded-full transition-colors ${
                settings.autoResolvePreviews ? 'bg-[#FA2D48]' : 'bg-white/20'
              }`}
            >
              <span
                className={`absolute top-0.5 left-0.5 h-6 w-6 rounded-full bg-white shadow transition-transform ${
                  settings.autoResolvePreviews ? 'translate-x-5' : 'translate-x-0'
                }`}
              />
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
