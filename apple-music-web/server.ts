import 'dotenv/config';
import crypto from 'node:crypto';
import path from 'node:path';
import fs from 'node:fs';
import express from 'express';
import cookieParser from 'cookie-parser';
import { createServer as createViteServer } from 'vite';
import {
  SESSION_COOKIE_NAME,
  STATE_COOKIE_NAME,
  consumeOAuthState,
  createOAuthState,
  deleteSession,
  getRedirectUri,
  getSession,
  isAllowedRequestOrigin,
  isSafeHttpUrl,
  isValidSpotifyId,
  renderOAuthCallbackHtml,
  saveSession,
  type SessionEntry,
  type SpotifyProfile,
} from './server/oauthHelpers.ts';
import {
  fetchLyricsFromLrcLib,
  resolveTrackPreviewAndCover,
  searchItunesTracks,
} from './server/spotuiMedia.ts';

const SPOTIFY_AUTHORIZE_URL = 'https://accounts.spotify.com/authorize';
const SPOTIFY_TOKEN_URL = 'https://accounts.spotify.com/api/token';
const SPOTIFY_API_BASE = 'https://api.spotify.com/v1';

const SPOTIFY_SCOPES = [
  'user-read-email',
  'user-read-private',
  'user-library-read',
  'user-library-modify',
  'playlist-read-private',
  'playlist-read-collaborative',
  'playlist-modify-public',
  'playlist-modify-private',
  'user-read-recently-played',
  'user-follow-read',
].join(' ');

const app = express();
// Required so Express trusts X-Forwarded-Proto: https from the reverse proxy for Secure cookies.
app.set('trust proxy', 1);
app.use(express.json({ limit: '256kb' }));
app.use(cookieParser());

const BASE_COOKIE_OPTIONS = {
  httpOnly: true,
  secure: true,
  sameSite: 'none' as const,
  path: '/',
};

const STATE_COOKIE_OPTIONS = {
  httpOnly: true,
  secure: true,
  sameSite: 'none' as const,
  path: '/auth/callback',
};

function getSpotifyCredentials(): { clientId: string; clientSecret: string } {
  return {
    clientId: (process.env['SPOTIFY_CLIENT_ID'] || '').trim(),
    clientSecret: (process.env['SPOTIFY_CLIENT_SECRET'] || '').trim(),
  };
}

function getBasicAuthHeader(clientId: string, clientSecret: string): string {
  return `Basic ${Buffer.from(`${clientId}:${clientSecret}`, 'utf8').toString('base64')}`;
}

async function ensureFreshAccessToken(
  sessionId: string,
  session: SessionEntry
): Promise<string | null> {
  if (session.tokenExpiresAt > Date.now() + 60_000) {
    return session.accessToken;
  }
  if (!session.refreshToken) {
    return null;
  }
  const { clientId, clientSecret } = getSpotifyCredentials();
  if (!clientId || !clientSecret) return null;

  try {
    const resp = await fetch(SPOTIFY_TOKEN_URL, {
      method: 'POST',
      headers: {
        Authorization: getBasicAuthHeader(clientId, clientSecret),
        'Content-Type': 'application/x-www-form-urlencoded',
        Accept: 'application/json',
      },
      body: new URLSearchParams({
        grant_type: 'refresh_token',
        refresh_token: session.refreshToken,
      }),
    });
    if (!resp.ok) return null;
    const data = (await resp.json()) as {
      access_token?: string;
      refresh_token?: string;
      expires_in?: number;
    };
    if (!data.access_token) return null;
    const nextExpiresAt = Date.now() + (data.expires_in ?? 3600) * 1000;
    saveSession(sessionId, {
      accessToken: data.access_token,
      refreshToken: data.refresh_token || session.refreshToken,
      tokenExpiresAt: nextExpiresAt,
      profile: session.profile,
    });
    return data.access_token;
  } catch {
    return null;
  }
}

async function spotifyGet<T>(accessToken: string, apiPath: string): Promise<T | null> {
  try {
    const resp = await fetch(`${SPOTIFY_API_BASE}${apiPath}`, {
      headers: {
        Authorization: `Bearer ${accessToken}`,
        Accept: 'application/json',
      },
    });
    if (!resp.ok) return null;
    return (await resp.json()) as T;
  } catch {
    return null;
  }
}

