import type { SynthRecipe } from '../types/music';

const wavCache = new Map<string, string>();
const SAMPLE_RATE = 22050;

function writeString(view: DataView, offset: number, str: string) {
  for (let i = 0; i < str.length; i++) {
    view.setUint8(offset + i, str.charCodeAt(i));
  }
}

/**
 * Generates a warm, musical stereo WAV Blob URL for real HTML5 <audio> playback.
 * Uses pure math synthesis so every track plays reliably offline with real seeking,
 * volume, pause/resume, and Media Session controls.
 */
export function getTrackAudioUrl(trackId: string, recipe: SynthRecipe): string {
  const existing = wavCache.get(trackId);
  if (existing) return existing;

  const duration = Math.max(20, Math.min(60, recipe.durationSec));
  const totalSamples = Math.floor(SAMPLE_RATE * duration);
  const numChannels = 2;
  const bytesPerSample = 2;
  const dataByteLength = totalSamples * numChannels * bytesPerSample;
  const buffer = new ArrayBuffer(44 + dataByteLength);
  const view = new DataView(buffer);

  writeString(view, 0, 'RIFF');
  view.setUint32(4, 36 + dataByteLength, true);
  writeString(view, 8, 'WAVE');
  writeString(view, 12, 'fmt ');
  view.setUint32(16, 16, true);
  view.setUint16(20, 1, true);
  view.setUint16(22, numChannels, true);
  view.setUint32(24, SAMPLE_RATE, true);
  view.setUint32(28, SAMPLE_RATE * numChannels * bytesPerSample, true);
  view.setUint16(32, numChannels * bytesPerSample, true);
  view.setUint16(34, 16, true);
  writeString(view, 36, 'data');
  view.setUint32(40, dataByteLength, true);

  const beatsPerSec = recipe.bpm / 60;
  const secondsPerBeat = 1 / beatsPerSec;
  const secondsPerBar = secondsPerBeat * 4;
  const chords = recipe.keyFreqs.length > 0 ? recipe.keyFreqs : [[220, 261.63, 329.63]];

  let lpLeft = 0;
  let lpRight = 0;
  const filterAlpha = recipe.waveform === 'sine' ? 0.14 : recipe.waveform === 'warm' ? 0.18 : 0.22;

  for (let i = 0; i < totalSamples; i++) {
    const t = i / SAMPLE_RATE;
    const barPos = t / secondsPerBar;
    const chordIdx = Math.floor(barPos) % chords.length;
    const nextChordIdx = (chordIdx + 1) % chords.length;
    const chordFrac = barPos - Math.floor(barPos);
    const chord = chords[chordIdx];
    const beatPos = t / secondsPerBeat;
    const beatFrac = beatPos - Math.floor(beatPos);
    const stepInBar = Math.floor(beatPos * 2) % 8;
    const stepFrac = beatPos * 2 - Math.floor(beatPos * 2);

    // Master fade in/out for seamless looping feel
    const fadeIn = Math.min(1, t / 0.8);
    const fadeOut = Math.min(1, (duration - t) / 1.4);
    const masterEnv = fadeIn * fadeOut;

    // Warm chord pad with gentle crossfade near end of bar
    const padEnv =
      (Math.sin(Math.min(1, chordFrac * 3.5) * Math.PI * 0.5) *
        (0.75 + 0.25 * Math.sin(t * 0.7))) *
      recipe.padGain;

    let left = 0;
    let right = 0;

    for (let c = 0; c < chord.length; c++) {
      const f = chord[c];
      const nextF = chords[nextChordIdx][c % chords[nextChordIdx].length];
      const blend = chordFrac > 0.9 ? (chordFrac - 0.9) / 0.1 : 0;
      const freq = f * (1 - blend) + nextF * blend;
      const detune = c % 2 === 0 ? 1.0018 : 0.9982;
      const oscA = Math.sin(2 * Math.PI * freq * t);
      const oscB = Math.sin(2 * Math.PI * freq * detune * t + 0.4);
      const softHarm = recipe.waveform === 'sine' ? 0 : 0.16 * Math.sin(2 * Math.PI * freq * 2 * t);
      const sample = (oscA * 0.55 + oscB * 0.45 + softHarm) * padEnv / Math.sqrt(chord.length);
      const pan = c / Math.max(1, chord.length - 1);
      left += sample * (1 - pan * 0.45);
      right += sample * (0.55 + pan * 0.45);
    }

    // Soft electric-piano arpeggio note
    const arpIdx = stepInBar % chord.length;
    const arpFreq = chord[arpIdx] * (stepInBar >= 4 ? 2 : 1);
    const arpDecay =
      recipe.pulse === 'ambient' ? 3.2 : recipe.pulse === 'lofi' ? 4.8 : recipe.pulse === 'swing' ? 5.5 : 6.0;
    const arpEnv = Math.exp(-stepFrac * arpDecay) * (recipe.pulse === 'ambient' ? 0.14 : 0.2);
    const arpTone =
      Math.sin(2 * Math.PI * arpFreq * t) + 0.2 * Math.sin(2 * Math.PI * arpFreq * 2 * t) * Math.exp(-stepFrac * 9);
    const arpPan = stepInBar % 2 === 0 ? 0.35 : 0.65;
    left += arpTone * arpEnv * (1 - arpPan * 0.5);
    right += arpTone * arpEnv * (0.5 + arpPan * 0.5);

    // Warm sub bass root
    const bassFreq = chord[0] * 0.5;
    const bassPulse =
      recipe.pulse === 'ambient'
        ? 0.8 + 0.2 * Math.sin(t * 1.1)
        : Math.exp(-beatFrac * (recipe.pulse === 'steady' ? 3.2 : 2.6));
    const bass = Math.sin(2 * Math.PI * bassFreq * t) * recipe.bassGain * (0.55 + 0.45 * bassPulse);
    left += bass * 0.8;
    right += bass * 0.8;

    // Gentle soft kick / pulse on downbeats for non-ambient grooves
    if (recipe.pulse !== 'ambient') {
      const kickActive =
        recipe.pulse === 'steady'
          ? beatFrac < 0.28
          : stepInBar === 0 || stepInBar === 3 || stepInBar === 5;
      if (kickActive) {
        const localFrac = recipe.pulse === 'steady' ? beatFrac : stepFrac;
        const kickEnv = Math.exp(-localFrac * 18) * 0.18;
        const kickFreq = 52 + 88 * Math.exp(-localFrac * 24);
        const kick = Math.sin(2 * Math.PI * kickFreq * localFrac * secondsPerBeat) * kickEnv;
        left += kick;
        right += kick;
      }
    }

    // One-pole low-pass warmth filter + gentle soft clip
    lpLeft += filterAlpha * (left - lpLeft);
    lpRight += filterAlpha * (right - lpRight);

    const outL = Math.tanh(lpLeft * 1.65) * masterEnv * 0.82;
    const outR = Math.tanh(lpRight * 1.65) * masterEnv * 0.82;

    const offset = 44 + i * 4;
    view.setInt16(offset, Math.max(-1, Math.min(1, outL)) * 32767, true);
    view.setInt16(offset + 2, Math.max(-1, Math.min(1, outR)) * 32767, true);
  }

  const blob = new Blob([buffer], { type: 'audio/wav' });
  const url = URL.createObjectURL(blob);
  wavCache.set(trackId, url);
  return url;
}

export function clearAudioCache() {
  wavCache.forEach((url) => URL.revokeObjectURL(url));
  wavCache.clear();
}
