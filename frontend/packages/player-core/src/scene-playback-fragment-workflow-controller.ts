import { Subscription } from 'rxjs';

import { SceneExperience } from './scene/scene-experience.model';
import {
  ScenePlaybackFragmentWorkflowContext,
  ScenePlayerRoute
} from './scene-player-runtime.model';

export interface ScenePlaybackFragmentSelection {
  sceneIndex: number;
  mediaAssetKey?: string;
}

export interface ScenePlaybackFragmentRoutePort {
  resolveFragment(
    fragment: string | undefined,
    scenes: SceneExperience[]
  ): ScenePlaybackFragmentSelection;
  mediaAssetKeyForFragment(fragment?: string): string | undefined;
}

export interface ScenePlaybackFragmentSelectionPort {
  setPendingSceneFragment(fragment?: string): void;
}

export interface ScenePlaybackFragmentMediaDetailPort {
  setPendingAssetKey(assetKey?: string): void;
}

/**
 * Framework-neutral deep-link fragment workflow for scene playback.
 *
 * Hosts supply route resolution and state ports while the workflow keeps
 * selection and media-detail fragments synchronized with the active scene.
 */
export class ScenePlaybackFragmentWorkflowController {
  constructor(
    private readonly route: ScenePlaybackFragmentRoutePort,
    private readonly selection: ScenePlaybackFragmentSelectionPort,
    private readonly mediaDetail: ScenePlaybackFragmentMediaDetailPort
  ) {}

  mediaAssetKeyForFragment(fragment?: string): string | undefined {
    return this.route.mediaAssetKeyForFragment(fragment);
  }

  sceneIndexForFragment(
    fragment: string | undefined,
    scenes: SceneExperience[]
  ): number {
    return this.route.resolveFragment(fragment, scenes).sceneIndex;
  }

  subscribe(
    route: ScenePlayerRoute,
    contextFactory: () => ScenePlaybackFragmentWorkflowContext
  ): Subscription {
    return route.fragment?.subscribe(fragment => {
      this.apply(fragment || undefined, contextFactory());
    }) || new Subscription();
  }

  apply(
    fragment: string | undefined,
    context: ScenePlaybackFragmentWorkflowContext
  ): void {
    const fragmentSelection = this.route.resolveFragment(
      fragment,
      context.scenes
    );
    this.selection.setPendingSceneFragment(fragment);
    this.mediaDetail.setPendingAssetKey(fragmentSelection.mediaAssetKey);

    const selectedAssetKey = context.selectedMediaAsset
      ? context.selectedMediaAsset.id || context.selectedMediaAsset.name
      : undefined;
    if (
      context.selectedMediaAsset &&
      selectedAssetKey !== fragmentSelection.mediaAssetKey
    ) {
      context.closeMediaDetail(false);
    }
    if (!context.loading) {
      context.applyScene(fragmentSelection.sceneIndex);
    }
  }
}