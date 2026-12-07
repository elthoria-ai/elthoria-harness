import {
  ELTHORIA_PLAYER_CORE_API_VERSION,
  PLAY_LAUNCH_TARGET_SCHEMA_VERSION,
  SceneIntegrationAdapterContract
} from '@elthoria/player-core';
import {
  createInitialWorldQuestGenerationState,
  ELTHORIA_QUEST_GENERATION_VERSION,
  WorldQuestGenerationState,
  WorldQuestGenerationWorkflowController,
  WorldQuestHook,
  WORLD_QUEST_HOOK_SCHEMA_VERSION
} from '@elthoria/quest-generation';
import {
  ELTHORIA_PLAYER_PLUGIN_API_VERSION,
  ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION,
  defineElthoriaSystemModule
} from '@elthoria/player-core/plugin';
import {
  WORLD_SIMULATION_COMMAND_API_VERSION,
  WorldSimulationCommandAdapter
} from '@elthoria/world-simulation-api/command-api';
import {
  WORLD_SIMULATION_READ_API_VERSION,
  WorldSimulationReadAdapter
} from '@elthoria/world-simulation-api/read-api';
import { firstValueFrom, of, throwError } from 'rxjs';

import { EmbeddedSinglePlayerHost } from './embedded-single-player-host';

declare const process: { stdout: { write(chunk: string): boolean } };

const EXTERNAL_QUEST_HOOK: WorldQuestHook = {
  schemaVersion: WORLD_QUEST_HOOK_SCHEMA_VERSION,
  id: 'external.observatory.1',
  title: 'The Missing Constellations',
  summary: 'Trace the stolen stars before the observatory lens goes dark.',
  questType: 'investigate',
  urgency: 0.72,
  risk: 0.43,
  magnitude: 0.61,
  giverAgentId: 'archivist-lyra',
  giverName: 'Archivist Lyra',
  targetAgentId: null,
  targetName: null,
  regionId: 'glass-observatory',
  regionName: 'The Glass Observatory',
  hexCoordinate: '12,9',
  objectiveKind: 'place',
  objectiveLabel: 'Western Lens',
  twist: 'The map recognizes the player.',
  twistSource: 'living world',
  lead: 'A single constellation still flickers in the west.',
  leadSource: 'star map',
  rewardHint: 'Access to the sealed archive',
  sourceKind: 'external-host',
  sourceId: 'observatory-demo',
  expiresInWeeks: 3
};

const integrationAdapter: SceneIntegrationAdapterContract = {
  exportStory: () => undefined,
  copyStory: async () => true,
  exportCurrentScene: () => undefined,
  exportSceneEvents: () => undefined,
  copySceneEvents: async () => true,
  copyScene: async () => true,
  copySceneLink: async () => true,
  loadIntegrationManifest: () => {
    throw new Error('The in-memory demo has no remote integration manifest.');
  },
  exportIntegrationManifest: () => undefined,
  copyIntegrationManifest: async () => true,
  sessionOptions: () => {
    throw new Error('The in-memory demo does not persist sessions.');
  },
  exportSession: () => undefined,
  copySession: async () => true,
  parseSession: () => {
    throw new Error('The in-memory demo does not import sessions.');
  },
  copyMediaAsset: async () => true,
  copyMediaAssetLink: async () => true,
  copyMediaManifest: async () => true,
  downloadMediaManifest: () => true
};

const worldRead = new WorldSimulationReadAdapter(
  {
    list: () => of([]),
    summary: simulationId => of({
      schemaVersion: 'elthoria.world-simulation-summary.v1',
      id: simulationId,
      gameId: 7,
      name: 'The Ember March',
      currentWeek: 4,
      season: 'SPRING',
      status: 'RUNNING',
      primary: true
    }),
    latestWeek: () => of(null)
  },
  {
    read: () => throwError(() => new Error('Overview is not used by this demo.'))
  }
);
const worldCommand = new WorldSimulationCommandAdapter({
  create: () => throwError(() => new Error('Create is not used by this demo.')),
  advance: (simulationId, command) => of({
    schemaVersion: 'elthoria.world-simulation-advance-result.v1',
    simulationId,
    fromWeek: 4,
    toWeek: 4 + command.weeks,
    weeks: []
  }),
  setPrimary: () =>
    throwError(() => new Error('Set-primary is not used by this demo.')),
  delete: () => throwError(() => new Error('Delete is not used by this demo.'))
});

