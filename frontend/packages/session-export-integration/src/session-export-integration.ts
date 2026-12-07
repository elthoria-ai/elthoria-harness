import {
  ELTHORIA_PLAYER_CORE_API_VERSION
} from '@elthoria/player-core';
import {
  ELTHORIA_PLAYER_PLUGIN_API_VERSION,
  ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION,
  defineElthoriaPlayerPlugin
} from '@elthoria/player-core/plugin';
import type {
  ElthoriaPlayerPluginDefinition
} from '@elthoria/player-core/plugin';

export const SESSION_EXPORT_INTEGRATION_VERSION = '1.0.0';

export const SESSION_EXPORT_INTEGRATION_PLUGIN_ID =
  'elthoria.first-party.session-export';

export const COPY_CURRENT_SCENE_COMMAND_ID =
  'elthoria.session-export.copy-current-scene';

export const COPY_SESSION_COMMAND_ID =
  'elthoria.session-export.copy-session';

export const DOWNLOAD_SESSION_COMMAND_ID =
  'elthoria.session-export.download-session';

export const COPY_CURRENT_SCENE_CONTRIBUTION_ID =
  'elthoria.session-export.command-panel.copy-current-scene';

export const COPY_SESSION_CONTRIBUTION_ID =
  'elthoria.session-export.footer.copy-session';

export const DOWNLOAD_SESSION_CONTRIBUTION_ID =
  'elthoria.session-export.footer.download-session';

export interface SessionExportIntegrationHost {
  copyCurrentScene(): void | Promise<void>;
  copySession(): void | Promise<void>;
  exportSession(): void | Promise<void>;
}

export function createElthoriaSessionExportIntegration(
  host: SessionExportIntegrationHost
): ElthoriaPlayerPluginDefinition {
  assertHost(host);

  return defineElthoriaPlayerPlugin({
    manifest: {
      schemaVersion: ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION,
      id: SESSION_EXPORT_INTEGRATION_PLUGIN_ID,
      name: 'Session export',
      version: SESSION_EXPORT_INTEGRATION_VERSION,
      kind: 'integration',
      description:
        'Copies portable scene and session payloads or downloads a session bundle through a host-owned external-system transport.',
      requirements: {
        playerCoreApiVersion: ELTHORIA_PLAYER_CORE_API_VERSION,
        pluginApiVersion: ELTHORIA_PLAYER_PLUGIN_API_VERSION
      },
      contributions: {
        commands: [
          COPY_CURRENT_SCENE_COMMAND_ID,
          COPY_SESSION_COMMAND_ID,
          DOWNLOAD_SESSION_COMMAND_ID
        ],
        capabilities: [
          'external-system-export',
          'scene-payload-export',
          'session-export'
        ],
        uiContributions: [
          {
            id: COPY_CURRENT_SCENE_CONTRIBUTION_ID,
            kind: 'action',
            placement: 'scene-command-panel',
            label: 'Copy scene payload',
            description:
              'Copy the current scene as a portable payload for a journal, VTT, or automation tool.',
            ariaLabel: 'Copy the current scene payload for another system',
            order: 300,
            action: {
              kind: 'command',
              commandId: COPY_CURRENT_SCENE_COMMAND_ID
            }
          },
          {
            id: COPY_SESSION_CONTRIBUTION_ID,
            kind: 'action',
            placement: 'scene-footer-actions',
            label: 'Copy session',
            description:
              'Copy the complete portable session bundle through the configured host transport.',
            ariaLabel: 'Copy the complete session bundle',
            order: 300,
            action: {
              kind: 'command',
              commandId: COPY_SESSION_COMMAND_ID
            }
          },
          {
            id: DOWNLOAD_SESSION_CONTRIBUTION_ID,
            kind: 'action',
            placement: 'scene-footer-actions',
            label: 'Download session',
            description:
              'Download the complete session bundle for backup or import into another system.',
            ariaLabel: 'Download the complete session bundle',
            order: 310,
            action: {
              kind: 'command',
              commandId: DOWNLOAD_SESSION_COMMAND_ID
            }
          }
        ]
      }
    },
    setup(context) {
      context.registerCommand<void, string>({
        id: COPY_CURRENT_SCENE_COMMAND_ID,
        description: 'Copy the current portable scene payload.',
        execute: async () => {
          await host.copyCurrentScene();
          return 'Scene payload copied.';
        }
      });
      context.registerCommand<void, string>({
        id: COPY_SESSION_COMMAND_ID,
        description: 'Copy the complete portable session bundle.',
        execute: async () => {
          await host.copySession();
          return 'Session bundle copied.';
        }
      });
      context.registerCommand<void, string>({
        id: DOWNLOAD_SESSION_COMMAND_ID,
        description: 'Download the complete portable session bundle.',
        execute: async () => {
          await host.exportSession();
          return 'Session download started.';
        }
      });
    }
  });
}

function assertHost(
  host: SessionExportIntegrationHost
): asserts host is SessionExportIntegrationHost {
  if (!host || typeof host !== 'object') {
    throw new Error('The session export integration requires a host transport.');
  }

  const requiredMethods: readonly (keyof SessionExportIntegrationHost)[] = [
    'copyCurrentScene',
    'copySession',
    'exportSession'
  ];
  for (const method of requiredMethods) {
    if (typeof host[method] !== 'function') {
      throw new Error(
        `The session export integration host must implement ${method}().`
      );
    }
  }
}
