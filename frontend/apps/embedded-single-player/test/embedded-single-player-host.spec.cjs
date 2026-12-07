'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { pathToFileURL } = require('node:url');
const test = require('node:test');
const { firstValueFrom, of, Subject } = require('rxjs');

const exampleRoot = path.resolve(__dirname, '..');

async function loadHost() {
  return import(pathToFileURL(
    path.join(exampleRoot, 'dist', 'embedded-single-player-host.js')
  ).href);
}

function commandResult(command, title = 'Command complete') {
  return {
    command,
    title,
    lines: ['The injected transport handled the command.'],
    chips: [],
    error: false,
    text: title
  };
}

function createDependencies(overrides = {}) {
  const calls = {
    games: [],
    commands: [],
    whispers: [],
    worldSummaries: [],
    worldAdvances: []
  };
  const adapter = {};
  const dependencies = {
    expectedPlayerApiVersion: 1,
    worldResolver: {
      findPrimary(gameId) {
        calls.games.push(gameId);
        return of({
          schemaVersion: 1,
          gameId,
          simulationId: 41,
          name: 'The Ember March',
          simulationStatus: 'RUNNING'
        });
      }
    },
    commandTransport: {
      catalog: () => of([{
        name: '/look',
        usage: '/look',
        description: 'Inspect the scene.',
        argOptions: []
      }]),
      run(simulationId, command) {
        calls.commands.push([simulationId, command]);
        return of(commandResult(command));
      },
      whisper(simulationId, coordinate) {
        calls.whispers.push([simulationId, coordinate]);
        return of(commandResult('/whisper', coordinate));
      }
    },
    integration: {
      id: 'example.external-system',
      label: 'Example external system',
      capabilities: ['story-export', 'media-sharing'],
      adapter
    },
    worldSimulation: {
      read: {
        list: () => of([]),
        summary(simulationId) {
          calls.worldSummaries.push(simulationId);
          return of({
            schemaVersion: 'elthoria.world-simulation-summary.v1',
            id: simulationId,
            gameId: 7,
            name: 'The Ember March',
            currentWeek: 4,
            season: 'SPRING',
            status: 'RUNNING',
            primary: true
          });
        },
        overview: () => {
          throw new Error('Overview is not used by the host fixture.');
        },
        latestWeek: () => of(null)
      },
      command: {
        create: () => {
          throw new Error('Create is not used by the host fixture.');
        },
        advance(simulationId, input) {
          calls.worldAdvances.push([simulationId, input.weeks]);
          return of({
            schemaVersion: 'elthoria.world-simulation-advance-result.v1',
            simulationId,
            fromWeek: 4,
            toWeek: 4 + (input.weeks ?? 1),
            weeks: []
          });
        },
        setPrimary: () => {
          throw new Error('Set-primary is not used by the host fixture.');
        },
        delete: () => {
          throw new Error('Delete is not used by the host fixture.');
        }
      },
      readApiVersion: 'elthoria.world-simulation-read-api.v1',
      commandApiVersion: 'elthoria.world-simulation-command-api.v1'
    },
    ...overrides
  };
  return { adapter, calls, dependencies };
}

test('external entrypoint composes the packaged quest workflow', () => {
  const source = fs.readFileSync(path.join(exampleRoot, 'src', 'main.ts'), 'utf8');
  const bundle = fs.readFileSync(path.join(exampleRoot, 'dist', 'main.js'), 'utf8');

  assert.match(source, /from '@elthoria\/quest-generation'/);
  assert.match(source, /WorldQuestGenerationWorkflowController/);
  assert.match(source, /questWorkflow\.materialize\(proposedQuest\)/);
  assert.doesNotMatch(source, /@app\/|src\/app\/|packages\/quest-generation\/src/);
  assert.match(bundle, /elthoria\.quest-hook\.v1/);
  assert.match(bundle, /external\.quest\.901/);
});