const questWorkflow = new WorldQuestGenerationWorkflowController({
  generateHooks: (_simulationId, count = 5) => of([EXTERNAL_QUEST_HOOK].slice(0, count)),
  materializeHook: (_simulationId, hook) => of({
    schemaVersion: 'elthoria.quest-materialization-result.v1',
    threadId: 901,
    questKey: 'external.quest.901',
    title: hook.title,
    status: 'ongoing',
    objectiveKind: hook.objectiveKind,
    objectiveLabel: hook.objectiveLabel,
    objectiveHexCoordinate: hook.hexCoordinate,
    objectiveLoreObjectId: null
  })
});
let questState: WorldQuestGenerationState =
  createInitialWorldQuestGenerationState();
questWorkflow.state$.subscribe(state => questState = state);
questWorkflow.bindSimulation(41, 4);
questWorkflow.forge();
const proposedQuest = questState.hooks[0];
if (proposedQuest) {
  questWorkflow.materialize(proposedQuest);
}

const host = new EmbeddedSinglePlayerHost({
  expectedPlayerApiVersion: ELTHORIA_PLAYER_CORE_API_VERSION,
  worldResolver: {
    findPrimary: gameId => of({
      schemaVersion: PLAY_LAUNCH_TARGET_SCHEMA_VERSION,
      gameId,
      simulationId: 41,
      name: 'The Ember March',
      simulationStatus: 'RUNNING'
    })
  },
  commandTransport: {
    catalog: () => of([{
      name: '/look',
      usage: '/look',
      description: 'Inspect the current scene.',
      argOptions: []
    }]),
    run: (simulationId, command) => of({
      command,
      title: 'The road ahead',
      lines: [`Simulation ${simulationId} answers through the injected transport.`],
      chips: ['Continue'],
      error: false,
      text: 'The road ahead'
    }),
    whisper: (simulationId, coordinate) => of({
      command: '/whisper',
      title: coordinate,
      lines: [`Simulation ${simulationId} reveals a nearby rumor.`],
      chips: [],
      error: false,
      text: coordinate
    })
  },
  integration: {
    id: 'example.journal',
    label: 'Example journal bridge',
    capabilities: ['story-export', 'session-export', 'media-sharing'],
    adapter: integrationAdapter
  },
  worldSimulation: {
    read: worldRead,
    command: worldCommand,
    readApiVersion: WORLD_SIMULATION_READ_API_VERSION,
    commandApiVersion: WORLD_SIMULATION_COMMAND_API_VERSION
  }
});

await host.installPlugin(defineElthoriaSystemModule({
  manifest: {
    schemaVersion: ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION,
    id: 'example.rules',
    name: 'Example deterministic rules',
    version: '1.0.0',
    kind: 'system-module',
    requirements: {
      playerCoreApiVersion: ELTHORIA_PLAYER_CORE_API_VERSION,
      pluginApiVersion: ELTHORIA_PLAYER_PLUGIN_API_VERSION,
      worldSimulationReadApiVersion: WORLD_SIMULATION_READ_API_VERSION,
      worldSimulationCommandApiVersion: WORLD_SIMULATION_COMMAND_API_VERSION
    },
    contributions: {
      commands: ['example.rules.advance-week']
    }
  },
  setup: context => {
    context.registerCommand({
      id: 'example.rules.advance-week',
      description: 'Advance the current world through the negotiated command port.',
      execute: ({ simulationId, weeks }: {
        simulationId: number;
        weeks: number;
      }) => firstValueFrom(
        context.worldSimulation.command.advance(simulationId, { weeks })
      )
    });
  }
}));

const extensionEvents: string[] = [];
host.registerExtension({
  id: 'example.telemetry',
  onEvent: event => extensionEvents.push(event.type)
});

host.launch(7);
const catalog = await host.commandCatalog();
const result = await host.runCommand('/look');
const world = await host.worldSummary();
const advance = await host.executePluginCommand<
  { simulationId: number; weeks: number },
  { toWeek: number }
>('example.rules.advance-week', {
  simulationId: host.snapshot.player.simulationId as number,
  weeks: 1
});

process.stdout.write(JSON.stringify({
  simulationId: host.snapshot.player.simulationId,
  launchStatus: host.snapshot.launch.status,
  commands: catalog.map(command => command.name),
  commandTitle: result.title,
  world: world.name,
  advancedToWeek: advance.toWeek,
  plugins: host.listPlugins().map(plugin => plugin.id),
  integrations: host.listIntegrations().map(integration => integration.id),
  questPackageVersion: ELTHORIA_QUEST_GENERATION_VERSION,
  questHookSchema: WORLD_QUEST_HOOK_SCHEMA_VERSION,
  materializedQuest: questState.materialized?.questKey,
  extensionEvents
}, null, 2) + '\n');

questWorkflow.destroy();
await host.destroy();
