'use strict';
// Test-only browser protocol. Serves production-source fixture assets, NEVER mocks/proxies an API.
const fs = require('node:fs');
const http = require('node:http');
const path = require('node:path');
const readline = require('node:readline');
const { isIP } = require('node:net');
const game = path.resolve(process.env.ELTHORIA_GAME_DIR || path.resolve(__dirname, '../../../elthroia-game'));
const { chromium } = require(require.resolve('playwright', { paths: [path.join(game, 'campaign-builder-test')] }));
const fixture = path.resolve(process.argv[2] || '');
const artifacts = path.resolve(process.argv[3] || '');
if (require.main === module) {
  if (!process.argv[2] || !process.argv[3]) throw new Error('Expected built fixture and owned artifact directory');
  for (const name of ['index.html', 'main.js']) if (!fs.statSync(path.join(fixture, name)).isFile()) throw new Error('Missing fixture ' + name);
}
const send = value => process.stdout.write(JSON.stringify(value) + '\n');
function localOrigin(value) {
  const url = new URL(value);
  if (url.protocol !== 'http:' || url.username || url.password || url.pathname !== '/' || url.search || url.hash
    || !((isIP(url.hostname) === 4 && url.hostname.startsWith('127.')) || url.hostname === '[::1]')) {
    throw new Error('Only explicit local API origins are allowed');
  }
  return url.origin;
}
async function main() {
  const frontend = path.join(game, 'elthoria-app/src/main/frontend');
  const rx = require(require.resolve('rxjs', {paths:[frontend]}));
  const { WorldNarrativeCandidateMcpReadSource, WorldDecisionWorkbenchMcpReadSource } = require(path.join(frontend,'packages/world-simulation-api/dist/reasoning-api.cjs'));
  const server = http.createServer((request, response) => {
    const names = { '/': 'index.html', '/index.html': 'index.html', '/main.js': 'main.js' };
    const name = names[request.url];
    if (!name) { response.statusCode = 404; response.end('No API fixture exists here'); return; }
    response.setHeader('Content-Type', name.endsWith('.js') ? 'text/javascript' : 'text/html');
    response.end(fs.readFileSync(path.join(fixture, name)));
  });
  await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
  const origin = 'http://127.0.0.1:' + server.address().port;
  let browser;
  try {
    browser = await chromium.launch({ headless: true, args: ['--disable-gpu'],
      ...(process.env.ELTHORIA_BROWSER_EXECUTABLE ? { executablePath: process.env.ELTHORIA_BROWSER_EXECUTABLE } : {}) });
    const page = await browser.newPage();
    const pageErrors = [];
    const nonGetWorldRequests = [];
    page.on('pageerror', error => pageErrors.push(error.message));
    page.on('request', request => {
      if(new URL(request.url()).pathname.startsWith('/api/world-sim/') && request.method()!=='GET') {
        nonGetWorldRequests.push(request.method());
      }
    });
    await page.goto(origin);
    await page.waitForFunction(() => window.tacticalFixture || window.tacticalFixtureError);
    const failure = await page.evaluate(() => window.tacticalFixtureError);
    if (failure) throw new Error(failure);
    await page.waitForSelector('.grid-cell');
    const fixtureKind = await page.evaluate(() => window.tacticalFixture.kind || 'production-class-html-sass-with-host-ports');
    const state = async () => ({ snapshot: await page.evaluate(() => window.tacticalFixture.persistedSnapshot()),
      entityCells: await page.locator('.grid-cell.entity').evaluateAll(cells => cells.map(cell => ({
        x: Number(cell.dataset.x), y: Number(cell.dataset.y) }))), pageErrors });
    send({ ready: true, origin, browser: browser.version(), fakeApi: false, fixture: fixtureKind });
    const lines = readline.createInterface({ input: process.stdin, crlfDelay: Infinity });
    const pendingTools = new Map(); let toolSequence = 0;
    // A live test transport: the parent resolves each request through installed Kompile.
    // This listener can receive replies while the sequential operation awaits the SDK.
    lines.on('line', line => {
      let reply; try {reply=JSON.parse(line);} catch {return;}
      const observer = pendingTools.get(reply.bridgeReply);
      if (observer) {pendingTools.delete(reply.bridgeReply);observer.next(reply.result);observer.complete();}
    });
    const mcpTransport = {callTool(name,args) {return new rx.Observable(observer => {
      if (!['get_world_story_candidates','get_world_decisions'].includes(name)) {observer.error(new Error('Tool outside reasoning read allowlist'));return;}
      const requestId=++toolSequence; pendingTools.set(requestId,observer);
      const timeout=setTimeout(()=>observer.error(new Error('Live reasoning MCP transport timed out')),120000);
      send({kind:'reasoning_tool_request',requestId,name,args});
      return ()=>{clearTimeout(timeout);pendingTools.delete(requestId);};
    });}};
    for await (const line of lines) {
      if (line.length > 1_000_000) throw new Error('Oversized UI frame');
      const command = JSON.parse(line);
      if (Object.prototype.hasOwnProperty.call(command,'bridgeReply')) continue;
      try {
        let result;
        if (command.op === 'inspect_decisions_mcp') {
          const source = new WorldDecisionWorkbenchMcpReadSource({transport:mcpTransport});
          // Decision MCP returns the direct DTO, NOT the candidateSet wrapper.
          result = {workbench:await rx.firstValueFrom(source.read(command.scope))};
        } else if (command.op === 'inspect_decisions_http') {
          const apiBaseUrl=localOrigin(command.apiBaseUrl);
          if(apiBaseUrl===origin) throw new Error('Decision API cannot be the asset server');
          await page.evaluate(args=>{window.tacticalBoardHost.inspectDecisions(args.scope,args.apiBaseUrl);},
            {scope:command.scope,apiBaseUrl});
          await page.waitForFunction(scope=>{
            const state=window.tacticalBoardHost.decisionInspectionState();
            return state.scope?.campaignId===scope.campaignId && state.scope?.simulationId===scope.simulationId
              && (state.status==='ready'||state.status==='error');
          },command.scope,{timeout:120000});
          const inspection=await page.evaluate(()=>window.tacticalBoardHost.decisionInspectionState());
          if(inspection.status!=='ready') throw new Error('Decision HTTP inspection failed: '+String(inspection.error?.code||'read error'));
          const renderedCounts={};
          for(const [key,selector] of Object.entries({choices:'.decision-choice',consequences:'.decision-consequence',
            treeNodes:'.decision-tree-node',terminalRisks:'.decision-risk'})) {
            renderedCounts[key]=await page.locator('#decision-inspector '+selector).count();
          }
          const panelText=await page.locator('#decision-inspector').innerText();
          const first=inspection.workbench.choices[0];
          result={workbench:inspection.workbench,renderedCounts,nonGetWorldRequests,
            renderedProvenance:{knowledge:!!first && panelText.includes(first.visibility.playerKnowledge),
              revealLevel:!!first && panelText.includes(first.visibility.revealLevel),
              evidenceLabels:!!first && first.visibility.evidenceLabels.length>0
                && first.visibility.evidenceLabels.every(label=>panelText.includes(label))}};
        } else if(command.op === 'decision_http_status') {
          const apiBaseUrl=localOrigin(command.apiBaseUrl);
          result=await page.evaluate(async args=>{
            const url=args.apiBaseUrl+'/api/world-sim/'+encodeURIComponent(args.simulationId)+'/decision-workbench?campaignId='+encodeURIComponent(args.campaignId);
            const response=await fetch(url);return {status:response.status};
          },{apiBaseUrl,simulationId:command.simulationId,campaignId:command.campaignId});
        } else if (command.op === 'inspect_candidates_mcp') {
          const source = new WorldNarrativeCandidateMcpReadSource({transport:mcpTransport});
          result = {candidateSet:await rx.firstValueFrom(source.candidates(command.scope,command.limit))};
        } else if (command.op === 'inspect_candidates_http') {
          const apiBaseUrl=localOrigin(command.apiBaseUrl);
          if(apiBaseUrl===origin) throw new Error('Candidate API cannot be the asset server');
          const candidateSet=await page.evaluate(args=>window.tacticalBoardHost.inspectCandidates(args.scope,args.limit,args.apiBaseUrl),
            {scope:command.scope,limit:command.limit,apiBaseUrl});
          result={candidateSet,renderedCount:await page.locator('#candidate-inspector .candidate').count()};
        } else if(command.op === 'candidate_http_status') {
          const apiBaseUrl=localOrigin(command.apiBaseUrl);
          result=await page.evaluate(async args=>{
            const url=args.apiBaseUrl+'/api/world-sim/'+encodeURIComponent(args.simulationId)+'/story-candidates?campaignId='+encodeURIComponent(args.campaignId)+'&limit='+encodeURIComponent(args.limit);
            const response=await fetch(url);return {status:response.status};
          },{apiBaseUrl,simulationId:command.simulationId,campaignId:command.campaignId,limit:command.limit});
        } else if (command.op === 'connect') {
          const apiBaseUrl = localOrigin(command.apiBaseUrl);
          if (apiBaseUrl === origin) throw new Error('API must be the actual Elthoria child, not this asset server');
          await page.evaluate(args => window.tacticalFixture.connect(args.savedGridId, args.campaignId, args.apiBaseUrl),
            { savedGridId: command.savedGridId, campaignId: command.campaignId, apiBaseUrl });
          result = await state();
        } else if (command.op === 'refresh') {
          await page.evaluate(() => window.tacticalFixture.refresh()); result = await state();
        } else if (command.op === 'snapshot') result = await state();
        else if (command.op === 'prepare_move') {
          result = await page.evaluate(args => {
            const fixture = window.tacticalFixture;
            const before = JSON.stringify(fixture.persistedSnapshot());
            const count = fixture.intents.length;
            fixture.begin(args.from.x, args.from.y); fixture.drop(args.to.x, args.to.y);
            if (fixture.intents.length !== count + 1 || fixture.intents.at(-1).type !== 'move') throw new Error('View did not emit one move intent');
            if (JSON.stringify(fixture.persistedSnapshot()) !== before) throw new Error('View optimistically mutated canonical state');
            return { intent: fixture.intents.at(-1), snapshot: fixture.persistedSnapshot() };
          }, { from: command.from, to: command.to });
        } else if (command.op === 'submit_move') {
          const receipt = await page.evaluate(args => window.tacticalFixture.persistMove(args.intent, args.commandId),
            { intent: command.intent, commandId: command.commandId });
          result = { receipt, ...(await state()) };
        } else if (command.op === 'revision_probe') {
          const apiBaseUrl = localOrigin(command.apiBaseUrl);
          result = await page.evaluate(async args => {
            const snapshot = window.tacticalFixture.persistedSnapshot();
            const actor = snapshot.subjects[0];
            const response = await fetch(args.apiBaseUrl + '/api/tactical-boards/' + snapshot.savedGridId + '/commands', {
              method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify({
                schemaVersion: 'elthoria.tactical-board-command.v1', campaignId: snapshot.campaignId,
                expectedRevision: args.expectedRevision, commandId: args.commandId, type: 'move',
                subjectId: actor.id, from: actor.position, to: args.to }) });
            const body = await response.json();
            return { status: response.status, code: body.code };
          }, { apiBaseUrl, expectedRevision: command.expectedRevision, commandId: command.commandId, to: command.to });
        } else if (command.op === 'capture') {
          fs.mkdirSync(artifacts, { recursive: true });
          const screenshot = path.join(artifacts, 'live-tactical-board.png');
          await page.screenshot({ path: screenshot, fullPage: true }); result = { screenshot, ...(await state()) };
        } else if (command.op === 'close') {
          await page.evaluate(() => window.tacticalFixture.destroy());
          send({ id: command.id, ok: true, result: { closed: true } }); lines.close(); break;
        } else throw new Error('Unknown UI qualification operation');
        send({ id: command.id, ok: true, result });
      } catch (error) { send({ id: command.id, ok: false, error: error.message }); }
    }
  } finally {
    if (browser) await browser.close();
    server.closeAllConnections(); await new Promise(resolve => server.close(resolve));
  }
}
module.exports = { localOrigin };
if (require.main === module) main().catch(error => { process.stderr.write(String(error.stack || error) + '\n'); process.exitCode = 1; });
