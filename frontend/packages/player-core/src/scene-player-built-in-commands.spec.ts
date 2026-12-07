import {
  registerScenePlayerBuiltinCommands,
  SCENE_PLAYER_BUILTIN_COMMAND_IDS
} from './scene-player-built-in-commands';
import { ScenePlayerCommandRegistry } from './scene-player-command-registry';

describe('registerScenePlayerBuiltinCommands', () => {
  it('publishes stable command ids that delegate to the player command port', async () => {
    const calls: string[] = [];
    const commands: Parameters<typeof registerScenePlayerBuiltinCommands>[1] = {
      selectScene: (index, syncRoute) => {
        calls.push(`select:${index}:${syncRoute}`);
        return undefined;
      },
      generateMedia: () => {
        calls.push('generate-media');
        return true;
      },
      continueStory: () => {
        calls.push('continue');
      },
      toggleSceneEventPolling: enabled => calls.push(`poll:${enabled}`),
      loadSceneEvents: () => calls.push('load-events'),
      toggleBookmark: () => {
        calls.push('bookmark');
        return 'saved';
      },
      saveNote: note => {
        calls.push(`note:${note}`);
        return 'saved';
      },
      setOptionalMediaEnabled: enabled => calls.push(`optional:${enabled}`),
      setSoundEnabled: enabled => calls.push(`sound:${enabled}`),
      setReducedMotion: enabled => calls.push(`motion:${enabled}`),
      resetMediaPreferences: () => calls.push('reset')
    };
    const registry = new ScenePlayerCommandRegistry();

    const dispose = registerScenePlayerBuiltinCommands(registry, commands);

    expect(registry.list().map(command => command.id)).toEqual([
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.selectScene,
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.generateMedia,
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.continueStory,
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.toggleSceneEventPolling,
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.loadSceneEvents,
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.toggleBookmark,
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.saveNote,
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.setOptionalMediaEnabled,
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.setSoundEnabled,
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.setReducedMotion,
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.resetMediaPreferences
    ]);

    await expectAsync(registry.execute(
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.selectScene,
      { index: 3, syncRoute: false }
    )).toBeResolvedTo(undefined);
    await expectAsync(registry.execute(
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.saveNote,
      { note: 'remember this' }
    )).toBeResolvedTo('saved');
    await expectAsync(registry.execute(
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.continueStory,
      undefined
    )).toBeResolvedTo(undefined);

    expect(calls).toEqual([
      'select:3:false',
      'note:remember this',
      'continue'
    ]);

    dispose();

    expect(registry.size).toBe(0);
  });

  it('rolls back partial registration when a built-in id is already occupied', () => {
    const registry = new ScenePlayerCommandRegistry();
    registry.register({
      id: SCENE_PLAYER_BUILTIN_COMMAND_IDS.saveNote,
      execute: () => undefined
    });

    const commands: Parameters<typeof registerScenePlayerBuiltinCommands>[1] = {
      selectScene: () => undefined,
      generateMedia: () => true,
      continueStory: () => undefined,
      toggleSceneEventPolling: () => undefined,
      loadSceneEvents: () => undefined,
      toggleBookmark: () => undefined,
      saveNote: () => undefined,
      setOptionalMediaEnabled: () => undefined,
      setSoundEnabled: () => undefined,
      setReducedMotion: () => undefined,
      resetMediaPreferences: () => undefined
    };

    expect(() => registerScenePlayerBuiltinCommands(registry, commands))
      .toThrowError('Player command "player.save-note" is already registered.');
    expect(registry.list().map(command => command.id)).toEqual([
      SCENE_PLAYER_BUILTIN_COMMAND_IDS.saveNote
    ]);
  });
});