interface RawSpotifyImage {
  url?: string;
}

interface RawSpotifyArtist {
  id?: string;
  name?: string;
  genres?: string[];
  followers?: { total?: number };
  images?: RawSpotifyImage[];
}

interface RawSpotifyAlbum {
  id?: string;
  name?: string;
  release_date?: string;
  images?: RawSpotifyImage[];
  artists?: RawSpotifyArtist[];
  total_tracks?: number;
}

interface RawSpotifyTrack {
  id?: string;
  name?: string;
  duration_ms?: number;
  preview_url?: string | null;
  external_urls?: { spotify?: string };
  artists?: RawSpotifyArtist[];
  album?: RawSpotifyAlbum;
}

interface RawSpotifyPlaylist {
  id?: string;
  name?: string;
  description?: string | null;
  owner?: { display_name?: string };
  images?: RawSpotifyImage[];
  tracks?: { total?: number };
  external_urls?: { spotify?: string };
}

function pickImageUrl(images?: RawSpotifyImage[]): string | undefined {
  const first = images?.[0]?.url;
  return isSafeHttpUrl(first) ? first : undefined;
}

function formatTrack(raw?: RawSpotifyTrack | null) {
  if (!raw?.id || !raw.name) return null;
  const albumImage = pickImageUrl(raw.album?.images);
  const yearMatch = (raw.album?.release_date || '').slice(0, 4);
  const year = /^\d{4}$/.test(yearMatch) ? Number(yearMatch) : new Date().getFullYear();
  return {
    id: raw.id,
    title: raw.name,
    artist: raw.artists?.map((a) => a.name).filter(Boolean).join(', ') || 'Unknown Artist',
    albumId: raw.album?.id || '',
    albumTitle: raw.album?.name || 'Single',
    duration: Math.max(1, Math.round((raw.duration_ms ?? 0) / 1000)),
    year,
    artworkUrl: albumImage,
    previewUrl: isSafeHttpUrl(raw.preview_url) ? raw.preview_url : undefined,
    spotifyUrl: isSafeHttpUrl(raw.external_urls?.spotify) ? raw.external_urls?.spotify : undefined,
  };
}

// 1. Provide Spotify Authorization URL and set browser-bound CSRF nonce cookie
app.get('/api/auth/url', (_req, res) => {
  const { clientId, clientSecret } = getSpotifyCredentials();
  if (!clientId || !clientSecret) {
    res.status(503).json({
      error: 'Spotify OAuth is not configured yet. Add SPOTIFY_CLIENT_ID and SPOTIFY_CLIENT_SECRET in Settings > Secrets.',
      configured: false,
    });
    return;
  }

  const { state, nonce } = createOAuthState();
  res.cookie(STATE_COOKIE_NAME, nonce, {
    ...STATE_COOKIE_OPTIONS,
    maxAge: 10 * 60 * 1000,
  });

  const params = new URLSearchParams({
    client_id: clientId,
    response_type: 'code',
    redirect_uri: getRedirectUri('/auth/callback'),
    scope: SPOTIFY_SCOPES,
    state,
    show_dialog: 'true',
  });

  res.json({ url: `${SPOTIFY_AUTHORIZE_URL}?${params.toString()}` });
});

