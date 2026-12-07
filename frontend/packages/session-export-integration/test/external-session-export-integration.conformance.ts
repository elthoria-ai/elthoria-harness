import type {
  ElthoriaPlayerPluginDefinition
} from '@elthoria/player-core/plugin';
import {
  COPY_CURRENT_SCENE_COMMAND_ID,
  COPY_SESSION_COMMAND_ID,
  DOWNLOAD_SESSION_COMMAND_ID,
  SESSION_EXPORT_INTEGRATION_PLUGIN_ID,
  SESSION_EXPORT_INTEGRATION_VERSION,
  createElthoriaSessionExportIntegration
} from '@elthoria/session-export-integration';
import type {
  SessionExportIntegrationHost
} from '@elthoria/session-export-integration';

const host: SessionExportIntegrationHost = {
  copyCurrentScene: async () => undefined,
  copySession: async () => undefined,
  exportSession: () => undefined
};

const plugin: ElthoriaPlayerPluginDefinition =
  createElthoriaSessionExportIntegration(host);

const identity: readonly string[] = [
  SESSION_EXPORT_INTEGRATION_PLUGIN_ID,
  SESSION_EXPORT_INTEGRATION_VERSION,
  COPY_CURRENT_SCENE_COMMAND_ID,
  COPY_SESSION_COMMAND_ID,
  DOWNLOAD_SESSION_COMMAND_ID
];

void plugin.manifest;
void plugin.setup;
void identity;
