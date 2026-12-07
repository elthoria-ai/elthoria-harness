import { ScenePlayerStatePersistence } from './scene-player-state-persistence';
import {
  createInitialScenePlayerViewModel,
  ScenePlayerStateStore
} from './scene-player-state-store';

describe('ScenePlayerStateStore', () => {
  it('restores a host snapshot before publishing state and persists updates', () => {
    const restored = {
      ...createInitialScenePlayerViewModel(),
      selectedSceneIndex: 2
    };
    const saved: number[] = [];
    let loadCalls = 0;
    const persistence: ScenePlayerStatePersistence = {
      load: () => {
        loadCalls++;
        return restored;
      },
      save: viewModel => saved.push(viewModel.selectedSceneIndex)
    };

    const store = new ScenePlayerStateStore(persistence);

    expect(loadCalls).toBe(1);
    expect(store.snapshot.selectedSceneIndex).toBe(2);

    store.patch({ selectedSceneIndex: 3 });

    expect(saved).toEqual([3]);
  });

  it('does not persist identical compatibility snapshots', () => {
    const saved: number[] = [];
    const store = new ScenePlayerStateStore({
      load: () => undefined,
      save: viewModel => saved.push(viewModel.selectedSceneIndex)
    });

    store.sync(store.snapshot);

    expect(saved).toEqual([]);
  });

  it('keeps the default in-memory behavior without persistence', () => {
    const store = new ScenePlayerStateStore();

    store.patch({ selectedSceneIndex: 1 });

    expect(store.snapshot.selectedSceneIndex).toBe(1);
  });
});