// 2. OAuth callback (both with and without trailing slash)
app.get(['/auth/callback', '/auth/callback/'], async (req, res) => {
  const error = typeof req.query['error'] === 'string' ? req.query['error'] : undefined;
  const code = typeof req.query['code'] === 'string' ? req.query['code'] : undefined;
  const state = typeof req.query['state'] === 'string' ? req.query['state'] : undefined;
  const stateNonce = req.cookies?.[STATE_COOKIE_NAME] as string | undefined;

  res.clearCookie(STATE_COOKIE_NAME, STATE_COOKIE_OPTIONS);

  if (error || !code || !consumeOAuthState(state, stateNonce)) {
    res
      .status(400)
      .type('html')
      .send(renderOAuthCallbackHtml(false, error || 'Invalid or expired OAuth session state.'));
    return;
  }

  const { clientId, clientSecret } = getSpotifyCredentials();
  if (!clientId || !clientSecret) {
    res
      .status(500)
      .type('html')
      .send(renderOAuthCallbackHtml(false, 'Spotify credentials are not configured on the server.'));
    return;
  }

  try {
    const tokenResp = await fetch(SPOTIFY_TOKEN_URL, {
      method: 'POST',
      headers: {
        Authorization: getBasicAuthHeader(clientId, clientSecret),
        'Content-Type': 'application/x-www-form-urlencoded',
        Accept: 'application/json',
      },
      body: new URLSearchParams({
        grant_type: 'authorization_code',
        code,
        redirect_uri: getRedirectUri('/auth/callback'),
      }),
    });

    const tokenData = (await tokenResp.json()) as {
      access_token?: string;
      refresh_token?: string;
      expires_in?: number;
      error?: string;
      error_description?: string;
    };

    if (!tokenResp.ok || !tokenData.access_token) {
      throw new Error(tokenData.error_description || tokenData.error || 'Token exchange failed');
    }

    const me = await spotifyGet<{
      id?: string;
      display_name?: string;
      email?: string;
      product?: string;
      followers?: { total?: number };
      images?: RawSpotifyImage[];
    }>(tokenData.access_token, '/me');

    const profile: SpotifyProfile | undefined = me?.id
      ? {
          id: me.id,
          displayName: me.display_name || me.id,
          email: me.email,
          imageUrl: pickImageUrl(me.images),
          product: me.product,
          followers: me.followers?.total,
        }
      : undefined;

    const sessionId = crypto.randomBytes(32).toString('hex');
    saveSession(sessionId, {
      accessToken: tokenData.access_token,
      refreshToken: tokenData.refresh_token,
      tokenExpiresAt: Date.now() + (tokenData.expires_in ?? 3600) * 1000,
      profile,
    });

    res.cookie(SESSION_COOKIE_NAME, sessionId, {
      ...BASE_COOKIE_OPTIONS,
      maxAge: 7 * 24 * 60 * 60 * 1000,
    });
    res.type('html').send(renderOAuthCallbackHtml(true));
  } catch (err) {
    console.error('Spotify OAuth callback error:', err);
    // Return 500 (never 502/503/504) so proxy warmup intercept never drops the response
    res
      .status(500)
      .type('html')
      .send(renderOAuthCallbackHtml(false, 'Unable to complete Spotify sign-in.'));
  }
});

// 3. Session status (never leaks tokens to client)
app.get('/api/auth/status', async (req, res) => {
  const { clientId, clientSecret } = getSpotifyCredentials();
  const configured = Boolean(clientId && clientSecret);
  const callbackUrl = getRedirectUri('/auth/callback');
  const sid = req.cookies?.[SESSION_COOKIE_NAME] as string | undefined;
  const session = getSession(sid);

  if (!sid || !session) {
    res.json({ connected: false, configured, callbackUrl });
    return;
  }

  const token = await ensureFreshAccessToken(sid, session);
  if (!token) {
    deleteSession(sid);
    res.clearCookie(SESSION_COOKIE_NAME, BASE_COOKIE_OPTIONS);
    res.json({ connected: false, configured, callbackUrl });
    return;
  }

  res.json({
    connected: true,
    configured,
    callbackUrl,
    profile: session.profile ?? null,
  });
});

// 4. Logout (Origin CSRF check required on SameSite=None cookie mutations)
app.post('/api/auth/logout', (req, res) => {
  if (!isAllowedRequestOrigin(req.headers.origin)) {
    res.status(403).json({ error: 'Forbidden origin' });
    return;
  }
  const sid = req.cookies?.[SESSION_COOKIE_NAME] as string | undefined;
  deleteSession(sid);
  res.clearCookie(SESSION_COOKIE_NAME, BASE_COOKIE_OPTIONS);
  res.json({ ok: true });
});

