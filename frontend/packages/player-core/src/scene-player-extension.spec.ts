import {
  ScenePlayerExtensionEvent,
  ScenePlayerExtensionRegistry
} from './scene-player-extension';

describe('ScenePlayerExtensionRegistry', () => {
  it('registers extensions, emits events, and unregisters them', () => {
    const events: ScenePlayerExtensionEvent[] = [];
    const registry = new ScenePlayerExtensionRegistry();

    const unregister = registry.register({
      id: 'test-extension',
      onEvent: event => events.push(event)
    });

    registry.emit({ type: 'stopped' });

    expect(registry.size).toBe(1);
    expect(registry.list()).toEqual([{ id: 'test-extension' }]);
    expect(events).toEqual([{ type: 'stopped' }]);

    unregister();
    registry.emit({ type: 'stopped' });

    expect(registry.size).toBe(0);
    expect(events).toEqual([{ type: 'stopped' }]);
  });

  it('rejects empty and duplicate extension ids', () => {
    const registry = new ScenePlayerExtensionRegistry();

    expect(() => registry.register({
      id: ' ',
      onEvent: () => undefined
    })).toThrowError('Player extensions require a non-empty id.');

    registry.register({
      id: 'duplicate',
      onEvent: () => undefined
    });

    expect(() => registry.register({
      id: 'duplicate',
      onEvent: () => undefined
    })).toThrowError('Player extension "duplicate" is already registered.');
  });

  it('reports extension failures without interrupting other extensions', () => {
    const events: ScenePlayerExtensionEvent[] = [];
    const failure = new Error('extension failed');
    let reported: unknown;

    const registry = new ScenePlayerExtensionRegistry({
      onError: error => {
        reported = error;
      }
    });

    registry.register({
      id: 'failing',
      onEvent: () => {
        throw failure;
      }
    });
    registry.register({
      id: 'healthy',
      onEvent: event => events.push(event)
    });

    registry.emit({ type: 'stopped' });

    expect(reported).toBe(failure);
    expect(events).toEqual([{ type: 'stopped' }]);
  });

  it('publishes an independent event stream for host tooling', () => {
    const events: ScenePlayerExtensionEvent[] = [];
    const registry = new ScenePlayerExtensionRegistry();
    const subscription = registry.events$.subscribe(event => events.push(event));

    registry.emit({ type: 'stopped' });

    expect(events).toEqual([{ type: 'stopped' }]);
    subscription.unsubscribe();
  });
});
