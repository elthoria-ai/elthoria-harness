import { Observable } from 'rxjs';

export type ScenePlayerLifecycleState = 'idle' | 'running' | 'stopped';

export interface ScenePlayerLifecyclePort {
  readonly lifecycle$: Observable<ScenePlayerLifecycleState>;
}