// 5. Fetch real Spotify library (Liked Songs, Playlists, Albums, Followed Artists, Recently Played)
app.get('/api/spotify/library', async (req, res) => {
  const sid = req.cookies?.[SESSION_COOKIE_NAME] as string | undefined;
  const session = getSession(sid);
  if (!sid || !session) {
    res.status(401).json({ error: 'Not signed in to Spotify.' });
    return;
  }

  const accessToken = await ensureFreshAccessToken(sid, session);
  if (!accessToken) {
    deleteSession(sid);
    res.clearCookie(SESSION_COOKIE_NAME, BASE_COOKIE_OPTIONS);
    res.status(401).json({ error: 'Spotify session expired. Please sign in again.' });
    return;
  }

  const [me, savedTracks, playlists, savedAlbums, followedArtists, recentlyPlayed] =
    await Promise.all([
      spotifyGet<{
        id?: string;
        display_name?: string;
        email?: string;
        product?: string;
        followers?: { total?: number };
        images?: RawSpotifyImage[];
      }>(accessToken, '/me'),
      spotifyGet<{ items?: Array<{ added_at?: string; track?: RawSpotifyTrack }> }>(
        accessToken,
        '/me/tracks?limit=50'
      ),
      spotifyGet<{ items?: RawSpotifyPlaylist[] }>(accessToken, '/me/playlists?limit=50'),
      spotifyGet<{ items?: Array<{ album?: RawSpotifyAlbum }> }>(
        accessToken,
        '/me/albums?limit=50'
      ),
      spotifyGet<{ artists?: { items?: RawSpotifyArtist[] } }>(
        accessToken,
        '/me/following?type=artist&limit=50'
      ),
      spotifyGet<{ items?: Array<{ track?: RawSpotifyTrack }> }>(
        accessToken,
        '/me/player/recently-played?limit=20'
      ),
    ]);

  const profile: SpotifyProfile | null = me?.id
    ? {
        id: me.id,
        displayName: me.display_name || me.id,
        email: me.email,
        imageUrl: pickImageUrl(me.images),
        product: me.product,
        followers: me.followers?.total,
      }
    : session.profile ?? null;

  const formattedTracks = (savedTracks?.items ?? [])
    .map((item) => formatTrack(item.track))
    .filter((t): t is NonNullable<ReturnType<typeof formatTrack>> => Boolean(t));

  const formattedPlaylists = (playlists?.items ?? [])
    .filter((p): p is RawSpotifyPlaylist => Boolean(p?.id && p?.name))
    .map((p) => ({
      id: p.id!,
      title: p.name!,
      curator: p.owner?.display_name || 'Spotify',
      description: p.description || '',
      artworkUrl: pickImageUrl(p.images),
      trackCount: p.tracks?.total ?? 0,
      spotifyUrl: isSafeHttpUrl(p.external_urls?.spotify) ? p.external_urls?.spotify : undefined,
    }));

  const formattedAlbums = (savedAlbums?.items ?? [])
    .map((item) => item.album)
    .filter((a): a is RawSpotifyAlbum => Boolean(a?.id && a?.name))
    .map((a) => ({
      id: a.id!,
      title: a.name!,
      artist: a.artists?.map((ar) => ar.name).filter(Boolean).join(', ') || 'Unknown Artist',
      year: /^\d{4}/.test(a.release_date || '') ? Number((a.release_date || '').slice(0, 4)) : 2026,
      trackCount: a.total_tracks ?? 0,
      artworkUrl: pickImageUrl(a.images),
    }));

  const formattedArtists = (followedArtists?.artists?.items ?? [])
    .filter((ar): ar is RawSpotifyArtist => Boolean(ar?.id && ar?.name))
    .map((ar) => ({
      id: ar.id!,
      name: ar.name!,
      genre: ar.genres?.[0] || 'Artist',
      followers: ar.followers?.total ?? 0,
      artworkUrl: pickImageUrl(ar.images),
    }));

  const formattedRecent = (recentlyPlayed?.items ?? [])
    .map((item) => formatTrack(item.track))
    .filter((t): t is NonNullable<ReturnType<typeof formatTrack>> => Boolean(t));

  res.json({
    profile,
    syncedAt: Date.now(),
    tracks: formattedTracks,
    playlists: formattedPlaylists,
    albums: formattedAlbums,
    artists: formattedArtists,
    recentlyPlayed: formattedRecent,
  });
});

