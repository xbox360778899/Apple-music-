import { useEffect, useState } from 'react';
import { Disc3 } from 'lucide-react';
import type { ArtworkSpec } from '../types/music';

interface ArtworkProps {
  artwork: ArtworkSpec;
  className?: string;
  roundedClass?: string;
  showShadow?: boolean;
  priority?: boolean;
}

/**
 * Squircle album artwork component with borderless crop support and graceful
 * typographic gradient fallback so no image slot ever renders broken.
 */
export function Artwork({
  artwork,
  className = 'aspect-square w-full',
  roundedClass = 'rounded-[12px]',
  showShadow = false,
  priority = false,
}: ArtworkProps) {
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    setFailed(false);
  }, [artwork.src]);

  const showImage = Boolean(artwork.src) && !failed;

  return (
    <div
      className={`relative overflow-hidden select-none bg-[#1c1c1e] ${roundedClass} ${
        showShadow ? 'shadow-[0_14px_34px_rgba(0,0,0,0.55)]' : ''
      } ${className}`}
      style={!showImage ? { background: artwork.gradient } : undefined}
    >
      {showImage ? (
        <img
          src={artwork.src}
          alt={artwork.alt}
          referrerPolicy="no-referrer"
          loading={priority ? 'eager' : 'lazy'}
          onError={() => setFailed(true)}
          className={`h-full w-full object-cover ${artwork.imgClassName ?? ''}`}
        />
      ) : (
        <div
          className="relative flex h-full w-full flex-col justify-between p-4 text-white"
          style={{ background: artwork.gradient }}
          role="img"
          aria-label={artwork.alt}
        >
          {/* Subtle decorative radial highlight for editorial cover depth */}
          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-0 opacity-30"
            style={{
              background:
                'radial-gradient(circle at 22% 18%, rgba(255,255,255,0.45) 0%, transparent 52%)',
            }}
          />
          <div className="relative flex items-center justify-between text-[11px] font-medium text-white/80">
            <span className="truncate">{artwork.accentLabel ?? 'Spotui'}</span>
            <Disc3 className="h-4 w-4 shrink-0 text-white/70" aria-hidden="true" />
          </div>
          <div className="relative flex items-end justify-between">
            <span className="text-3xl font-bold tracking-tight leading-none text-white sm:text-4xl">
              {artwork.monogram ?? '♪'}
            </span>
            <svg
              aria-hidden="true"
              viewBox="0 0 48 16"
              className="h-4 w-12 text-white/55"
              fill="none"
            >
              <rect x="2" y="6" width="3" height="8" rx="1.5" fill="currentColor" />
              <rect x="9" y="2" width="3" height="12" rx="1.5" fill="currentColor" />
              <rect x="16" y="4" width="3" height="10" rx="1.5" fill="currentColor" />
              <rect x="23" y="1" width="3" height="14" rx="1.5" fill="currentColor" />
              <rect x="30" y="5" width="3" height="9" rx="1.5" fill="currentColor" />
              <rect x="37" y="3" width="3" height="11" rx="1.5" fill="currentColor" />
              <rect x="44" y="7" width="3" height="7" rx="1.5" fill="currentColor" />
            </svg>
          </div>
        </div>
      )}
    </div>
  );
}
