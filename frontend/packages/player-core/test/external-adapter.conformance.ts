import {
  ELTHORIA_PLAYER_CORE_API_VERSION,
  ELTHORIA_PLAYER_CORE_VERSION,
  ElthoriaJsonValue,
  ElthoriaPlayerUiContribution,
  MediaAsset,
  SCENE_EVENT_EXPORT_SCHEMA_VERSION,
  SceneEventExport,
  SceneEventExportOptions,
  SceneExperience,
  SceneExperienceEvent,
  SceneExperienceEventPage,
  SceneExportFormat,
  SceneIntegrationAdapterContract,
  SceneIntegrationManifest,
  SceneJournalEntry,
  SceneMediaPlaybackState,
  SceneMediaPreferences,
  ScenePlaybackCheckpoint,
  ScenePlayerIntegrationRegistry,
  ScenePlayerViewModel,
  ScenePlayerWorldClockState,
  ScenePlayerWorldOverview,
  SceneSessionExport,
  SceneSessionExportOptions
} from '@elthoria/player-core';
import {
  ELTHORIA_PLAYER_PLUGIN_API_VERSION,
  ELTHORIA_PLAYER_PLUGIN_STATE_API_VERSION,
  ElthoriaPlayerPluginRegistry,
  ElthoriaPlayerPluginStateStore,
  defineElthoriaSystemModule
} from '@elthoria/player-core/plugin';
import {
  TrustedElthoriaPlayerPluginLoader,
  createElthoriaPlayerPluginAllowlist
} from '@elthoria/player-core/plugin-host';
import {
  TrustedElthoriaPlayerPluginUiHostController,
  createInitialElthoriaPlayerPluginUiHostState
} from '@elthoria/player-core/plugin-host';
import type {
  ElthoriaPlayerPluginUiCommandHost,
  ElthoriaPlayerPluginUiHostOptions,
  ElthoriaPlayerPluginUiHostState
} from '@elthoria/player-core/plugin-host';
import {
  WORLD_SIMULATION_COMMAND_API_VERSION,
  WorldSimulationCommandPort
} from '@elthoria/world-simulation-api/command-api';
import {
  WORLD_SIMULATION_READ_API_VERSION,
  WorldSimulationReadPort
} from '@elthoria/world-simulation-api/read-api';
import { of } from 'rxjs';

type SceneMediaContractSurface = {
  experience: SceneExperience;
  playbackCheckpoint: ScenePlaybackCheckpoint;
  eventPage: SceneExperienceEventPage;
  integrationManifest: SceneIntegrationManifest;
  sessionExport: SceneSessionExport;
  sessionExportOptions: SceneSessionExportOptions;
  experienceEvent: SceneExperienceEvent;
  eventExport: SceneEventExport;
  eventExportOptions: SceneEventExportOptions;
  mediaPreferences: SceneMediaPreferences;
  mediaPlaybackState: SceneMediaPlaybackState;
  mediaAsset: MediaAsset;
};

const sceneMediaContractSurface: SceneMediaContractSurface | null = null;
void sceneMediaContractSurface;
const sceneEventExportSchemaVersion: 'scene-event-export.v1' =
  SCENE_EVENT_EXPORT_SCHEMA_VERSION;
void sceneEventExportSchemaVersion;

const adapter = {
  exportStory: () => undefined,
  copyStory: async () => true,
  exportCurrentScene: () => undefined,
  exportSceneEvents: () => undefined,
  copySceneEvents: async () => true,
  copyScene: async () => true,
  copySceneLink: async () => true,
  loadIntegrationManifest: () => {
    throw new Error('Reference adapter does not provide a remote manifest.');
  },
  exportIntegrationManifest: () => undefined,
  copyIntegrationManifest: async () => true,
  sessionOptions: () => {
    throw new Error('Reference adapter does not persist sessions.');
  },
  exportSession: () => undefined,
  copySession: async () => true,
  parseSession: () => {
    throw new Error('Reference adapter does not parse sessions.');
  },
  copyMediaAsset: async () => true,
  copyMediaAssetLink: async () => true,
  copyMediaManifest: async () => true,
  downloadMediaManifest: () => true
} satisfies SceneIntegrationAdapterContract;