// 6. Mirror playlist tracks for a connected Spotify playlist
app.get('/api/spotify/playlists/:playlistId/tracks', async (req, res) => {
  const playlistId = req.params['playlistId'];
  if (!isValidSpotifyId(playlistId)) {
    res.status(400).json({ error: 'Invalid playlist ID.' });
    return;
  }
  const sid = req.cookies?.[SESSION_COOKIE_NAME] as string | undefined;
  const session = getSession(sid);
  if (!sid || !session) {
    res.status(401).json({ error: 'Not signed in to Spotify.' });
    return;
  }
  const accessToken = await ensureFreshAccessToken(sid, session);
  if (!accessToken) {
    res.status(401).json({ error: 'Spotify session expired.' });
    return;
  }

  const data = await spotifyGet<{ items?: Array<{ track?: RawSpotifyTrack }> }>(
    accessToken,
    `/playlists/${encodeURIComponent(playlistId)}/tracks?limit=50`
  );
  const tracks = (data?.items ?? [])
    .map((item) => formatTrack(item.track))
    .filter((t): t is NonNullable<ReturnType<typeof formatTrack>> => Boolean(t));

  res.json({ tracks });
});

// 7. Mirror saving/removing liked tracks on real Spotify account (matches Spotui SpotifySync.kt)
app.put('/api/spotify/library/tracks/:trackId', async (req, res) => {
  if (!isAllowedRequestOrigin(req.headers.origin)) {
    res.status(403).json({ error: 'Forbidden origin' });
    return;
  }
  const trackId = req.params['trackId'];
  if (!isValidSpotifyId(trackId)) {
    res.status(400).json({ error: 'Invalid track ID.' });
    return;
  }
  const sid = req.cookies?.[SESSION_COOKIE_NAME] as string | undefined;
  const session = getSession(sid);
  if (!sid || !session) {
    res.status(401).json({ error: 'Not signed in to Spotify.' });
    return;
  }
  const accessToken = await ensureFreshAccessToken(sid, session);
  if (!accessToken) {
    res.status(401).json({ error: 'Spotify session expired.' });
    return;
  }

  const resp = await fetch(
    `${SPOTIFY_API_BASE}/me/tracks?ids=${encodeURIComponent(trackId)}`,
    {
      method: 'PUT',
      headers: { Authorization: `Bearer ${accessToken}` },
    }
  );
  res.status(resp.ok ? 200 : resp.status).json({ ok: resp.ok });
});

app.delete('/api/spotify/library/tracks/:trackId', async (req, res) => {
  if (!isAllowedRequestOrigin(req.headers.origin)) {
    res.status(403).json({ error: 'Forbidden origin' });
    return;
  }
  const trackId = req.params['trackId'];
  if (!isValidSpotifyId(trackId)) {
    res.status(400).json({ error: 'Invalid track ID.' });
    return;
  }
  const sid = req.cookies?.[SESSION_COOKIE_NAME] as string | undefined;
  const session = getSession(sid);
  if (!sid || !session) {
    res.status(401).json({ error: 'Not signed in to Spotify.' });
    return;
  }
  const accessToken = await ensureFreshAccessToken(sid, session);
  if (!accessToken) {
    res.status(401).json({ error: 'Spotify session expired.' });
    return;
  }

  const resp = await fetch(
    `${SPOTIFY_API_BASE}/me/tracks?ids=${encodeURIComponent(trackId)}`,
    {
      method: 'DELETE',
      headers: { Authorization: `Bearer ${accessToken}` },
    }
  );
  res.status(resp.ok ? 200 : resp.status).json({ ok: resp.ok });
});

