export type TabId = 'listen-now' | 'browse' | 'radio' | 'library' | 'search';

export type RepeatMode = 'off' | 'all' | 'one';

export type NowPlayingViewMode = 'controls' | 'lyrics' | 'queue';

export interface ArtworkSpec {
  src?: string;
  alt: string;
  imgClassName?: string;
  gradient: string;
  accentLabel?: string;
  monogram?: string;
}

export interface LyricLine {
  time: number;
  text: string;
}

export interface SynthRecipe {
  bpm: number;
  keyFreqs: number[][];
  waveform: 'sine' | 'triangle' | 'warm';
  bassGain: number;
  padGain: number;
  pulse: 'steady' | 'swing' | 'ambient' | 'lofi';
  durationSec: number;
}

export type StreamQualityTier = 'normal' | 'high' | 'lossless';

export interface SpotuiAudioSettings {
  crossfadeMs: number;
  djCrossfade: boolean;
  streamQuality: StreamQualityTier;
  autoResolvePreviews: boolean;
}

export interface Track {
  id: string;
  title: string;
  artist: string;
  albumId: string;
  albumTitle: string;
  duration: number;
  genre: string;
  year: number;
  lossless?: boolean;
  spatial?: boolean;
  artwork: ArtworkSpec;
  lyrics: LyricLine[];
  synth?: SynthRecipe;
  accentColor: string;
  /** Direct HTTP(S) preview URL or blob: URL for real Spotify/iTunes/local audio playback. */
  externalAudioUrl?: string;
  /** Which audio engine feeds this track (Spotui's source badge). */
  sourceLabel?: string;
  /** Human-readable stream format/bitrate badge next to the source. */
  qualityLabel?: string;
  spotifyUrl?: string;
  isLocalFile?: boolean;
}

export interface Album {
  id: string;
  title: string;
  artist: string;
  year: number;
  genre: string;
  subtitle: string;
  description: string;
  artwork: ArtworkSpec;
  trackIds: string[];
  accentColor: string;
  section: 'top-picks' | 'recently-played' | 'made-for-you' | 'new-releases';
  spatial?: boolean;
  lossless?: boolean;
}

export interface Artist {
  id: string;
  name: string;
  genre: string;
  monthlyListeners: string;
  artwork: ArtworkSpec;
  topTrackIds: string[];
}

export interface EditorialPlaylist {
  id: string;
  title: string;
  curator: string;
  description: string;
  artwork: ArtworkSpec;
  trackIds: string[];
  accentColor: string;
  isCustom?: boolean;
  createdAt?: number;
}

export interface RadioStation {
  id: string;
  title: string;
  host: string;
  tagline: string;
  schedule: string;
  artwork: ArtworkSpec;
  trackIds: string[];
  accentColor: string;
}

export interface AudioOutputDevice {
  id: string;
  name: string;
  detail: string;
  kind: 'device' | 'headphones' | 'speaker' | 'studio';
}

export interface LibraryState {
  likedTrackIds: string[];
  customPlaylists: EditorialPlaylist[];
  recentlyPlayedIds: string[];
}

export interface SearchResults {
  songs: Track[];
  albums: Album[];
  artists: Artist[];
  playlists: EditorialPlaylist[];
}

export interface CollectionTarget {
  kind: 'album' | 'playlist' | 'radio' | 'artist';
  id: string;
}
