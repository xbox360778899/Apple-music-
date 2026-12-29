import { useCallback, useEffect, useRef, useState } from 'react';
import { AUDIO_OUTPUT_DEVICES, TRACKS, getTrackById } from '../data/catalog';
import type {
  LyricLine,
  RepeatMode,
  SpotuiAudioSettings,
  Track,
} from '../types/music';
import { getTrackAudioUrl } from '../utils/audioSynth';
import {
  cycleRepeatMode,
  getNextTrackIndex,
  getPrevTrackIndex,
} from '../utils/musicLogic';
import {
  BUTTERWORTH_Q,
  CROSSFADE_DEFAULT_MS,
  CROSSFADE_MAX_MS,
  CROSSFADE_MIN_MS,
  crossfadeFilterCutoffs,
  equalPowerGains,
} from '../utils/spotuiEngine';

const PREFS_KEY = 'spotui_playback_prefs_v1';
const SETTINGS_KEY = 'spotui_audio_settings_v1';

interface StoredPrefs {
  volume: number;
  lastTrackId: string;
  shuffle: boolean;
  repeat: RepeatMode;
  outputId: string;
}

const DEFAULT_SETTINGS: SpotuiAudioSettings = {
  crossfadeMs: CROSSFADE_DEFAULT_MS,
  djCrossfade: true,
  streamQuality: 'lossless',
  autoResolvePreviews: true,
};

function loadPrefs(): StoredPrefs {
  try {
    const raw = localStorage.getItem(PREFS_KEY);
    if (!raw) {
      return {
        volume: 0.78,
        lastTrackId: TRACKS[0].id,
        shuffle: false,
        repeat: 'off',
        outputId: AUDIO_OUTPUT_DEVICES[0].id,
      };
    }
    const parsed = JSON.parse(raw) as Partial<StoredPrefs>;
    return {
      volume:
        typeof parsed.volume === 'number'
          ? Math.max(0, Math.min(1, parsed.volume))
          : 0.78,
      lastTrackId:
        typeof parsed.lastTrackId === 'string' && getTrackById(parsed.lastTrackId)
          ? parsed.lastTrackId
          : TRACKS[0].id,
      shuffle: Boolean(parsed.shuffle),
      repeat:
        parsed.repeat === 'all' || parsed.repeat === 'one' ? parsed.repeat : 'off',
      outputId:
        typeof parsed.outputId === 'string'
          ? parsed.outputId
          : AUDIO_OUTPUT_DEVICES[0].id,
    };
  } catch {
    return {
      volume: 0.78,
      lastTrackId: TRACKS[0].id,
      shuffle: false,
      repeat: 'off',
      outputId: AUDIO_OUTPUT_DEVICES[0].id,
    };
  }
}

function loadSettings(): SpotuiAudioSettings {
  try {
    const raw = localStorage.getItem(SETTINGS_KEY);
    if (!raw) return DEFAULT_SETTINGS;
    const parsed = JSON.parse(raw) as Partial<SpotuiAudioSettings>;
    const crossfadeMs =
      typeof parsed.crossfadeMs === 'number'
        ? Math.max(CROSSFADE_MIN_MS, Math.min(CROSSFADE_MAX_MS, Math.round(parsed.crossfadeMs)))
        : CROSSFADE_DEFAULT_MS;
    return {
      crossfadeMs,
      djCrossfade:
        typeof parsed.djCrossfade === 'boolean' ? parsed.djCrossfade : true,
      streamQuality:
        parsed.streamQuality === 'normal' ||
        parsed.streamQuality === 'high' ||
        parsed.streamQuality === 'lossless'
          ? parsed.streamQuality
          : 'lossless',
      autoResolvePreviews:
        typeof parsed.autoResolvePreviews === 'boolean'
          ? parsed.autoResolvePreviews
          : true,
    };
  } catch {
    return DEFAULT_SETTINGS;
  }
}

function resolveSourceForTrack(track: Track): string | null {
  if (track.externalAudioUrl) return track.externalAudioUrl;
  if (track.synth) return getTrackAudioUrl(track.id, track.synth);
  return null;
}

function isLocalBlobOrSameOrigin(url: string): boolean {
  if (url.startsWith('blob:') || url.startsWith('/')) return true;
  if (typeof window === 'undefined') return false;
  try {
    return new URL(url).origin === window.location.origin;
  } catch {
    return false;
  }
}

