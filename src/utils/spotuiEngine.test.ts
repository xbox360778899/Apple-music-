import assert from 'node:assert/strict';
import test from 'node:test';
import {
  CF_HPF_END_HZ,
  CF_HPF_START_HZ,
  CF_LPF_END_HZ,
  CF_LPF_START_HZ,
  cleanTrackTitle,
  crossfadeFilterCutoffs,
  equalPowerGains,
  expInterpolate,
  extractDominantPalette,
  isPlausibleLyricMatch,
  parseLrc,
  sigmoid,
  upgradeCoverArtUrl,
} from './spotuiEngine.ts';

test('equalPowerGains preserves constant energy across crossfade', () => {
  const start = equalPowerGains(0);
  assert.ok(Math.abs(start.outGain - 1) < 1e-6);
  assert.ok(Math.abs(start.inGain - 0) < 1e-6);

  const mid = equalPowerGains(0.5);
  const energy = mid.outGain ** 2 + mid.inGain ** 2;
  assert.ok(Math.abs(energy - 1) < 1e-6);

  const end = equalPowerGains(1);
  assert.ok(Math.abs(end.outGain) < 1e-6);
  assert.ok(Math.abs(end.inGain - 1) < 1e-6);
});

test('sigmoid and expInterpolate match Spotui DJ filter sweep bounds', () => {
  assert.ok(sigmoid(0) < 0.06);
  assert.ok(Math.abs(sigmoid(0.5) - 0.5) < 1e-6);
  assert.ok(sigmoid(1) > 0.94);

  assert.ok(Math.abs(expInterpolate(20000, 200, 0) - 20000) < 1e-3);
  assert.ok(Math.abs(expInterpolate(20000, 200, 0.5) - 2000) < 1e-2);
  assert.ok(Math.abs(expInterpolate(20000, 200, 1) - 200) < 1e-3);

  const startCut = crossfadeFilterCutoffs(0);
  assert.ok(startCut.lpfHz > 14000 && startCut.lpfHz <= CF_LPF_START_HZ);
  assert.ok(startCut.hpfHz > 1200 && startCut.hpfHz <= CF_HPF_START_HZ);

  const endCut = crossfadeFilterCutoffs(1);
  assert.ok(endCut.lpfHz >= CF_LPF_END_HZ && endCut.lpfHz < 300);
  assert.ok(endCut.hpfHz >= CF_HPF_END_HZ && endCut.hpfHz < 35);
});

test('cleanTrackTitle strips featured artists and remaster tags', () => {
  assert.equal(cleanTrackTitle('Starboy (feat. Daft Punk)'), 'Starboy');
  assert.equal(cleanTrackTitle('Nightcall - Remastered 2021'), 'Nightcall');
  assert.equal(cleanTrackTitle('Midnight City [Radio Edit]'), 'Midnight City');
});

test('isPlausibleLyricMatch rejects wrong songs or distant durations', () => {
  assert.equal(
    isPlausibleLyricMatch('Blinding Lights', 'The Weeknd', 200, 'Blinding Lights (Remastered)', 'The Weeknd', 203),
    true
  );
  assert.equal(
    isPlausibleLyricMatch('Blinding Lights', 'Other Artist', 200, 'Blinding Lights', 'The Weeknd', 200),
    false
  );
  assert.equal(
    isPlausibleLyricMatch('Blinding Lights', 'The Weeknd', 260, 'Blinding Lights', 'The Weeknd', 200),
    false
  );
});

test('parseLrc extracts sorted multi-timestamp lines in seconds', () => {
  const sample = [
    '[00:12.50]First line here',
    '[00:04.00][00:25.25]Chorus repeats',
    '[00:18.0]Empty below',
    '[00:20.00]   ',
  ].join('\n');

  const lines = parseLrc(sample);
  assert.deepEqual(lines, [
    { time: 4, text: 'Chorus repeats' },
    { time: 12.5, text: 'First line here' },
    { time: 18, text: 'Empty below' },
    { time: 25.25, text: 'Chorus repeats' },
  ]);
});

test('extractDominantPalette picks dark-vibrant and muted ambient gradient colors', () => {
  // 4 pixels: bright red-crimson dominant + subtle muted purple
  const pixels = new Uint8ClampedArray([
    200, 35, 65, 255,
    185, 30, 60, 255,
    92, 68, 98, 255,
    20, 20, 22, 255,
  ]);
  const pal = extractDominantPalette(pixels);
  assert.match(pal.primaryHex, /^#[0-9a-f]{6}$/i);
  assert.match(pal.secondaryHex, /^#[0-9a-f]{6}$/i);
  assert.ok(pal.gradient.startsWith('linear-gradient('));
});

test('upgradeCoverArtUrl upgrades mzstatic thumbnails and rejects unsafe schemes', () => {
  assert.equal(
    upgradeCoverArtUrl('https://is1-ssl.mzstatic.com/image/thumb/Music123/100x100bb.jpg', 600),
    'https://is1-ssl.mzstatic.com/image/thumb/Music123/600x600bb.jpg'
  );
  assert.equal(upgradeCoverArtUrl('javascript:alert(1)', 600), undefined);
  assert.equal(upgradeCoverArtUrl('data:image/png;base64,abc', 600), undefined);
});
