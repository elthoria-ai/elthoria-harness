import { ScenePlayerEventLifecycleBridge } from './scene-player-event-lifecycle-bridge';
import { ScenePlayerHostAdapter } from './scene-player-host-adapter';
import { ScenePlayerHostRuntimeController } from './scene-player-host-runtime-controller';
import { ScenePlayerRuntimeCallbacks, ScenePlayerRuntimeHost, ScenePlayerRuntimePort, ScenePlayerRoute } from './scene-player-runtime.model';
import { ScenePlayerStateStorePort } from './scene-player-state-store';

describe('ScenePlayer host runtime controller', () => {
  it('assembles runtime callbacks and host bridges before starting', () => {
    const runtime = {
      start: jasmine.createSpy('start'),
      stop: jasmine.createSpy('stop')
    } as unknown as Pick<ScenePlayerRuntimePort, 'start' | 'stop'>;
    const host: ScenePlayerRuntimeHost = {
      openPendingMediaAsset: jasmine.createSpy('openPendingMediaAsset'),
      publishScenes: jasmine.createSpy('publishScenes'),
      handleSessionImport: jasmine.createSpy('handleSessionImport'),
      playbackFragmentWorkflowContext: jasmine.createSpy('playbackFragmentWorkflowContext')
    };
    let importedStateHandler: (state: any) => void = () => undefined;
    const createRuntimeHost = jasmine.createSpy('createRuntimeHost').and.callFake(
      (handler: (state: any) => void) => {
        importedStateHandler = handler;
        return host;
      }
    );
    const hostAdapter = { createRuntimeHost } as unknown as Pick<ScenePlayerHostAdapter, 'createRuntimeHost'>;
    const eventLifecycleBridge = {
      onScenesLoaded: jasmine.createSpy('onScenesLoaded'),
      onSessionImported: jasmine.createSpy('onSessionImported'),
      onStarted: jasmine.createSpy('onStarted'),
      onStopped: jasmine.createSpy('onStopped')
    } as unknown as Pick<
      ScenePlayerEventLifecycleBridge,
      'onScenesLoaded' | 'onSessionImported' | 'onStarted' | 'onStopped'
    >;
    const stateStore = {
      patch: jasmine.createSpy('patch')
    } as unknown as Pick<ScenePlayerStateStorePort, 'patch'>;
    const controller = new ScenePlayerHostRuntimeController({
      runtime,
      hostAdapter,
      eventLifecycleBridge,
      stateStore
    });
    const route = {} as ScenePlayerRoute;
    const callbacks: ScenePlayerRuntimeCallbacks = {
      onMediaLoaded: jasmine.createSpy('onMediaLoaded'),
      onScenes: jasmine.createSpy('onScenes')
    };

    controller.start(route, callbacks);

    const startArgs = (runtime.start as jasmine.Spy).calls.mostRecent().args;
    expect(startArgs[0]).toBe(route);
    expect(startArgs[2]).toBe(host);
    expect(createRuntimeHost).toHaveBeenCalled();
    expect(eventLifecycleBridge.onStarted).toHaveBeenCalledWith(route);

    const wrappedCallbacks = startArgs[1] as ScenePlayerRuntimeCallbacks;
    const scenes: any[] = [];
    wrappedCallbacks.onScenes?.(scenes);
    expect(eventLifecycleBridge.onScenesLoaded).toHaveBeenCalledWith(scenes, callbacks);
    expect(callbacks.onScenes).not.toHaveBeenCalled();

    const sessionState = {} as any;
    importedStateHandler(sessionState);
    expect(eventLifecycleBridge.onSessionImported).toHaveBeenCalledWith(sessionState);
  });

  it('stops runtime, disables polling, and emits stopped after cleanup', () => {
    const runtime = {
      start: jasmine.createSpy('start'),
      stop: jasmine.createSpy('stop')
    } as unknown as Pick<ScenePlayerRuntimePort, 'start' | 'stop'>;
    const stateStore = {
      patch: jasmine.createSpy('patch')
    } as unknown as Pick<ScenePlayerStateStorePort, 'patch'>;
    const eventLifecycleBridge = {
      onScenesLoaded: jasmine.createSpy('onScenesLoaded'),
      onSessionImported: jasmine.createSpy('onSessionImported'),
      onStarted: jasmine.createSpy('onStarted'),
      onStopped: jasmine.createSpy('onStopped')
    } as unknown as Pick<
      ScenePlayerEventLifecycleBridge,
      'onScenesLoaded' | 'onSessionImported' | 'onStarted' | 'onStopped'
    >;
    const hostAdapter = {
      createRuntimeHost: jasmine.createSpy('createRuntimeHost')
    } as unknown as Pick<ScenePlayerHostAdapter, 'createRuntimeHost'>;
    const controller = new ScenePlayerHostRuntimeController({
      runtime,
      hostAdapter,
      eventLifecycleBridge,
      stateStore
    });

    controller.stop();

    expect(runtime.stop).toHaveBeenCalled();
    expect(stateStore.patch).toHaveBeenCalledWith({ sceneEventPolling: false });
    expect(eventLifecycleBridge.onStopped).toHaveBeenCalled();
  });
});
