'use strict';
const { test } = require('node:test');
const assert = require('node:assert/strict');
const { localOrigin } = require('./live_board_ui_probe.cjs');

test('live probe permits parsed loopback literals and normalized default ports', () => {
  for (const origin of ['http://127.0.0.1:1234', 'http://127.2.3.4:9876', 'http://[::1]:8765', 'http://127.0.0.1:80']) {
    assert.equal(localOrigin(origin), new URL(origin).origin);
  }
});
test('live probe rejects DNS lookalikes, nonlocal binds, credentials and non-origin URLs', () => {
  for (const origin of ['http://127.example.org:1234', 'http://127.0.0.1.example.org:1234',
    'http://example.org:1234', 'http://localhost:1234', 'http://0.0.0.0:1234', 'http://[::]:1234',
    'http://192.168.1.2:1234', 'http://[::ffff:127.0.0.1]:1234', 'https://127.0.0.1:1234',
    'http://user@127.0.0.1:1234', 'http://127.0.0.1:1234/path', 'http://127.0.0.1:1234/?q=1',
    'http://127.0.0.1:1234/#fragment', 'not a URL']) {
    assert.throws(() => localOrigin(origin), origin);
  }
});
