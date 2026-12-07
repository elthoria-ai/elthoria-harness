import {
  createInitialScenePlayerViewModel
} from '@elthoria/player-core';
import type {
  ElthoriaPlayerPluginDefinition
} from '@elthoria/player-core/plugin';
import {
  SCENE_PLAYER_SCENE_RECAP_COMMAND_ID,
  SCENE_PLAYER_SCENE_RECAP_CONTRIBUTION_ID,
  SCENE_PLAYER_SCENE_RECAP_PLUGIN,
  SCENE_PLAYER_SCENE_RECAP_PLUGIN_ID,
  SCENE_PLAYER_SCENE_RECAP_PLUGIN_VERSION,
  createScenePlayerSceneRecap
} from '@elthoria/scene-recap-extension';

const plugin: ElthoriaPlayerPluginDefinition =
  SCENE_PLAYER_SCENE_RECAP_PLUGIN;

const recap: string = createScenePlayerSceneRecap(
  createInitialScenePlayerViewModel()
);

const identity: readonly string[] = [
  SCENE_PLAYER_SCENE_RECAP_PLUGIN_ID,
  SCENE_PLAYER_SCENE_RECAP_PLUGIN_VERSION,
  SCENE_PLAYER_SCENE_RECAP_COMMAND_ID,
  SCENE_PLAYER_SCENE_RECAP_CONTRIBUTION_ID
];

void plugin.manifest;
void plugin.setup;
void recap;
void identity;