export function getTrackSourceBadge(track: Track): {
  source: string;
  quality: string;
} {
  if (track.sourceLabel) {
    return {
      source: track.sourceLabel,
      quality:
        track.qualityLabel ||
        (track.spatial ? 'Dolby Atmos' : track.lossless ? 'Lossless' : 'AAC 256 kbps'),
    };
  }
  return {
    source: 'Spotui Studio',
    quality: track.spatial
      ? 'Spatial · Dolby Atmos'
      : track.lossless
      ? 'FLAC 24-bit Lossless'
      : track.genre,
  };
}

interface DeckGraph {
  audio: HTMLAudioElement;
  source?: MediaElementAudioSourceNode;
  filter?: BiquadFilterNode;
  gain?: GainNode;
}

export function useAudioPlayer(onTrackStarted?: (trackId: string) => void) {
  const initialPrefs = useRef<StoredPrefs>(loadPrefs());
  const externalTracksRef = useRef<Map<string, Track>>(new Map());
  const lyricsCacheRef = useRef<
    Map<string, { lines: LyricLine[]; synced: boolean; source: string } | null>
  >(new Map());

  const audioCtxRef = useRef<AudioContext | null>(null);
  const deckARef = useRef<DeckGraph | null>(null);
  const deckBRef = useRef<DeckGraph | null>(null);
  const activeDeckRef = useRef<'A' | 'B'>('A');
  const directAudioRef = useRef<HTMLAudioElement | null>(null);
  const usingDirectRef = useRef(false);
  const crossfadeTimerRef = useRef<number | null>(null);
  const lastNonZeroVolumeRef = useRef(initialPrefs.current.volume || 0.78);

  const [queueIds, setQueueIds] = useState<string[]>(() => {
    const rest = TRACKS.map((t) => t.id).filter(
      (id) => id !== initialPrefs.current.lastTrackId
    );
    return [initialPrefs.current.lastTrackId, ...rest];
  });
  const [currentIndex, setCurrentIndex] = useState(0);
  const [isPlaying, setIsPlaying] = useState(false);
  const [isCrossfading, setIsCrossfading] = useState(false);
  const [resolvingTrack, setResolvingTrack] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState<number>(() => {
    return getTrackById(initialPrefs.current.lastTrackId)?.duration ?? 36;
  });
  const [volume, setVolumeState] = useState(initialPrefs.current.volume);
  const [shuffle, setShuffle] = useState(initialPrefs.current.shuffle);
  const [repeat, setRepeat] = useState<RepeatMode>(initialPrefs.current.repeat);
  const [selectedOutputId, setSelectedOutputId] = useState(
    initialPrefs.current.outputId
  );
  const [audioSettings, setAudioSettings] =
    useState<SpotuiAudioSettings>(loadSettings);
  const [audioError, setAudioError] = useState<string | null>(null);
  const [fetchedLyrics, setFetchedLyrics] = useState<{
    trackId: string;
    lines: LyricLine[];
    synced: boolean;
    source: string;
  } | null>(null);
  const [lyricsLoading, setLyricsLoading] = useState(false);
  const [registryVersion, setRegistryVersion] = useState(0);

  const queueIdsRef = useRef(queueIds);
  const currentIndexRef = useRef(currentIndex);
  const repeatRef = useRef(repeat);
  const shuffleRef = useRef(shuffle);
  const volumeRef = useRef(volume);
  const settingsRef = useRef(audioSettings);
  const onTrackStartedRef = useRef(onTrackStarted);

  queueIdsRef.current = queueIds;
  currentIndexRef.current = currentIndex;
  repeatRef.current = repeat;
  shuffleRef.current = shuffle;
  volumeRef.current = volume;
  settingsRef.current = audioSettings;
  onTrackStartedRef.current = onTrackStarted;

  const lookupTrack = useCallback((id: string): Track | undefined => {
    return externalTracksRef.current.get(id) ?? getTrackById(id);
  }, []);

  const currentTrack: Track =
    lookupTrack(queueIds[currentIndex] ?? '') ?? TRACKS[0];

  // Track registry version forces recomputation when external tracks are updated
  void registryVersion;

  const getActiveAudio = useCallback((): HTMLAudioElement | null => {
    if (usingDirectRef.current) return directAudioRef.current;
    return activeDeckRef.current === 'A'
      ? deckARef.current?.audio ?? null
      : deckBRef.current?.audio ?? null;
  }, []);

  const cancelCrossfade = useCallback(() => {
    if (crossfadeTimerRef.current !== null) {
      window.clearInterval(crossfadeTimerRef.current);
      crossfadeTimerRef.current = null;
    }
    setIsCrossfading(false);
    const other =
      activeDeckRef.current === 'A' ? deckBRef.current : deckARef.current;
    if (other) {
      other.audio.pause();
      if (other.filter) {
        other.filter.type = 'lowpass';
        other.filter.frequency.value = 20000;
      }
      if (other.gain) {
        other.gain.gain.value = 0;
      }
    }
    const active =
      activeDeckRef.current === 'A' ? deckARef.current : deckBRef.current;
    if (active) {
      if (active.filter) {
        active.filter.type = 'lowpass';
        active.filter.frequency.value = 20000;
      }
      if (active.gain) {
        active.gain.gain.value = volumeRef.current;
      } else {
        active.audio.volume = volumeRef.current;
      }
    }
  }, []);

  const ensureWebAudioGraph = useCallback(() => {
    if (audioCtxRef.current) {
      if (audioCtxRef.current.state === 'suspended') {
        audioCtxRef.current.resume().catch(() => {});
      }
      return;
    }
    if (typeof window === 'undefined') return;
    const AudioCtx =
      window.AudioContext ||
      (window as unknown as { webkitAudioContext?: typeof AudioContext })
        .webkitAudioContext;
    if (!AudioCtx || !deckARef.current || !deckBRef.current) return;

    try {
      const ctx = new AudioCtx();
      audioCtxRef.current = ctx;

      const wire = (deck: DeckGraph, initialGain: number) => {
        const source = ctx.createMediaElementSource(deck.audio);
        const filter = ctx.createBiquadFilter();
        filter.type = 'lowpass';
        filter.frequency.value = 20000;
        filter.Q.value = BUTTERWORTH_Q;
        const gain = ctx.createGain();
        gain.gain.value = initialGain;
        source.connect(filter);
        filter.connect(gain);
        gain.connect(ctx.destination);
        deck.source = source;
        deck.filter = filter;
        deck.gain = gain;
        deck.audio.volume = 1;
      };

      wire(
        deckARef.current,
        activeDeckRef.current === 'A' ? volumeRef.current : 0
      );
      wire(
        deckBRef.current,
        activeDeckRef.current === 'B' ? volumeRef.current : 0
      );
    } catch {
      // Fallback cleanly to plain HTML5 volume if AudioContext is blocked
    }
  }, []);

  // Persist user playback preferences
  useEffect(() => {
    try {
      const prefs: StoredPrefs = {
        volume,
        lastTrackId: currentTrack.id,
        shuffle,
        repeat,
        outputId: selectedOutputId,
      };
      localStorage.setItem(PREFS_KEY, JSON.stringify(prefs));
    } catch {
      // Ignore storage quota errors
    }
  }, [volume, currentTrack.id, shuffle, repeat, selectedOutputId]);

  useEffect(() => {
    try {
      localStorage.setItem(SETTINGS_KEY, JSON.stringify(audioSettings));
    } catch {
      // Ignore storage quota errors
    }
  }, [audioSettings]);

  // Fetch synced lyrics from Spotui's LRCLIB endpoint when a track lacks embedded lyrics
  useEffect(() => {
    if (currentTrack.lyrics.length > 0) {
      setFetchedLyrics(null);
      setLyricsLoading(false);
      return;
    }

    const key = `${currentTrack.title.toLowerCase()}|${currentTrack.artist.toLowerCase()}`;
    if (lyricsCacheRef.current.has(key)) {
      const cached = lyricsCacheRef.current.get(key);
      setFetchedLyrics(
        cached ? { trackId: currentTrack.id, ...cached } : null
      );
      setLyricsLoading(false);
      return;
    }

    let cancelled = false;
    setLyricsLoading(true);
    const params = new URLSearchParams({
      title: currentTrack.title,
      artist: currentTrack.artist,
      album: currentTrack.albumTitle,
      duration: String(Math.round(currentTrack.duration || 0)),
    });

    fetch(`/api/lyrics?${params.toString()}`)
      .then((res) => (res.ok ? res.json() : { lyrics: null }))
      .then((data: { lyrics?: { lines: LyricLine[]; synced: boolean; source: string } | null }) => {
        if (cancelled) return;
        const found = data.lyrics ?? null;
        lyricsCacheRef.current.set(key, found);
        setFetchedLyrics(found ? { trackId: currentTrack.id, ...found } : null);
      })
      .catch(() => {
        if (!cancelled) setFetchedLyrics(null);
      })
      .finally(() => {
        if (!cancelled) setLyricsLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [
    currentTrack.id,
    currentTrack.title,
    currentTrack.artist,
    currentTrack.albumTitle,
    currentTrack.duration,
    currentTrack.lyrics.length,
  ]);

  const loadAndMaybePlay = useCallback(
    (track: Track, autoPlay: boolean, allowCrossfade = false) => {
      const url = resolveSourceForTrack(track);
      if (!url) {
        setIsPlaying(false);
        setAudioError(
          `No playable stream found for "${track.title}".`
        );
        return;
      }

      setAudioError(null);
      const isLocal = isLocalBlobOrSameOrigin(url);

      // Direct HTML5 Audio element handles cross-origin preview URLs safely without CORS muting
      if (!isLocal) {
        cancelCrossfade();
        if (deckARef.current) deckARef.current.audio.pause();
        if (deckBRef.current) deckBRef.current.audio.pause();
        usingDirectRef.current = true;
        const direct = directAudioRef.current;
        if (!direct) return;
        if (direct.src !== url) {
          direct.src = url;
          direct.load();
        }
        direct.currentTime = 0;
        direct.volume = volumeRef.current;
        setCurrentTime(0);
        setDuration(track.duration);

        if (autoPlay) {
          direct
            .play()
            .then(() => {
              setIsPlaying(true);
              onTrackStartedRef.current?.(track.id);
            })
            .catch(() => {
              setIsPlaying(false);
              setAudioError('Tap Play to start audio playback.');
            });
        } else {
          setIsPlaying(false);
        }
        return;
      }

      // Local / Studio / Blob track: route through Spotui dual-deck Web Audio graph
      const direct = directAudioRef.current;
      if (direct && !direct.paused) {
        direct.pause();
      }
      const wasDirect = usingDirectRef.current;
      usingDirectRef.current = false;

      if (autoPlay) {
        ensureWebAudioGraph();
      }

      const outKey = activeDeckRef.current;
      const inKey: 'A' | 'B' = outKey === 'A' ? 'B' : 'A';
      const outDeck = outKey === 'A' ? deckARef.current : deckBRef.current;
      const inDeck = inKey === 'A' ? deckARef.current : deckBRef.current;
      if (!outDeck || !inDeck) return;

      const cfMs = settingsRef.current.crossfadeMs;
      const shouldCrossfade =
        autoPlay &&
        allowCrossfade &&
        !wasDirect &&
        cfMs >= 500 &&
        !outDeck.audio.paused &&
        Boolean(outDeck.audio.src);

      if (!shouldCrossfade) {
        cancelCrossfade();
        if (outDeck.audio.src !== url) {
          outDeck.audio.src = url;
          outDeck.audio.load();
        }
        outDeck.audio.currentTime = 0;
        if (outDeck.gain) outDeck.gain.gain.value = volumeRef.current;
        else outDeck.audio.volume = volumeRef.current;
        if (outDeck.filter) {
          outDeck.filter.type = 'lowpass';
          outDeck.filter.frequency.value = 20000;
        }
        setCurrentTime(0);
        setDuration(track.duration);

        if (autoPlay) {
          outDeck.audio
            .play()
            .then(() => {
              setIsPlaying(true);
              onTrackStartedRef.current?.(track.id);
            })
            .catch(() => {
              setIsPlaying(false);
              setAudioError('Tap Play to start audio playback.');
            });
        } else {
          setIsPlaying(false);
        }
        return;
      }

      // Start Spotui equal-power DJ crossfade transition
      cancelCrossfade();
      if (inDeck.audio.src !== url) {
        inDeck.audio.src = url;
        inDeck.audio.load();
      }
      inDeck.audio.currentTime = 0;
      const djMode = settingsRef.current.djCrossfade;

      if (outDeck.filter) {
        outDeck.filter.type = 'lowpass';
        outDeck.filter.frequency.value = 20000;
      }
      if (inDeck.filter) {
        inDeck.filter.type = djMode ? 'highpass' : 'lowpass';
        inDeck.filter.frequency.value = djMode ? 2000 : 20000;
      }
      if (inDeck.gain) inDeck.gain.gain.value = 0;
      else inDeck.audio.volume = 0;

      activeDeckRef.current = inKey;
      setIsCrossfading(true);
      setCurrentTime(0);
      setDuration(track.duration);

      inDeck.audio
        .play()
        .then(() => {
          setIsPlaying(true);
          onTrackStartedRef.current?.(track.id);
          const steps = 40;
          const stepMs = Math.max(25, Math.round(Math.min(cfMs, 6000) / steps));
          let step = 0;

          crossfadeTimerRef.current = window.setInterval(() => {
            step += 1;
            const progress = Math.min(1, step / steps);
            const { outGain, inGain } = equalPowerGains(progress);
            const master = volumeRef.current;

            if (outDeck.gain) outDeck.gain.gain.value = outGain * master;
            else outDeck.audio.volume = outGain * master;

            if (inDeck.gain) inDeck.gain.gain.value = inGain * master;
            else inDeck.audio.volume = inGain * master;

            if (djMode) {
              const { lpfHz, hpfHz } = crossfadeFilterCutoffs(progress);
              if (outDeck.filter) outDeck.filter.frequency.value = lpfHz;
              if (inDeck.filter) inDeck.filter.frequency.value = hpfHz;
            }

            if (step >= steps) {
              if (crossfadeTimerRef.current !== null) {
                window.clearInterval(crossfadeTimerRef.current);
                crossfadeTimerRef.current = null;
              }
              outDeck.audio.pause();
              if (outDeck.filter) {
                outDeck.filter.type = 'lowpass';
                outDeck.filter.frequency.value = 20000;
              }
              if (inDeck.filter) {
                inDeck.filter.type = 'lowpass';
                inDeck.filter.frequency.value = 20000;
              }
              if (inDeck.gain) inDeck.gain.gain.value = master;
              else inDeck.audio.volume = master;
              setIsCrossfading(false);
            }
          }, stepMs);
        })
        .catch(() => {
          activeDeckRef.current = outKey;
          setIsCrossfading(false);
          setIsPlaying(false);
          setAudioError('Tap Play to start audio playback.');
        });
    },
    [cancelCrossfade, ensureWebAudioGraph]
  );

  const handleNext = useCallback(
    (autoEnded = false) => {
      const nextIdx = getNextTrackIndex(
        currentIndexRef.current,
        queueIdsRef.current.length,
        repeatRef.current,
        shuffleRef.current,
        autoEnded
      );
      if (nextIdx === -1) {
        setIsPlaying(false);
        return;
      }
      if (nextIdx === currentIndexRef.current && autoEnded) {
        const audio = getActiveAudio();
        if (audio) {
          audio.currentTime = 0;
          setCurrentTime(0);
          audio.play().catch(() => setIsPlaying(false));
        }
        return;
      }
      setCurrentIndex(nextIdx);
      const track = lookupTrack(queueIdsRef.current[nextIdx]);
      if (track) {
        loadAndMaybePlay(track, true, true);
      }
    },
    [getActiveAudio, loadAndMaybePlay, lookupTrack]
  );

  const handlePrev = useCallback(() => {
    const audio = getActiveAudio();
    const prevIdx = getPrevTrackIndex(
      currentIndexRef.current,
      queueIdsRef.current.length,
      audio?.currentTime ?? 0
    );
    if (prevIdx === -1) return;
    if (prevIdx === currentIndexRef.current) {
      if (audio) {
        audio.currentTime = 0;
        setCurrentTime(0);
      }
      return;
    }
    setCurrentIndex(prevIdx);
    const track = lookupTrack(queueIdsRef.current[prevIdx]);
    if (track) {
      loadAndMaybePlay(track, true, false);
    }
  }, [getActiveAudio, loadAndMaybePlay, lookupTrack]);

  // Create persistent dual decks + direct cross-origin audio element once
  useEffect(() => {
    const makeAudio = () => {
      const a = new Audio();
      a.preload = 'metadata';
      a.volume = initialPrefs.current.volume;
      return a;
    };

    const deckA = { audio: makeAudio() };
    const deckB = { audio: makeAudio() };
    const direct = makeAudio();

    deckARef.current = deckA;
    deckBRef.current = deckB;
    directAudioRef.current = direct;

    const firstTrack = getTrackById(initialPrefs.current.lastTrackId) ?? TRACKS[0];
    const firstUrl = resolveSourceForTrack(firstTrack);
    if (firstUrl) deckA.audio.src = firstUrl;

    const bind = (el: HTMLAudioElement, isActive: () => boolean) => {
      const onTimeUpdate = () => {
        if (isActive()) setCurrentTime(el.currentTime);
      };
      const onLoadedMetadata = () => {
        if (isActive() && Number.isFinite(el.duration) && el.duration > 0) {
          setDuration(el.duration);
        }
      };
      const onEnded = () => {
        if (isActive()) handleNext(true);
      };
      const onPlay = () => {
        if (isActive()) setIsPlaying(true);
      };
      const onPause = () => {
        if (isActive()) setIsPlaying(false);
      };

      el.addEventListener('timeupdate', onTimeUpdate);
      el.addEventListener('loadedmetadata', onLoadedMetadata);
      el.addEventListener('ended', onEnded);
      el.addEventListener('play', onPlay);
      el.addEventListener('pause', onPause);

      return () => {
        el.removeEventListener('timeupdate', onTimeUpdate);
        el.removeEventListener('loadedmetadata', onLoadedMetadata);
        el.removeEventListener('ended', onEnded);
        el.removeEventListener('play', onPlay);
        el.removeEventListener('pause', onPause);
        el.pause();
      };
    };

    const cleanA = bind(deckA.audio, () => !usingDirectRef.current && activeDeckRef.current === 'A');
    const cleanB = bind(deckB.audio, () => !usingDirectRef.current && activeDeckRef.current === 'B');
    const cleanDirect = bind(direct, () => usingDirectRef.current);

    return () => {
      if (crossfadeTimerRef.current !== null) {
        window.clearInterval(crossfadeTimerRef.current);
      }
      cleanA();
      cleanB();
      cleanDirect();
      audioCtxRef.current?.close().catch(() => {});
      audioCtxRef.current = null;
    };
  }, [handleNext]);

  // Sync Media Session API for lock-screen / system notification controls
  useEffect(() => {
    if (typeof navigator === 'undefined' || !('mediaSession' in navigator)) return;
    try {
      navigator.mediaSession.metadata = new MediaMetadata({
        title: currentTrack.title,
        artist: currentTrack.artist,
        album: currentTrack.albumTitle,
        artwork: currentTrack.artwork.src
          ? [{ src: currentTrack.artwork.src, sizes: '512x512', type: 'image/jpeg' }]
          : [],
      });

      navigator.mediaSession.setActionHandler('play', () => {
        getActiveAudio()?.play().catch(() => {});
      });
      navigator.mediaSession.setActionHandler('pause', () => {
        getActiveAudio()?.pause();
      });
      navigator.mediaSession.setActionHandler('nexttrack', () => handleNext(false));
      navigator.mediaSession.setActionHandler('previoustrack', () => handlePrev());
      navigator.mediaSession.setActionHandler('seekto', (details) => {
        const el = getActiveAudio();
        if (typeof details.seekTime === 'number' && el) {
          el.currentTime = details.seekTime;
          setCurrentTime(details.seekTime);
        }
      });
      navigator.mediaSession.setActionHandler('seekbackward', (details) => {
        const el = getActiveAudio();
        if (el) {
          const next = Math.max(0, el.currentTime - (details.seekOffset ?? 10));
          el.currentTime = next;
          setCurrentTime(next);
        }
      });
      navigator.mediaSession.setActionHandler('seekforward', (details) => {
        const el = getActiveAudio();
        if (el) {
          const next = Math.min(duration, el.currentTime + (details.seekOffset ?? 10));
          el.currentTime = next;
          setCurrentTime(next);
        }
      });
    } catch {
      // MediaSession unsupported
    }
  }, [currentTrack, duration, getActiveAudio, handleNext, handlePrev]);

  const togglePlay = useCallback(() => {
    const audio = getActiveAudio();
    if (!audio) return;
    setAudioError(null);
    if (audio.paused) {
      if (!usingDirectRef.current) {
        ensureWebAudioGraph();
      }
      if (!audio.src) {
        const url = resolveSourceForTrack(currentTrack);
        if (url) audio.src = url;
      }
      audio
        .play()
        .then(() => {
          setIsPlaying(true);
          onTrackStartedRef.current?.(currentTrack.id);
        })
        .catch(() => {
          setIsPlaying(false);
          setAudioError('Audio playback was blocked by the browser. Click Play again.');
        });
    } else {
      audio.pause();
      setIsPlaying(false);
    }
  }, [currentTrack, ensureWebAudioGraph, getActiveAudio]);

  const playQueue = useCallback(
    (trackIds: string[], startIndex = 0, shouldShuffle = false) => {
      if (trackIds.length === 0) return;
      let ordered = [...trackIds];
      if (shouldShuffle && ordered.length > 1) {
        const picked = ordered[startIndex] ?? ordered[0];
        const rest = ordered.filter((id) => id !== picked);
        for (let i = rest.length - 1; i > 0; i--) {
          const j = Math.floor(Math.random() * (i + 1));
          [rest[i], rest[j]] = [rest[j], rest[i]];
        }
        ordered = [picked, ...rest];
        startIndex = 0;
        setShuffle(true);
      }
      setQueueIds(ordered);
      setCurrentIndex(startIndex);
      const track = lookupTrack(ordered[startIndex]);
      if (track) {
        loadAndMaybePlay(track, true, true);
      }
    },
    [loadAndMaybePlay, lookupTrack]
  );

  const playTrack = useCallback(
    (trackId: string, contextQueue?: string[]) => {
      if (contextQueue && contextQueue.includes(trackId)) {
        const idx = contextQueue.indexOf(trackId);
        playQueue(contextQueue, idx);
        return;
      }
      const existingIdx = queueIdsRef.current.indexOf(trackId);
      if (existingIdx !== -1) {
        setCurrentIndex(existingIdx);
        const track = lookupTrack(trackId);
        if (track) loadAndMaybePlay(track, true, true);
      } else {
        const nextQueue = [trackId, ...queueIdsRef.current];
        setQueueIds(nextQueue);
        setCurrentIndex(0);
        const track = lookupTrack(trackId);
        if (track) loadAndMaybePlay(track, true, true);
      }
    },
    [loadAndMaybePlay, lookupTrack, playQueue]
  );

  /**
   * Registers and plays any external track (Spotify, iTunes Search, or Local File)
   * inside the unified Apple Music player. Automatically resolves high-res cover art
   * & playable AAC preview when a Spotify track has no preview_url.
   */
  const playExternalTrack = useCallback(
    async (incoming: Track, extraContext: Track[] = []) => {
      for (const item of extraContext) {
        externalTracksRef.current.set(item.id, item);
      }
      let playable = { ...incoming };
      externalTracksRef.current.set(playable.id, playable);
      setRegistryVersion((v) => v + 1);

      if (!playable.externalAudioUrl && settingsRef.current.autoResolvePreviews) {
        setResolvingTrack(true);
        setAudioError(null);
        try {
          const params = new URLSearchParams({
            title: playable.title,
            artist: playable.artist,
          });
          const resp = await fetch(`/api/music/resolve?${params.toString()}`);
          if (resp.ok) {
            const data = (await resp.json()) as {
              match?: {
                previewUrl?: string;
                artworkUrl?: string;
                sourceLabel?: string;
                qualityLabel?: string;
              } | null;
            };
            if (data.match?.previewUrl) {
              playable = {
                ...playable,
                externalAudioUrl: data.match.previewUrl,
                sourceLabel: data.match.sourceLabel || 'iTunes Catalog',
                qualityLabel: data.match.qualityLabel || 'AAC 256 kbps Preview',
                artwork:
                  !playable.artwork.src && data.match.artworkUrl
                    ? { ...playable.artwork, src: data.match.artworkUrl }
                    : playable.artwork,
              };
              externalTracksRef.current.set(playable.id, playable);
              setRegistryVersion((v) => v + 1);
            }
          }
        } catch {
          // Graceful fallback below
        } finally {
          setResolvingTrack(false);
        }
      }

      const nextQueueIds =
        extraContext.length > 0
          ? extraContext.map((t) => t.id)
          : [playable.id, ...queueIdsRef.current.filter((id) => id !== playable.id)];
      const idx = Math.max(0, nextQueueIds.indexOf(playable.id));
      setQueueIds(nextQueueIds);
      setCurrentIndex(idx);

      if (playable.externalAudioUrl) {
        loadAndMaybePlay(playable, true, true);
      } else {
        setIsPlaying(false);
        setAudioError(
          `No web preview clip found for "${playable.title}". Try opening it in Spotify or enable Auto-resolve previews.`
        );
      }
    },
    [loadAndMaybePlay]
  );

  const registerExternalTracks = useCallback((tracks: Track[]) => {
    for (const t of tracks) {
      externalTracksRef.current.set(t.id, t);
    }
    setRegistryVersion((v) => v + 1);
  }, []);

  const removeFromQueue = useCallback((index: number) => {
    setQueueIds((prev) => {
      if (prev.length <= 1 || index === currentIndexRef.current) return prev;
      const next = prev.filter((_, i) => i !== index);
      if (index < currentIndexRef.current) {
        setCurrentIndex((ci) => Math.max(0, ci - 1));
      }
      return next;
    });
  }, []);

  const seek = useCallback(
    (time: number) => {
      const audio = getActiveAudio();
      const clamped = Math.max(0, Math.min(duration, time));
      if (audio) {
        audio.currentTime = clamped;
      }
      setCurrentTime(clamped);
    },
    [duration, getActiveAudio]
  );

  const setVolume = useCallback((nextVolume: number) => {
    const clamped = Math.max(0, Math.min(1, nextVolume));
    if (clamped > 0.01) lastNonZeroVolumeRef.current = clamped;
    setVolumeState(clamped);
    volumeRef.current = clamped;
    const active =
      activeDeckRef.current === 'A' ? deckARef.current : deckBRef.current;
    if (active?.gain) active.gain.gain.value = clamped;
    else if (active?.audio) active.audio.volume = clamped;
    if (directAudioRef.current) directAudioRef.current.volume = clamped;
  }, []);

  const toggleMute = useCallback(() => {
    if (volume > 0.01) {
      setVolume(0);
    } else {
      setVolume(lastNonZeroVolumeRef.current || 0.78);
    }
  }, [setVolume, volume]);

  const updateAudioSettings = useCallback(
    (patch: Partial<SpotuiAudioSettings>) => {
      setAudioSettings((prev) => ({
        ...prev,
        ...patch,
        crossfadeMs:
          patch.crossfadeMs !== undefined
            ? Math.max(CROSSFADE_MIN_MS, Math.min(CROSSFADE_MAX_MS, Math.round(patch.crossfadeMs)))
            : prev.crossfadeMs,
      }));
    },
    []
  );

  const toggleShuffle = useCallback(() => setShuffle((s) => !s), []);
  const cycleRepeat = useCallback(
    () => setRepeat((r) => cycleRepeatMode(r)),
    []
  );

  const activeLyrics: LyricLine[] =
    currentTrack.lyrics.length > 0
      ? currentTrack.lyrics
      : fetchedLyrics?.trackId === currentTrack.id
      ? fetchedLyrics.lines
      : [];

  const lyricsSourceLabel =
    currentTrack.lyrics.length > 0
      ? 'Spotui Studio Lyrics'
      : fetchedLyrics?.trackId === currentTrack.id
      ? fetchedLyrics.synced
        ? 'LRCLIB Synced'
        : 'LRCLIB Plain'
      : null;

  return {
    currentTrack,
    queueIds,
    currentIndex,
    isPlaying,
    isCrossfading,
    resolvingTrack,
    currentTime,
    duration,
    volume,
    shuffle,
    repeat,
    selectedOutputId,
    setSelectedOutputId,
    audioSettings,
    updateAudioSettings,
    audioError,
    activeLyrics,
    lyricsLoading,
    lyricsSourceLabel,
    lookupTrack,
    togglePlay,
    playTrack,
    playQueue,
    playExternalTrack,
    registerExternalTracks,
    next: () => handleNext(false),
    prev: handlePrev,
    seek,
    setVolume,
    toggleMute,
    toggleShuffle,
    cycleRepeat,
    removeFromQueue,
  };
}