const scene = {
  schemaVersion: 'scene-experience/v1',
  week: 4,
  index: 0,
  cast: [{ id: 'guide', name: 'The Guide' }],
  motivations: {},
  turns: [],
  worldChanges: [],
  characterChanges: [],
  groupChanges: [],
  placeChanges: [],
  sourceRefs: [],
  tension: 0.3,
  visibility: 0.8,
  media: { cues: [] }
} satisfies SceneExperience;
const media = {
  id: 'scene-cover',
  kind: 'image',
  name: 'Road at dusk',
  source: 'external-host',
  status: 'ready',
  tags: ['scene'],
  metadata: {}
} satisfies MediaAsset;
const mediaPreferences = {
  showOptionalMedia: true,
  soundEnabled: true,
  reducedMotion: false
} satisfies SceneMediaPreferences;
const mediaPlaybackState = {
  cueFailures: {},
  shelfFailures: {}
} satisfies SceneMediaPlaybackState;
const journalEntry = {
  sceneKey: 'external:week-4:scene-0',
  bookmarked: true,
  note: 'Remember the road at dusk.'
} satisfies SceneJournalEntry;
const activityEvent = {
  schemaVersion: 'scene-experience-event/v1',
  id: 'event-4-0',
  type: 'scene.completed',
  subject: 'Road at dusk',
  simulationId: 7,
  week: 4,
  sceneIndex: 0,
  data: scene
} satisfies SceneExperienceEvent;
const exportFormat: SceneExportFormat = 'markdown';
const worldClock = {
  status: 'ready',
  clock: {
    simulationId: 7,
    gameId: 3,
    name: 'The Ashen March',
    currentWeek: 4,
    season: 'SUMMER',
    simulationStatus: 'ACTIVE',
    chaosFactor: 7,
    metrics: {
      activeAgents: 5,
      activeRumors: 3,
      activeSecrets: 1
    }
  },
  refreshing: false
} satisfies ScenePlayerWorldClockState;
const worldOverview = {
  schemaVersion: 'elthoria.scene-player-world-overview.v1',
  simulationId: 7,
  name: 'The Ashen March',
  week: 4,
  season: 'SUMMER',
  realm: null,
  macro: {
    warPrevalence: 0.3,
    faminePressure: 0.2,
    plaguePressure: 0.1,
    tradeConnectivity: 0.6
  },
  partyReputation: 0.75,
  location: {
    regionId: 'north-reach',
    regionLabel: 'North Reach',
    settlementId: 'greyhaven',
    settlementLabel: 'Greyhaven',
    hexCoordinate: '1,2'
  },
  travel: null,
  activityCounts: {
    activeAgents: 5,
    activeSituations: 2,
    activeRumors: 3,
    activeSecrets: 1,
    loreObjects: 4
  },
  map: {
    regionCount: 1,
    settlementCount: 1,
    regions: []
  },
  oracle: {
    chaosFactor: 7,
    activeConcepts: [],
    thisWeeksDecrees: []
  },
  latestWeek: null
} satisfies ScenePlayerWorldOverview;

const packageVersion: '0.6.0' = ELTHORIA_PLAYER_CORE_VERSION;
const apiVersion: 1 = ELTHORIA_PLAYER_CORE_API_VERSION;
const uiPayload: ElthoriaJsonValue = {
  source: 'external-host',
  options: ['inspect', 1, true, null]
};
const uiContribution = {
  id: 'example.rules.inspect',
  kind: 'action',
  placement: 'scene-command-panel',
  label: 'Inspect rules',
  order: 10,
  action: {
    kind: 'command',
    commandId: 'example.rules.inspect',
    payload: uiPayload
  }
} satisfies ElthoriaPlayerUiContribution;
const integrations = new ScenePlayerIntegrationRegistry();
const unregister = integrations.register({
  id: 'example.external-system',
  label: 'Example external system',
  capabilities: ['story-export', 'session-export', 'media-sharing'],
  adapter
});

unregister();
void packageVersion;
void apiVersion;
void uiPayload;
void uiContribution;
void scene;
void media;
void mediaPreferences;
void mediaPlaybackState;
void journalEntry;
void activityEvent;
void exportFormat;
void worldClock;
void worldOverview;

const readPort = {} as WorldSimulationReadPort;
const commandPort = {} as WorldSimulationCommandPort;
const pluginStateStore: ElthoriaPlayerPluginStateStore = {
  read: () => undefined,
  write: () => undefined,
  remove: () => undefined
};
const pluginRegistry = new ElthoriaPlayerPluginRegistry({
  viewModel$: of({} as ScenePlayerViewModel),
  events$: of({ type: 'stopped' }),
  registerCommand: () => () => undefined,
  registerExtension: () => () => undefined,
  registerIntegration: () => () => undefined
}, {
  pluginState: {
    apiVersion: ELTHORIA_PLAYER_PLUGIN_STATE_API_VERSION,
    store: pluginStateStore
  },
  worldSimulation: {
    read: readPort,
    command: commandPort,
    readApiVersion: WORLD_SIMULATION_READ_API_VERSION,
    commandApiVersion: WORLD_SIMULATION_COMMAND_API_VERSION
  }
});
const trustedLoader = new TrustedElthoriaPlayerPluginLoader(
  pluginRegistry,
  [],
  createElthoriaPlayerPluginAllowlist([])
);
const systemModule = defineElthoriaSystemModule({
  manifest: {
    schemaVersion: 'elthoria.player-plugin.v1',
    id: 'example.rules',
    name: 'Example rules',
    version: '1.0.0',
    kind: 'system-module',
    requirements: {
      playerCoreApiVersion: 1,
      pluginApiVersion: ELTHORIA_PLAYER_PLUGIN_API_VERSION,
      pluginStateApiVersion: ELTHORIA_PLAYER_PLUGIN_STATE_API_VERSION,
      worldSimulationReadApiVersion: WORLD_SIMULATION_READ_API_VERSION,
      worldSimulationCommandApiVersion: WORLD_SIMULATION_COMMAND_API_VERSION
    },
    contributions: {
      commands: ['example.rules.inspect'],
      uiContributions: [uiContribution]
    }
  },
  setup: context => {
    const worldRead: WorldSimulationReadPort = context.worldSimulation.read;
    const worldCommand: WorldSimulationCommandPort =
      context.worldSimulation.command;
    const stateWrite = context.state?.set('world:7', { counter: 1 });
    void worldRead;
    void worldCommand;
    void stateWrite;
  }
});

void pluginRegistry;
void trustedLoader;
void systemModule;

const initialUiHostState: ElthoriaPlayerPluginUiHostState =
  createInitialElthoriaPlayerPluginUiHostState();
const uiHost = {} as ElthoriaPlayerPluginUiCommandHost;
const uiHostOptions: ElthoriaPlayerPluginUiHostOptions = {
  catalog: [],
  trustPolicy: createElthoriaPlayerPluginAllowlist([]),
  autoloadIds: []
};
const uiHostController = new TrustedElthoriaPlayerPluginUiHostController(
  uiHost,
  uiHostOptions
);
void initialUiHostState;
void uiHostController;
