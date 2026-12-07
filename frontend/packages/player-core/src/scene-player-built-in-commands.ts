import { SceneMediaCue } from './scene/scene-experience.model';
import { ScenePlayerCommandPort } from './scene-player-ports.model';
import {
  ScenePlayerCommandRegistry
} from './scene-player-command-registry';

export const SCENE_PLAYER_BUILTIN_COMMAND_IDS = {
  selectScene: 'player.select-scene',
  generateMedia: 'player.generate-media',
  continueStory: 'player.continue-story',
  toggleSceneEventPolling: 'player.toggle-scene-event-polling',
  loadSceneEvents: 'player.load-scene-events',
  toggleBookmark: 'player.toggle-bookmark',
  saveNote: 'player.save-note',
  setOptionalMediaEnabled: 'player.set-optional-media-enabled',
  setSoundEnabled: 'player.set-sound-enabled',
  setReducedMotion: 'player.set-reduced-motion',
  resetMediaPreferences: 'player.reset-media-preferences'
} as const;

export type ScenePlayerBuiltinCommandId =
  typeof SCENE_PLAYER_BUILTIN_COMMAND_IDS[keyof typeof SCENE_PLAYER_BUILTIN_COMMAND_IDS];

export interface ScenePlayerBuiltinCommandPayloadMap {
  'player.select-scene': { index: number; syncRoute?: boolean };
  'player.generate-media': SceneMediaCue;
  'player.continue-story': undefined;
  'player.toggle-scene-event-polling': { enabled: boolean };
  'player.load-scene-events': undefined;
  'player.toggle-bookmark': undefined;
  'player.save-note': { note: string };
  'player.set-optional-media-enabled': { enabled: boolean };
  'player.set-sound-enabled': { enabled: boolean };
  'player.set-reduced-motion': { enabled: boolean };
  'player.reset-media-preferences': undefined;
}

type ScenePlayerBuiltinCommands = Pick<
  ScenePlayerCommandPort,
  | 'selectScene'
  | 'generateMedia'
  | 'continueStory'
  | 'toggleSceneEventPolling'
  | 'loadSceneEvents'
  | 'toggleBookmark'
  | 'saveNote'
  | 'setOptionalMediaEnabled'
  | 'setSoundEnabled'
  | 'setReducedMotion'
  | 'resetMediaPreferences'
>;

export function registerScenePlayerBuiltinCommands(
  registry: ScenePlayerCommandRegistry,
  commands: ScenePlayerBuiltinCommands
): () => void {
  const registrations: Array<() => void> = [];

  try {
    registrations.push(registry.register<
      ScenePlayerBuiltinCommandPayloadMap['player.select-scene'],
      ReturnType<ScenePlayerBuiltinCommands['selectScene']>
    >({
      id: SCENE_PLAYER_BUILTIN_COMMAND_IDS.selectScene,
      description: 'Select a scene by index.',
      execute: ({ index, syncRoute }) => commands.selectScene(index, syncRoute)
    }));
    registrations.push(registry.register<
      ScenePlayerBuiltinCommandPayloadMap['player.generate-media'],
      ReturnType<ScenePlayerBuiltinCommands['generateMedia']>
    >({
      id: SCENE_PLAYER_BUILTIN_COMMAND_IDS.generateMedia,
      description: 'Generate media for a scene cue.',
      execute: cue => commands.generateMedia(cue)
    }));
    registrations.push(registry.register<
      ScenePlayerBuiltinCommandPayloadMap['player.continue-story'],
      ReturnType<ScenePlayerBuiltinCommands['continueStory']>
    >({
      id: SCENE_PLAYER_BUILTIN_COMMAND_IDS.continueStory,
      description: 'Advance the current solo story.',
      execute: () => commands.continueStory()
    }));
    registrations.push(registry.register<
      ScenePlayerBuiltinCommandPayloadMap['player.toggle-scene-event-polling'],
      ReturnType<ScenePlayerBuiltinCommands['toggleSceneEventPolling']>
    >({
      id: SCENE_PLAYER_BUILTIN_COMMAND_IDS.toggleSceneEventPolling,
      description: 'Enable or disable scene event polling.',
      execute: ({ enabled }) => commands.toggleSceneEventPolling(enabled)
    }));
    registrations.push(registry.register<
      ScenePlayerBuiltinCommandPayloadMap['player.load-scene-events'],
      ReturnType<ScenePlayerBuiltinCommands['loadSceneEvents']>
    >({
      id: SCENE_PLAYER_BUILTIN_COMMAND_IDS.loadSceneEvents,
      description: 'Load the current scene events.',
      execute: () => commands.loadSceneEvents()
    }));
    registrations.push(registry.register<
      ScenePlayerBuiltinCommandPayloadMap['player.toggle-bookmark'],
      ReturnType<ScenePlayerBuiltinCommands['toggleBookmark']>
    >({
      id: SCENE_PLAYER_BUILTIN_COMMAND_IDS.toggleBookmark,
      description: 'Toggle the current scene bookmark.',
      execute: () => commands.toggleBookmark()
    }));
    registrations.push(registry.register<
      ScenePlayerBuiltinCommandPayloadMap['player.save-note'],
      ReturnType<ScenePlayerBuiltinCommands['saveNote']>
    >({
      id: SCENE_PLAYER_BUILTIN_COMMAND_IDS.saveNote,
      description: 'Save a note for the current scene.',
      execute: ({ note }) => commands.saveNote(note)
    }));
    registrations.push(registry.register<
      ScenePlayerBuiltinCommandPayloadMap['player.set-optional-media-enabled'],
      ReturnType<ScenePlayerBuiltinCommands['setOptionalMediaEnabled']>
    >({
      id: SCENE_PLAYER_BUILTIN_COMMAND_IDS.setOptionalMediaEnabled,
      description: 'Enable or disable optional media.',
      execute: ({ enabled }) => commands.setOptionalMediaEnabled(enabled)
    }));
    registrations.push(registry.register<
      ScenePlayerBuiltinCommandPayloadMap['player.set-sound-enabled'],
      ReturnType<ScenePlayerBuiltinCommands['setSoundEnabled']>
    >({
      id: SCENE_PLAYER_BUILTIN_COMMAND_IDS.setSoundEnabled,
      description: 'Enable or disable player sound.',
      execute: ({ enabled }) => commands.setSoundEnabled(enabled)
    }));
    registrations.push(registry.register<
      ScenePlayerBuiltinCommandPayloadMap['player.set-reduced-motion'],
      ReturnType<ScenePlayerBuiltinCommands['setReducedMotion']>
    >({
      id: SCENE_PLAYER_BUILTIN_COMMAND_IDS.setReducedMotion,
      description: 'Enable or disable reduced motion.',
      execute: ({ enabled }) => commands.setReducedMotion(enabled)
    }));
    registrations.push(registry.register<
      ScenePlayerBuiltinCommandPayloadMap['player.reset-media-preferences'],
      ReturnType<ScenePlayerBuiltinCommands['resetMediaPreferences']>
    >({
      id: SCENE_PLAYER_BUILTIN_COMMAND_IDS.resetMediaPreferences,
      description: 'Reset player media preferences.',
      execute: () => commands.resetMediaPreferences()
    }));
  } catch (error) {
    registrations.reverse().forEach(dispose => dispose());
    throw error;
  }

  return () => registrations
    .slice()
    .reverse()
    .forEach(dispose => dispose());
}