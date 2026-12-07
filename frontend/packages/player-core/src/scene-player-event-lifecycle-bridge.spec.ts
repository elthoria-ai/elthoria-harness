import { of } from 'rxjs';

import { ScenePlayerEventLifecycleBridge } from './scene-player-event-lifecycle-bridge';
import { ScenePlayerViewModel } from './scene-player-contracts.model';
import { ScenePlayerExtensionRegistry } from './scene-player-extension';

describe('ScenePlayer event lifecycle bridge', () => {
  it('forwards player lifecycle events and session handling through the extension registry', () => {
    const events: string[] = [];
    const extensionRegistry = new ScenePlayerExtensionRegistry();
    extensionRegistry.register({
      id: 'event-recorder',
      onEvent: event => events.push(event.type)
    });
    const handleImport = jasmine.createSpy('handleImport');
    const bridge = new ScenePlayerEventLifecycleBridge({
      extensionRegistry,
      sessionService: { handleImport }
    });
    const onScenes = jasmine.createSpy('onScenes');
    const subscription = bridge.bindState(of({} as ScenePlayerViewModel));

    bridge.onStarted({} as any);
    bridge.onScenesLoaded([], { onScenes });
    const sessionState = {} as any;
    bridge.onSessionImported(sessionState);
    bridge.onStopped();

    expect(events).toEqual([
      'state-changed',
      'started',
      'scenes-loaded',
      'session-imported',
      'stopped'
    ]);
    expect(onScenes).toHaveBeenCalledWith([]);
    expect(handleImport).toHaveBeenCalledWith(sessionState);
    subscription.unsubscribe();
    extensionRegistry.clear();
  });
});
