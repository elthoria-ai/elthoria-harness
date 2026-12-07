import { EMPTY, of, Subject, Subscription } from 'rxjs';

import { createInitialScenePlayerViewModel, ScenePlayerStateStore, ScenePlayerStateStorePort } from './scene-player-state-store';
import { ScenePlayerStateProjection } from './scene-player-state-projection';
import { ScenePlayerRuntimeService } from './scene-player-runtime';
import { ScenePlayerRuntimeDependencies } from './scene-player-runtime-dependencies.model';
import {
  ScenePlayerRoute,
  ScenePlayerRuntimeHost
} from './scene-player-runtime.model';

describe('ScenePlayerRuntimeService', () => {
  it('publishes idle, running, and stopped lifecycle states', () => {
    const store: ScenePlayerStateStorePort = {
      state$: EMPTY,
      snapshot: createInitialScenePlayerViewModel(),
      patch: () => undefined,
      sync: () => undefined
    };
    const loadProviders = jasmine.createSpy('loadProviders');
    const runtime = new ScenePlayerRuntimeService(
      {
        mediaLoadController: { state$: EMPTY, destroy: () => undefined },
        mediaGenerationController: { state$: EMPTY, destroy: () => undefined },
        mediaProviderController: {
          state$: EMPTY,
          destroy: () => undefined,
          load: loadProviders
        },
        mediaPlaybackWorkflowController: { state$: EMPTY, destroy: () => undefined },
        activityWorkflowController: { state$: EMPTY, destroy: () => undefined },
        journalWorkflowController: { state$: EMPTY, destroy: () => undefined },
        mediaPreferencesWorkflowController: { state$: EMPTY, destroy: () => undefined },
        mediaDetailController: { state$: EMPTY, destroy: () => undefined },
        selectionController: { state$: EMPTY, destroy: () => undefined },
        storyAdvanceWorkflowController: { state$: EMPTY, scenes$: EMPTY, destroy: () => undefined },
        experienceLoadWorkflowController: {
          state$: EMPTY,
          scenes$: EMPTY,
          destroy: () => undefined,
          loadRoute: () => undefined
        },
        integrationWorkflowController: {
          manifestState$: EMPTY,
          integrationState$: EMPTY,
          destroy: () => undefined
        },
        sessionImportWorkflowController: { state$: EMPTY, destroy: () => undefined },
        playbackFragmentWorkflowController: {
          subscribe: () => Subscription.EMPTY
        }
      } as unknown as ScenePlayerRuntimeDependencies,
      new ScenePlayerStateProjection(store)
    );
    const states: string[] = [];
    const subscription = runtime.lifecycle$.subscribe(state => states.push(state));
    const route = {
      paramMap: of({ get: () => null })
    } as ScenePlayerRoute;
    const host = {
      openPendingMediaAsset: () => undefined,
      publishScenes: () => undefined,
      handleSessionImport: () => undefined,
      playbackFragmentWorkflowContext: () => ({}) as never
    } as ScenePlayerRuntimeHost;

    runtime.start(route, {}, host);
    runtime.stop();
    runtime.stop();

    expect(states).toEqual(['idle', 'running', 'stopped']);
    expect(loadProviders).toHaveBeenCalledTimes(1);
    subscription.unsubscribe();
  });

  it('loads, projects, refreshes, and destroys the optional travel workflow', () => {
    const experienceState$ = new Subject<any>();
    const storyScenes$ = new Subject<any[]>();
    const travelState$ = new Subject<any>();
    const loadTravel = jasmine.createSpy('loadTravel').and.returnValue(true);
    const destroyTravel = jasmine.createSpy('destroyTravel');
    const store = new ScenePlayerStateStore();
    const dependencies = {
      mediaLoadController: { state$: EMPTY, destroy: () => undefined },
      mediaGenerationController: { state$: EMPTY, destroy: () => undefined },
      mediaProviderController: { state$: EMPTY, destroy: () => undefined, load: () => undefined },
      mediaPlaybackWorkflowController: { state$: EMPTY, destroy: () => undefined },
      activityWorkflowController: { state$: EMPTY, destroy: () => undefined },
      journalWorkflowController: { state$: EMPTY, destroy: () => undefined },
      mediaPreferencesWorkflowController: { state$: EMPTY, destroy: () => undefined },
      mediaDetailController: { state$: EMPTY, destroy: () => undefined },
      selectionController: { state$: EMPTY, destroy: () => undefined },
      storyAdvanceWorkflowController: {
        state$: EMPTY,
        scenes$: storyScenes$,
        destroy: () => undefined
      },
      experienceLoadWorkflowController: {
        state$: experienceState$,
        scenes$: EMPTY,
        destroy: () => undefined,
        loadRoute: () => undefined
      },
      integrationWorkflowController: {
        manifestState$: EMPTY,
        integrationState$: EMPTY,
        destroy: () => undefined
      },
      sessionImportWorkflowController: { state$: EMPTY, destroy: () => undefined },
      playbackFragmentWorkflowController: { subscribe: () => Subscription.EMPTY },
      travelWorkflowController: {
        state$: travelState$,
        load: loadTravel,
        plan: () => false,
        cancel: () => false,
        destroy: destroyTravel
      }
    } as unknown as ScenePlayerRuntimeDependencies;
    const runtime = new ScenePlayerRuntimeService(
      dependencies,
      new ScenePlayerStateProjection(store)
    );
    const route = { paramMap: of({ get: () => null }) } as ScenePlayerRoute;
    const host = {
      openPendingMediaAsset: () => undefined,
      publishScenes: () => undefined,
      handleSessionImport: () => undefined,
      playbackFragmentWorkflowContext: () => ({}) as never
    } as ScenePlayerRuntimeHost;

    runtime.start(route, {}, host);
    experienceState$.next({
      loading: false,
      refreshing: false,
      simulationId: 42
    });
    travelState$.next({ loading: true, mutating: false });

    expect(loadTravel).toHaveBeenCalledOnceWith(42);
    expect(store.snapshot.simulationId).toBe(42);
    expect(store.snapshot.travel.loading).toBeTrue();

    storyScenes$.next([]);
    expect(loadTravel).toHaveBeenCalledTimes(2);

    runtime.stop();
    expect(destroyTravel).toHaveBeenCalledTimes(1);
  });
});
