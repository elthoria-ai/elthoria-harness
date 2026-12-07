import { BehaviorSubject, Observable } from 'rxjs';

import { ScenePlayerViewModel } from './scene-player-contracts.model';
import { createInitialScenePlayerViewModel } from './scene-player-state-factory';
import { ScenePlayerStatePersistence } from './scene-player-state-persistence';

export { createInitialScenePlayerViewModel } from './scene-player-state-factory';

export interface ScenePlayerStateStorePort {
  readonly state$: Observable<ScenePlayerViewModel>;
  readonly snapshot: ScenePlayerViewModel;
  patch(partial: Partial<ScenePlayerViewModel>): void;
  sync(viewModel: ScenePlayerViewModel): void;
}

export class ScenePlayerStateStore implements ScenePlayerStateStorePort {
  private readonly subject: BehaviorSubject<ScenePlayerViewModel>;

  readonly state$: Observable<ScenePlayerViewModel>;

  constructor(private readonly persistence?: ScenePlayerStatePersistence) {
    const initial = createInitialScenePlayerViewModel();
    const restored = persistence?.load();
    this.subject = new BehaviorSubject<ScenePlayerViewModel>({
      ...initial,
      ...(restored ?? {})
    });
    this.state$ = this.subject.asObservable();
  }

  get snapshot(): ScenePlayerViewModel {
    return this.subject.value;
  }

  patch(partial: Partial<ScenePlayerViewModel>): void {
    this.publish({
      ...this.snapshot,
      ...partial
    });
  }

  /**
   * Compatibility entrypoint for hosts that still own mutable view fields.
   * Identical snapshots are ignored so a host cannot create a feedback loop.
   */
  sync(viewModel: ScenePlayerViewModel): void {
    const current = this.snapshot;
    const keys = Object.keys(current) as Array<keyof ScenePlayerViewModel>;
    if (keys.every(key => current[key] === viewModel[key])) {
      return;
    }
    this.publish({ ...viewModel });
  }

  private publish(viewModel: ScenePlayerViewModel): void {
    this.subject.next(viewModel);
    this.persistence?.save(viewModel);
  }
}
