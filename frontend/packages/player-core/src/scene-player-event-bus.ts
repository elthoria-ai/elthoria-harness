import { Observable } from 'rxjs';

import type { ScenePlayerExtensionEvent } from './scene-player-extension';

export interface ScenePlayerEventBus {
  readonly events$: Observable<ScenePlayerExtensionEvent>;
  emit(event: ScenePlayerExtensionEvent): void;
}
