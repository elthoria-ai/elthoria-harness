'use strict';
// Test-only probe of the REAL production chat page and same-origin AOT panels.
// No asset server, mocked fetch/route, injected fixture state, or security bypass.
const path = require('node:path');
const readline = require('node:readline');
const { chromium } = require(process.env.ELTHORIA_PRODUCT_WEB_PLAYWRIGHT_MODULE ||
  require.resolve('playwright', { paths: [path.resolve(process.env.ELTHORIA_GAME_DIR || path.resolve(__dirname, '../../../elthroia-game'), 'campaign-builder-test')] }));
const send = value => process.stdout.write(JSON.stringify(value) + '\n');
const assert = (condition, message) => { if (!condition) throw new Error(message); };
function frames(text) {
  return text.replace(/\r\n/g, '\n').split('\n\n').filter(Boolean).map(block => {
    const lines = block.split('\n');
    const event = lines.find(line => line.startsWith('event:'))?.slice(6).trim();
    const data = lines.filter(line => line.startsWith('data:')).map(line => line.slice(5).trimStart()).join('\n');
    if (!event) return null;
    let value; try { value = JSON.parse(data); } catch { value = data; }
    return {event, data: value};
  }).filter(Boolean);
}
async function main() {
  const origin = new URL(process.argv[2]);
  assert(origin.protocol === 'http:' && origin.hostname === '127.0.0.1' && Number(origin.port) > 0
    && origin.pathname === '/' && !origin.username && !origin.password && !origin.search && !origin.hash,
    'Expected literal loopback production origin');
  assert(process.env.ELTHORIA_BROWSER_EXECUTABLE, 'Explicit existing Chromium executable required');
  const report = value => process.stderr.write(JSON.stringify(value) + '\n');
  report({stage: 'launch'});
  const browser = await chromium.launch({headless: true, executablePath: process.env.ELTHORIA_BROWSER_EXECUTABLE});
  report({stage: 'context'});
  const context = await browser.newContext();
  report({stage: 'page'});
  const page = await context.newPage();
  page.setDefaultTimeout(90_000);
  let stage = 'navigation';
  const bootRequests = [], bootResponses = [], failedRequests = [];
  const pageErrors = [], forbiddenRequests = [], domainReads = [], reconnects = [], traces = new Map(), streams = [];
  const remember = (list, value) => { if (list.length < 64) list.push(value); };
  // Observe the ORIGINAL fetch bytes. Playwright response.text() loses the body
  // when the application closes a consumed SSE reader; never replay a mutation
  // or substitute a second request for evidence of its original stream.
  const network = await context.newCDPSession(page);
  await network.send('Network.enable');
  const requests = new Map();
  let generationPosts = 0;
  network.on('Network.requestWillBeSent', event => {
    if (new URL(event.request.url).pathname !== '/api/agents/chat/stream' || event.request.method !== 'POST') return;
    generationPosts += 1;
    const wire = JSON.parse(event.request.postData);
    assert(/^[0-9a-f]{32}$/.test(wire.turnId), 'Invalid observed turn identity');
    let finish;
    const done = new Promise(resolve => { finish = resolve; });
    const trace = {chunks: [], buffered: Buffer.alloc(0), bytes: 0, status: 0, finish, done};
    requests.set(event.requestId, trace); traces.set(wire.turnId, trace);
  });
  network.on('Network.responseReceived', event => {
    const trace = requests.get(event.requestId); if (!trace) return;
    trace.status = event.response.status;
    trace.enabled = network.send('Network.streamResourceContent', {requestId: event.requestId})
      .then(value => { trace.buffered = Buffer.from(value.bufferedData || '', 'base64'); })
      .catch(() => { trace.observerError = true; });
  });
  network.on('Network.dataReceived', event => {
    const trace = requests.get(event.requestId); if (!trace || !event.data) return;
    const bytes = Buffer.from(event.data, 'base64'); trace.bytes += bytes.length;
    if (trace.bytes <= 16 * 1024 * 1024) trace.chunks.push(bytes);
    else trace.observerError = true;
  });
  network.on('Network.loadingFinished', event => requests.get(event.requestId)?.finish());
  network.on('Network.loadingFailed', event => {
    const trace = requests.get(event.requestId); if (trace) { trace.aborted = true; trace.finish(); }
  });
  page.on('pageerror', error => remember(pageErrors, error.name.slice(0, 128)));
  page.on('request', request => {
    const url = new URL(request.url());
    if (bootRequests.length < 30) bootRequests.push({method: request.method(), path: url.pathname.slice(0, 2048)});
    if (['http:', 'https:'].includes(url.protocol) && url.origin !== origin.origin)
      remember(forbiddenRequests, {method: request.method(), origin: url.origin.slice(0, 256)});
    if ((url.pathname.startsWith('/api/') && url.pathname !== '/api/service-endpoints'
        && !url.pathname.startsWith('/api/agents/chat/')) || url.pathname.startsWith('/ws/'))
      remember(forbiddenRequests, {method: request.method(), path: url.pathname.slice(0, 2048)});
    if (url.pathname.startsWith('/api/agents/chat/events/')) remember(reconnects, url.pathname.slice(0, 2048));
    if (url.pathname.includes('/product/domain/') && request.method() !== 'GET')
      remember(forbiddenRequests, {method: request.method(), path: url.pathname.slice(0, 2048)});
  });
  page.on('requestfailed', request => {
    if (failedRequests.length < 20) failedRequests.push(new URL(request.url()).pathname.slice(0, 2048));
  });
  page.on('response', response => {
    const url = new URL(response.url());
    if (bootResponses.length < 30) bootResponses.push({path: url.pathname.slice(0, 2048), status: response.status()});
    if (url.pathname.includes('/product/domain/')) {
      const read = response.json().then(body => {
        domainReads.push({path: url.pathname + url.search, status: response.status(),
          runtimeHeader: response.headers()['x-elthoria-runtime-id'] || null, body});
      });
      // Retain rejection; later drain makes every failed read a test failure.
      read.catch(() => {}); streams.push(read);
    }
  });
  const openPage = async () => {
    stage = 'navigation'; report({stage});
    await page.goto(origin.origin + '/#/play');
    stage = 'product-page'; report({stage});
    await page.locator('app-product-chat-page').waitFor();
    stage = 'panels-frame'; report({stage});
    await page.locator('iframe[title="Elthoria board and reasoning"]').waitFor();
    stage = 'ready';
  };
  const chat = () => page.locator('app-unified-chat');
  const state = () => ({pageErrors, forbiddenRequests, reconnects, url: page.url(), fakeApi: false});
  try {
    await openPage();
    send({ready: true, fakeApi: false, fixture: 'production-product-chat', browser: browser.version()});
    const lines = readline.createInterface({input: process.stdin, crlfDelay: Infinity});
    for await (const line of lines) {
      assert(line.length < 100_000, 'Unbounded browser command');
      const command = JSON.parse(line);
      report({operation: String(command.op).slice(0, 48)});
      try {
        let result;
        if (command.op === 'open') {
          // The parent opened the backend with an EMPTY request body before
          // navigating here. Await the real descriptor-driven auto-reattach;
          // clicking a temporarily disabled Open button would introduce a race.
          await chat().getByTestId('chat-input').waitFor();
          assert(await chat().count() === 1, 'Expected exactly one real UnifiedChat composer');
          result = state();
        } else if (command.op === 'send') {
          const request = page.waitForRequest(request => new URL(request.url()).pathname === '/api/agents/chat/stream'
            && request.method() === 'POST');
          const response = page.waitForResponse(response => new URL(response.url()).pathname === '/api/agents/chat/stream'
            && response.request().method() === 'POST');
          await chat().getByTestId('chat-input').fill(command.message);
          await chat().getByTestId('send-btn').click();
          result = (await request).postDataJSON();
          await response; // Headers only: do not await the held/completing generation body.
        } else if (command.op === 'turn') {
          assert(traces.has(command.turnId), 'No real stream response for turn');
          const trace = traces.get(command.turnId);
          await trace.done; await trace.enabled;
          assert(!trace.observerError, 'Original network stream could not be observed within bounds');
          assert(trace.buffered.length + trace.bytes <= 16 * 1024 * 1024, 'Original stream exceeds evidence limit');
          const text = Buffer.concat([trace.buffered, ...trace.chunks]).toString('utf8');
          result = {status: trace.status, aborted: !!trace.aborted, bytes: Buffer.byteLength(text),
            frames: frames(text), observation: 'original-cdp-network', ...state()};
        } else if (command.op === 'approval_pending') {
          const before = generationPosts;
          const section = page.getByRole('region', {name: 'GM pending content approvals', exact: true});
          await section.waitFor();
          const response = page.waitForResponse(response => new URL(response.url()).pathname ===
            '/api/agents/chat/product/content-approvals' && response.request().method() === 'GET');
          await section.getByRole('button', {name: 'Refresh pending approvals', exact: true}).click();
          const observed = await response;
          assert(observed.status() === 200, 'Approval metadata was not returned by the real owner');
          const records = await observed.json();
          assert(Array.isArray(records) && records.length === 1, 'Expected exactly one pending host approval');
          assert(/^[A-Za-z0-9][A-Za-z0-9_-]{0,127}$/.test(records[0].approvalId), 'Invalid structured approval ID');
          await section.getByRole('button', {name: 'Approve', exact: true}).waitFor();
          assert(await section.getByRole('button', {name: 'Approve', exact: true}).count() === 1 &&
            await section.getByRole('button', {name: 'Deny', exact: true}).count() === 1, 'Missing real approval buttons');
          const display = records[0].display;
          let displayVerified = false;
          if (command.expectedDisplay) {
            assert(display && typeof display === 'object' && !Array.isArray(display), 'Real structured content display missing');
            assert(command.expectedDisplay && typeof command.expectedDisplay === 'object' &&
              Object.keys(command.expectedDisplay).length <= 16, 'Bounded expected approval fields required');
            const visible = await section.innerText();
            for (const [field, value] of Object.entries(command.expectedDisplay)) {
              assert(['tool', 'kind', 'provider', 'model', 'operation', 'source', 'pages',
                'maxPages', 'maxResponseChars', 'timeoutMinutes'].includes(field), 'Unsupported approval display assertion');
              assert(display[field] === value, 'Manager display does not match exact plan authority');
              assert(visible.includes(`${field}: ${value}`), 'Actual UI omitted provider/model/source/page/budget authority');
            }
            displayVerified = true;
          }
          assert(generationPosts === before, 'Reading pending approval metadata started a generation');
          result = {approvalId: records[0].approvalId, count: records.length, generationPosts,
            displayVerified, ...state()};
        } else if (command.op === 'approval_resolve') {
          assert(typeof command.allow === 'boolean' && /^[A-Za-z0-9][A-Za-z0-9_-]{0,127}$/.test(command.approvalId),
            'Expected structured approval ID and boolean host decision');
          const before = generationPosts;
          const endpoint = '/api/agents/chat/product/content-approvals/' + encodeURIComponent(command.approvalId);
          const request = page.waitForRequest(request => new URL(request.url()).pathname === endpoint && request.method() === 'POST');
          const response = page.waitForResponse(response => new URL(response.url()).pathname === endpoint && response.request().method() === 'POST');
          const section = page.getByRole('region', {name: 'GM pending content approvals', exact: true});
          await section.getByRole('button', {name: command.allow ? 'Approve' : 'Deny', exact: true}).click();
          const wire = (await request).postDataJSON();
          assert(Object.keys(wire).length === 1 && wire.allow === command.allow, 'Approval UI sent caller-controlled authority fields');
          const observed = await response;
          assert(observed.status() === 200, 'Host decision was not accepted by the real owner');
          const decision = await observed.json();
          assert(decision.ok === true && decision.approvalId === command.approvalId, 'Unconfirmed host approval decision');
          await section.getByRole('status').filter({hasText: command.allow ?
            'Approved; ask Elthoria to continue' : 'Denied; no content operation was started.'}).waitFor();
          assert(await section.getByRole('button', {name: 'Approve', exact: true}).count() === 0 &&
            await section.getByRole('button', {name: 'Deny', exact: true}).count() === 0, 'Resolved approval remained actionable');
          assert(generationPosts === before, 'Human consent itself started a generation');
          result = {approvalId: decision.approvalId, ok: decision.ok, allow: command.allow, generationPosts, ...state()};
        } else if (command.op === 'inline_board') {
          // Observation only: never fill scope fields or manually attach an inline board.
          const cards = chat().getByTestId('inline-board-card');
          await cards.first().waitFor();
          assert(await cards.count() === 1, 'One show result must render one inline card');
          const card = cards.first();
          assert(await card.evaluate(element => !!element.closest('[data-testid="message-content"]')),
            'Battle map must be inside the assistant message, not only the side pane');
          const iframe = card.locator('iframe');
          await iframe.waitFor();
          const source = new URL(await iframe.getAttribute('src'), origin.origin);
          assert(source.origin === origin.origin && source.pathname === '/api/agents/chat/product/assets/index.html'
            && source.hash === '#inline-board' && !source.search, 'Only the fixed same-origin read-only renderer is allowed');
          const frame = card.frameLocator('iframe');
          await frame.locator('#panel-status').filter({hasText: command.inlineStatusText || 'Scoped reads loaded.'}).waitFor();
          await frame.locator('elthoria-tactical-board-view .grid-cell').first().waitFor();
          assert(!await frame.locator('#movement-controls').isVisible(), 'Inline display must not expose move controls');
          assert(!await frame.locator('#world-inspection').isVisible(), 'Inline board must not mount another world workspace');
          const identity = await card.getAttribute('data-presentation-id');
          assert(identity && identity.length <= 512, 'Stable host-recorded presentation identity is required');
          const text = await card.innerText();
          assert(text.includes(command.observedRevision), 'Observed revision must be displayed separately from live state');
          await Promise.all(streams);
          result = {...state(), identity, source: source.pathname + source.hash,
            scope: await frame.locator('#scope-label').innerText(), boardLabel: await frame.locator('#board-label').innerText(),
            cells: await frame.locator('elthoria-tactical-board-view .grid-cell').count(),
            manualCampaignId: await page.getByLabel('Campaign ID', {exact: true}).inputValue(),
            manualSavedGridId: await page.getByLabel('Saved grid ID', {exact: true}).inputValue(),
            domainReads: [...domainReads], generationPosts};
        } else if (command.op === 'inline_initiative') {
          // Read-only observation of the initiative card inside the assistant message.
          const cards = chat().getByTestId('inline-initiative-card');
          await cards.first().waitFor();
          assert(await cards.count() >= 1, 'Expected at least one initiative card');
          const card = cards.first();
          assert(await card.evaluate(element => !!element.closest('[data-testid="message-content"]')),
            'Initiative card must be inside the assistant message');
          const identity = await card.getAttribute('data-presentation-id');
          assert(identity && identity.length <= 512, 'Initiative card needs a stable identity');
          assert(await card.locator('.initiative-list li').count() > 0, 'Initiative list must show at least one combatant');
          assert(await card.locator('iframe').count() === 0, 'Initiative card must be pure Angular, not an iframe');
          const text = await card.innerText();
          assert(/Round \d+/.test(text), 'Round number must be displayed');
          result = {...state(), identity, entryCount: await card.locator('.initiative-list li').count(),
            text: text.slice(0, 512), manualCampaignId: await page.getByLabel('Campaign ID', {exact: true}).inputValue()};
        } else if (command.op === 'inspect') {
          await page.getByLabel('Campaign ID', {exact: true}).fill(String(command.campaignId));
          await page.getByLabel('Simulation ID', {exact: true}).fill(String(command.simulationId));
          await page.getByLabel('Saved grid ID', {exact: true}).fill(String(command.savedGridId));
          await page.getByRole('button', {name: 'Inspect selected play', exact: true}).click();
          const frame = page.frameLocator('iframe[title="Elthoria board and reasoning"]');
          await frame.locator('#panel-status').filter({hasText: 'Scoped reads loaded.'}).waitFor();
          await frame.locator('elthoria-tactical-board-view .grid-cell').first().waitFor();
          await Promise.all(streams);
          result = {...state(), scope: await frame.locator('#scope-label').innerText(),
            boardLabel: await frame.locator('#board-label').innerText(),
            cells: await frame.locator('elthoria-tactical-board-view .grid-cell').count(),
            candidates: await frame.locator('#candidate-inspector').innerText(),
            decisions: await frame.locator('#decision-inspector').innerText(),
            domainReads: [...domainReads]};
        } else if (command.op === 'refresh') {
          const reattach = command.runId ? page.waitForRequest(request =>
            new URL(request.url()).pathname === '/api/agents/chat/events/' + command.runId) : null;
          await page.reload();
          await chat().getByTestId('chat-input').waitFor();
          if (reattach) await reattach;
          assert(await chat().count() === 1, 'Refresh created another composer');
          result = state();
        } else if (command.op === 'stop') {
          await chat().getByTestId('header-stop-btn').click();
          await chat().getByTestId('stopped-badge').first().waitFor();
          result = state();
        } else if (command.op === 'close_session') {
          await page.getByRole('button', {name: 'Close play session', exact: true}).click();
          await page.getByRole('status').filter({hasText: 'Play session closed.'}).waitFor();
          result = state();
        } else if (command.op === 'close') {
          await context.close(); await browser.close();
          send({id: command.id, ok: true, result: {closed: true}}); return;
        } else throw new Error('Unknown probe operation');
        send({id: command.id, ok: true, result});
      } catch (error) {
        send({id: command.id, ok: false, error: error.message});
      }
    }
  } catch (error) {
    // Bounded boot diagnostics: never dump DOM text, prompts, headers or credentials.
    const structure = await Promise.race([page.evaluate(() => ({
      root: !!document.querySelector('app-root'),
      product: !!document.querySelector('app-product-chat-page'),
      checking: !!document.querySelector('app-root > [role="status"]'),
      rootAlert: !!document.querySelector('app-root > [role="alert"]'),
      iframe: !!document.querySelector('iframe'),
    })).catch(() => null), new Promise(resolve => setTimeout(() => resolve('unresponsive'), 1000))]);
    report({stage, structure, pageErrors, forbiddenRequests, bootRequests, bootResponses, failedRequests});
    throw error;
  } finally {
    await context.close(); await browser.close();
  }
}
main().catch(error => {
  // Library operation/error category only; never print arbitrary browser console data.
  const message = String(error.message || '');
  const category = /Target page, context or browser has been closed/i.test(message) ? 'target-closed'
    : /Timeout|timed out/i.test(message) ? 'timeout'
    : /crash/i.test(message) ? 'crashed'
    : /Protocol error/i.test(message) ? 'protocol-error' : 'other';
  const operation = /^[A-Za-z]+\.[A-Za-z]+:/.exec(message)?.[0] || null;
  process.stderr.write(JSON.stringify({error: error.name, category, operation}) + '\n');
  process.exitCode = 1;
});
