import { Observable } from 'rxjs';

import { MediaAsset } from './media/media-asset.model';
import { SceneExperience } from './scene/scene-experience.model';
import { SceneSessionTransferState } from './scene-player-port-contracts.model';
import { ScenePlayerLifecyclePort } from './scene-player-lifecycle';

export interface ScenePlaybackFragmentWorkflowContext {
  scenes: SceneExperience[];
  selectedSceneIndex: number;
  selectedMediaAsset?: MediaAsset;
  loading: boolean;
  applyScene: (sceneIndex: number) => void;
  closeMediaDetail: (syncRoute: boolean) => void;
}

/**
 * Minimal route surface required by the reusable player runtime.
 *
 * Angular's ActivatedRoute is one implementation; embedded hosts can provide
 * any route source that exposes fragment and parameter-map observables.
 */
export interface ScenePlayerRouteParamMap {
  get(name: string): string | null;
}

export interface ScenePlayerRoute {
  readonly fragment?: Observable<string | null>;
  readonly paramMap: Observable<ScenePlayerRouteParamMap>;
}

export interface ScenePlayerRuntimeCallbacks {
  onMediaLoaded?: () => void;
  onScenes?: (scenes: SceneExperience[]) => void;
}

export interface ScenePlayerRuntimeHost {
  openPendingMediaAsset(): void;
  publishScenes(scenes: SceneExperience[], callbacks: ScenePlayerRuntimeCallbacks): void;
  handleSessionImport(state: SceneSessionTransferState): void;
  playbackFragmentWorkflowContext(): ScenePlaybackFragmentWorkflowContext;
}

export interface ScenePlayerRuntimePort extends ScenePlayerLifecyclePort {
  start(
    route: ScenePlayerRoute,
    callbacks: ScenePlayerRuntimeCallbacks,
    host: ScenePlayerRuntimeHost
  ): void;
  stop(): void;
}
