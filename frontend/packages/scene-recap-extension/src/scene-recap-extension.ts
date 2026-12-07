import {
  ELTHORIA_PLAYER_CORE_API_VERSION
} from '@elthoria/player-core';
import type {
  ScenePlayerViewModel
} from '@elthoria/player-core';
import {
  ELTHORIA_PLAYER_PLUGIN_API_VERSION,
  ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION,
  defineElthoriaPlayerPlugin
} from '@elthoria/player-core/plugin';

export const SCENE_PLAYER_SCENE_RECAP_PLUGIN_ID =
  'elthoria.first-party.scene-recap';

export const SCENE_PLAYER_SCENE_RECAP_PLUGIN_VERSION = '1.0.0';

export const SCENE_PLAYER_SCENE_RECAP_COMMAND_ID =
  'elthoria.scene-recap.describe-current';

export const SCENE_PLAYER_SCENE_RECAP_CONTRIBUTION_ID =
  'elthoria.scene-recap.footer-action';

const NO_SCENE_RECAP = 'No scene is currently loaded.';

export function createScenePlayerSceneRecap(
  viewModel: ScenePlayerViewModel
): string {
  const scene = viewModel.scene;
  if (!scene) {
    return NO_SCENE_RECAP;
  }

  const title = scene.title?.trim() || 'Untitled scene';
  const location = scene.locationName?.trim();
  const scenario = scene.scenario?.trim();
  const cast = scene.cast
    .map(member => member.name?.trim() ?? '')
    .filter(name => name.length > 0);

  return [
    asSentence(`Scene recap: ${title}`),
    location ? asSentence(`Location: ${location}`) : '',
    scenario ? asSentence(`Situation: ${scenario}`) : '',
    cast.length > 0 ? asSentence(`Cast: ${cast.join(', ')}`) : ''
  ].filter(part => part.length > 0).join(' ');
}

function asSentence(value: string): string {
  return /[.!?…]$/.test(value) ? value : `${value}.`;
}

export const SCENE_PLAYER_SCENE_RECAP_PLUGIN = defineElthoriaPlayerPlugin({
  manifest: {
    schemaVersion: ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION,
    id: SCENE_PLAYER_SCENE_RECAP_PLUGIN_ID,
    name: 'Scene recap',
    version: SCENE_PLAYER_SCENE_RECAP_PLUGIN_VERSION,
    kind: 'extension',
    description:
      'Summarizes the current scene through the trusted Play command surface.',
    requirements: {
      playerCoreApiVersion: ELTHORIA_PLAYER_CORE_API_VERSION,
      pluginApiVersion: ELTHORIA_PLAYER_PLUGIN_API_VERSION
    },
    contributions: {
      commands: [SCENE_PLAYER_SCENE_RECAP_COMMAND_ID],
      uiContributions: [
        {
          id: SCENE_PLAYER_SCENE_RECAP_CONTRIBUTION_ID,
          placement: 'scene-footer-actions',
          kind: 'action',
          label: 'Summarize this scene',
          description:
            'Show a concise recap of the current scene, location, situation, and cast.',
          action: {
            kind: 'command',
            commandId: SCENE_PLAYER_SCENE_RECAP_COMMAND_ID
          }
        }
      ]
    }
  },
  setup(context) {
    let recap = NO_SCENE_RECAP;
    const subscription = context.viewModel$.subscribe(viewModel => {
      recap = createScenePlayerSceneRecap(viewModel);
    });

    context.registerCommand<void, string>({
      id: SCENE_PLAYER_SCENE_RECAP_COMMAND_ID,
      description: 'Return a deterministic summary of the current scene.',
      execute: () => recap
    });

    return () => subscription.unsubscribe();
  }
});