test('embeds package-owned launch, state, command, extension, and integration behavior', async () => {
  const { EmbeddedSinglePlayerHost } = await loadHost();
  const context = createDependencies();
  const host = new EmbeddedSinglePlayerHost(context.dependencies);
  const events = [];
  host.registerExtension({
    id: 'test-observer',
    onEvent: event => events.push(event.type)
  });

  assert.equal(host.launch(7), true);
  assert.deepEqual(context.calls.games, [7]);
  assert.equal(host.snapshot.launch.status, 'ready');
  assert.equal(host.snapshot.player.simulationId, 41);
  assert.equal(host.snapshot.player.loading, false);
  assert.equal(events.includes('started'), true);
  assert.equal(events.includes('state-changed'), true);

  assert.deepEqual(
    (await host.commandCatalog()).map(command => command.name),
    ['/look']
  );
  const result = await host.runCommand('/look');
  assert.equal(result.title, 'Command complete');
  assert.deepEqual(context.calls.commands, [[41, '/look']]);
  assert.equal(host.snapshot.lastCommand, result);

  const whisper = await host.whisper('12,9');
  assert.equal(whisper.title, '12,9');
  assert.deepEqual(context.calls.whispers, [[41, '12,9']]);

  assert.deepEqual(host.listIntegrations(), [{
    id: 'example.external-system',
    label: 'Example external system',
    capabilities: ['story-export', 'media-sharing']
  }]);
  assert.equal(host.integration('example.external-system'), context.adapter);

  await host.installPlugin({
    manifest: {
      schemaVersion: 'elthoria.player-plugin.v1',
      id: 'test.rules',
      name: 'Test rules',
      version: '1.0.0',
      kind: 'system-module',
      requirements: {
        playerCoreApiVersion: 1,
        pluginApiVersion: 1,
        worldSimulationReadApiVersion:
          'elthoria.world-simulation-read-api.v1',
        worldSimulationCommandApiVersion:
          'elthoria.world-simulation-command-api.v1'
      }
    },
    setup(pluginContext) {
      pluginContext.registerCommand({
        id: 'test.rules.advance',
        execute: ({ simulationId, weeks }) => firstValueFrom(
          pluginContext.worldSimulation.command.advance(simulationId, { weeks })
        )
      });
    }
  });
  assert.deepEqual(host.listPlugins().map(plugin => plugin.id), ['test.rules']);
  assert.equal((await host.worldSummary()).name, 'The Ember March');
  const advance = await host.executePluginCommand(
    'test.rules.advance',
    { simulationId: 41, weeks: 2 }
  );
  assert.equal(advance.toWeek, 6);
  assert.deepEqual(context.calls.worldSummaries, [41]);
  assert.deepEqual(context.calls.worldAdvances, [[41, 2]]);

  await host.destroy();
  assert.equal(events.at(-1), 'stopped');
  assert.deepEqual(host.listPlugins(), []);
  assert.deepEqual(host.listIntegrations(), []);
  assert.throws(
    () => host.launch(7),
    /embedded player host has been destroyed/
  );
});

test('does not project a command that completes after the host changes worlds', async () => {
  const { EmbeddedSinglePlayerHost } = await loadHost();
  const response = new Subject();
  const context = createDependencies({
    worldResolver: {
      findPrimary: gameId => of({
        schemaVersion: 1,
        gameId,
        simulationId: gameId * 10,
        name: `World ${gameId}`,
        simulationStatus: 'RUNNING'
      })
    },
    commandTransport: {
      catalog: () => of([]),
      run: () => response.asObservable(),
      whisper: () => of(commandResult('/whisper'))
    }
  });
  const host = new EmbeddedSinglePlayerHost(context.dependencies);

  host.launch(7);
  const pending = host.runCommand('/look');
  host.launch(8);
  response.next(commandResult('/look', 'Stale command'));
  response.complete();

  assert.equal((await pending).title, 'Stale command');
  assert.equal(host.snapshot.player.simulationId, 80);
  assert.equal(host.snapshot.lastCommand, undefined);
  await host.destroy();
});

test('rejects incompatible package API versions before touching host adapters', async () => {
  const { EmbeddedSinglePlayerHost } = await loadHost();
  const context = createDependencies({ expectedPlayerApiVersion: 2 });

  assert.throws(
    () => new EmbeddedSinglePlayerHost(context.dependencies),
    /expected 2, host supports 1/
  );
  assert.deepEqual(context.calls.games, []);
});

test('keeps commands unavailable when a campaign has no playable world', async () => {
  const { EmbeddedSinglePlayerHost } = await loadHost();
  const context = createDependencies({
    worldResolver: {
      findPrimary: () => of(null)
    }
  });
  const host = new EmbeddedSinglePlayerHost(context.dependencies);

  host.launch(7);

  assert.equal(host.snapshot.launch.status, 'not-found');
  assert.equal(host.snapshot.player.simulationId, undefined);
  assert.equal(
    host.snapshot.player.error,
    'No playable world is available for this campaign.'
  );
  await assert.rejects(
    host.runCommand('/look'),
    /Launch a playable world before executing commands/
  );
  await host.destroy();
});