// 8. Synced lyrics lookup (ported from Spotui LyricsApi.kt using LRCLIB)
app.get('/api/lyrics', async (req, res) => {
  const title = typeof req.query['title'] === 'string' ? req.query['title'].trim() : '';
  const artist = typeof req.query['artist'] === 'string' ? req.query['artist'].trim() : '';
  const album = typeof req.query['album'] === 'string' ? req.query['album'].trim() : '';
  const rawDuration = typeof req.query['duration'] === 'string' ? Number(req.query['duration']) : 0;

  if (!title || title.length > 160) {
    res.status(400).json({ error: 'Valid track title is required.' });
    return;
  }

  const lyrics = await fetchLyricsFromLrcLib(
    title,
    artist.slice(0, 160),
    album.slice(0, 160),
    Number.isFinite(rawDuration) ? rawDuration : 0
  );
  res.json({ lyrics });
});

// 9. Resolve high-res cover art & playable AAC preview when a Spotify track has no previewUrl
app.get('/api/music/resolve', async (req, res) => {
  const title = typeof req.query['title'] === 'string' ? req.query['title'].trim() : '';
  const artist = typeof req.query['artist'] === 'string' ? req.query['artist'].trim() : '';

  if (!title || title.length > 160) {
    res.status(400).json({ error: 'Valid track title is required.' });
    return;
  }

  const match = await resolveTrackPreviewAndCover(title, artist.slice(0, 160));
  res.json({ match });
});

// 10. Live catalog search (iTunes official public API) for real previews & 600x600 album art
app.get('/api/music/search', async (req, res) => {
  const q = typeof req.query['q'] === 'string' ? req.query['q'].trim() : '';
  if (q.length < 2 || q.length > 140) {
    res.json({ results: [] });
    return;
  }
  const results = await searchItunesTracks(q, 16);
  res.json({ results });
});

const APP_DIR = import.meta.dirname;

function resolveServerAddress(): { port: number; host: string } {
  const args = process.argv.slice(2);
  let argPort: string | undefined;
  let argHost: string | undefined;

  for (let i = 0; i < args.length; i += 1) {
    const token = args[i];
    if (token === '--port' && args[i + 1]) {
      argPort = args[i + 1];
      i += 1;
    } else if (token.startsWith('--port=')) {
      argPort = token.slice('--port='.length);
    } else if (token === '--host' && args[i + 1]) {
      argHost = args[i + 1];
      i += 1;
    } else if (token.startsWith('--host=')) {
      argHost = token.slice('--host='.length);
    } else if (!argPort && /^\d+$/.test(token)) {
      argPort = token;
    } else if (!argHost && /^(\d{1,3}\.){3}\d{1,3}$/.test(token)) {
      argHost = token;
    }
  }

  const envPort = process.env['PORT']?.trim();
  const nginxPort = process.env['NGINX_PORT']?.trim();
  const defaultAppPort = process.env['DEFAULT_APP_PORT']?.trim() || '3000';
  const resolvedPort =
    argPort ||
    (envPort && envPort !== nginxPort ? envPort : defaultAppPort);

  const port = Number(resolvedPort);
  return {
    port: Number.isFinite(port) && port > 0 ? port : 3000,
    host: argHost || '0.0.0.0',
  };
}

async function startServer() {
  const { port, host } = resolveServerAddress();
  if (process.env['NODE_ENV'] !== 'production') {
    const vite = await createViteServer({
      root: APP_DIR,
      configFile: path.join(APP_DIR, 'vite.config.ts'),
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const rootDist = path.resolve(APP_DIR, '..', 'dist');
    const localDist = path.resolve(APP_DIR, 'dist');
    const distPath = fs.existsSync(path.join(rootDist, 'index.html')) ? rootDist : localDist;
    app.use(express.static(distPath));
    app.get(/.*/, (_req, res) => {
      res.sendFile(path.join(distPath, 'index.html'));
    });
  }

  const server = app.listen(port, host, () => {
    console.log(`Spotui server listening on http://${host}:${port}`);
  });

  const shutdown = () => {
    server.close(() => process.exit(0));
  };
  process.once('SIGTERM', shutdown);
  process.once('SIGINT', shutdown);
}

startServer().catch((err) => {
  console.error('Failed to start Spotui server:', err);
  process.exit(1);
});
