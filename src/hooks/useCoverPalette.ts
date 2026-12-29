import { useEffect, useState } from 'react';
import {
  extractDominantPalette,
  type CoverPalette,
} from '../utils/spotuiEngine';

const paletteCache = new Map<string, CoverPalette>();

/**
 * Extracts dominant dark-vibrant & muted colors from album cover art by
 * drawing it onto a 50x50 offscreen canvas (matching Spotui's Palette.kt).
 * Gracefully falls back when images are absent or blocked by CORS.
 */
export function useCoverPalette(
  imageUrl: string | undefined,
  fallbackGradient: string,
  fallbackHex: string
): CoverPalette {
  const [palette, setPalette] = useState<CoverPalette>(() => {
    if (imageUrl && paletteCache.has(imageUrl)) {
      return paletteCache.get(imageUrl)!;
    }
    return {
      primaryHex: fallbackHex,
      secondaryHex: '#111113',
      gradient: fallbackGradient,
    };
  });

  useEffect(() => {
    if (!imageUrl) {
      setPalette({
        primaryHex: fallbackHex,
        secondaryHex: '#111113',
        gradient: fallbackGradient,
      });
      return;
    }

    const cached = paletteCache.get(imageUrl);
    if (cached) {
      setPalette(cached);
      return;
    }

    let cancelled = false;
    const img = new Image();
    img.crossOrigin = 'anonymous';
    img.decoding = 'async';

    img.onload = () => {
      if (cancelled) return;
      try {
        const size = 50;
        const canvas = document.createElement('canvas');
        canvas.width = size;
        canvas.height = size;
        const ctx = canvas.getContext('2d');
        if (!ctx) return;
        ctx.drawImage(img, 0, 0, size, size);
        const { data } = ctx.getImageData(0, 0, size, size);
        const extracted = extractDominantPalette(data);
        paletteCache.set(imageUrl, extracted);
        setPalette(extracted);
      } catch {
        // Canvas tainted by CORS: keep the curated fallback gradient
        setPalette({
          primaryHex: fallbackHex,
          secondaryHex: '#111113',
          gradient: fallbackGradient,
        });
      }
    };

    img.onerror = () => {
      if (cancelled) return;
      setPalette({
        primaryHex: fallbackHex,
        secondaryHex: '#111113',
        gradient: fallbackGradient,
      });
    };

    img.src = imageUrl;

    return () => {
      cancelled = true;
    };
  }, [imageUrl, fallbackGradient, fallbackHex]);

  return palette;
}
