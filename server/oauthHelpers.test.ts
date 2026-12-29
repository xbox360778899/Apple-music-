import test from 'node:test';
import assert from 'node:assert/strict';
import {
  consumeOAuthState,
  createOAuthState,
  isSafeHttpUrl,
  isValidSpotifyId,
  renderOAuthCallbackHtml,
} from './oauthHelpers';

test('OAuth state is single-use and bound to browser nonce cookie', () => {
  const { state, nonce } = createOAuthState();
  assert.equal(consumeOAuthState(state, 'wrong-nonce'), false);
  // Once looked up it is deleted (single-use)
  assert.equal(consumeOAuthState(state, nonce), false);

  const fresh = createOAuthState();
  assert.equal(consumeOAuthState(fresh.state, fresh.nonce), true);
  assert.equal(consumeOAuthState(fresh.state, fresh.nonce), false);
});

test('isSafeHttpUrl allows http/https and rejects javascript/data', () => {
  assert.equal(isSafeHttpUrl('https://i.scdn.co/image/abc'), true);
  assert.equal(isSafeHttpUrl('javascript:alert(1)'), false);
  assert.equal(isSafeHttpUrl('data:text/html,hi'), false);
  assert.equal(isSafeHttpUrl(''), false);
});

test('isValidSpotifyId accepts Spotify base62 IDs and rejects traversal/injection', () => {
  assert.equal(isValidSpotifyId('37i9dQZF1DXcBWIGoYBM5M'), true);
  assert.equal(isValidSpotifyId('../me/tracks'), false);
  assert.equal(isValidSpotifyId('short'), false);
});

test('renderOAuthCallbackHtml escapes script-breaking characters', () => {
  const html = renderOAuthCallbackHtml(false, '</script><img src=x>');
  assert.equal(html.includes('</script><img'), false);
  assert.equal(html.includes('\\u003c/script>'), true);
});
