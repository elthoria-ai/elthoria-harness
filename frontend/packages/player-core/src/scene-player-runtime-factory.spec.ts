import { ScenePlayerStateProjection } from './scene-player-state-projection';
import { ScenePlayerRuntimeFactory } from './scene-player-runtime-factory';
import { ScenePlayerRuntimeFactoryDependencies } from './scene-player-runtime-dependencies.model';

describe('ScenePlayer runtime factory', () => {
  it('creates a runtime service from the reusable factory dependency contract', () => {
    const runtime = new ScenePlayerRuntimeFactory().create({
      stateProjection: {} as ScenePlayerStateProjection
    } as ScenePlayerRuntimeFactoryDependencies);
    const lifecycleStates: string[] = [];
    const subscription = runtime.lifecycle$.subscribe(state => lifecycleStates.push(state));

    expect(runtime).toBeDefined();
    expect(lifecycleStates).toEqual(['idle']);

    runtime.stop();
    expect(lifecycleStates).toEqual(['idle']);
    subscription.unsubscribe();
  });
});
