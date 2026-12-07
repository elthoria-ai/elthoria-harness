import {
  ScenePlayerCommandRegistry,
  ScenePlayerCommandRegistryOptions
} from './scene-player-command-registry';

describe('ScenePlayerCommandRegistry', () => {
  it('registers, lists, executes and unregisters commands', async () => {
    const registry = new ScenePlayerCommandRegistry();

    const dispose = registry.register<{ value: number }, number>({
      id: 'math.double',
      description: 'Double a value',
      execute: ({ value }) => value * 2
    });

    expect(registry.size).toBe(1);
    expect(registry.list()).toEqual([
      { id: 'math.double', description: 'Double a value' }
    ]);
    await expectAsync(registry.execute('math.double', { value: 4 })).toBeResolvedTo(8);

    dispose();

    expect(registry.size).toBe(0);
    expect(registry.list()).toEqual([]);
    await expectAsync(registry.execute('math.double', { value: 4 }))
      .toBeRejectedWithError('Player command "math.double" is not registered.');
  });

  it('keeps stale registration disposers from removing replacements', async () => {
    const registry = new ScenePlayerCommandRegistry();
    const disposeOriginal = registry.register({
      id: 'replaceable',
      execute: () => 'original'
    });

    expect(registry.unregister('replaceable')).toBeTrue();
    registry.register({
      id: 'replaceable',
      execute: () => 'replacement'
    });

    disposeOriginal();

    expect(await registry.execute('replaceable', undefined)).toBe('replacement');
  });

  it('supports asynchronous command handlers', async () => {
    const registry = new ScenePlayerCommandRegistry();

    registry.register({
      id: 'async.value',
      execute: async (value: string) => value.toUpperCase()
    });

    await expectAsync(registry.execute('async.value', 'ready')).toBeResolvedTo('READY');
  });

  it('rejects invalid and duplicate registrations', () => {
    const registry = new ScenePlayerCommandRegistry();

    expect(() => registry.register({
      id: ' ',
      execute: () => undefined
    })).toThrowError('Player commands require a non-empty id.');

    expect(() => registry.register({
      id: 'missing-handler',
      execute: undefined as never
    })).toThrowError('Player command "missing-handler" requires an execute handler.');

    registry.register({
      id: 'duplicate',
      execute: () => undefined
    });

    expect(() => registry.register({
      id: 'duplicate',
      execute: () => undefined
    })).toThrowError('Player command "duplicate" is already registered.');
  });

  it('reports handler failures and rethrows them without blocking the caller', async () => {
    const errors: Array<{
      error: unknown;
      commandId: string;
      payload: unknown;
    }> = [];
    const options: ScenePlayerCommandRegistryOptions = {
      onError: (error, commandId, payload) => errors.push({ error, commandId, payload })
    };
    const registry = new ScenePlayerCommandRegistry(options);
    const failure = new Error('command failed');

    registry.register({
      id: 'failing',
      execute: () => {
        throw failure;
      }
    });

    await expectAsync(registry.execute('failing', { source: 'test' }))
      .toBeRejectedWithError('command failed');
    expect(errors).toEqual([
      { error: failure, commandId: 'failing', payload: { source: 'test' } }
    ]);
  });

  it('can unregister unknown commands and clear all registrations', () => {
    const registry = new ScenePlayerCommandRegistry();

    expect(registry.unregister('unknown')).toBeFalse();
    registry.register({ id: 'one', execute: () => undefined });
    registry.register({ id: 'two', execute: () => undefined });

    registry.clear();

    expect(registry.size).toBe(0);
    expect(registry.unregister('one')).toBeFalse();
  });
});
