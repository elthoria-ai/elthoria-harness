import { SceneExperience } from './scene/scene-experience.model';
import {
  PlaySceneFragmentSelection,
  ScenePlaybackSelection
} from './scene-playback-selection';


export interface ScenePlaybackRouteSelectionPort {
  resolveFragment(
    fragment: string | undefined,
    scenes: SceneExperience[]
  ): PlaySceneFragmentSelection;
  mediaAssetKeyForFragment(fragment?: string): string | undefined;
  mediaDetailFragment(
    scene?: SceneExperience,
    assetKey?: string
  ): string | undefined;
}

/**
 * Framework-neutral route interpretation for scene playback.
 *
 * URL navigation is deliberately left to the host; this controller only
 * resolves and formats scene/media fragments.
 */
export class ScenePlaybackRouteController {
  constructor(
    private readonly selection: ScenePlaybackRouteSelectionPort = new ScenePlaybackSelection()
  ) {}

  resolveFragment(
    fragment: string | undefined,
    scenes: SceneExperience[]
  ): PlaySceneFragmentSelection {
    return this.selection.resolveFragment(fragment, scenes);
  }

  mediaAssetKeyForFragment(fragment?: string): string | undefined {
    return this.selection.mediaAssetKeyForFragment(fragment);
  }

  mediaDetailFragment(
    scene?: SceneExperience,
    assetKey?: string
  ): string | undefined {
    return this.selection.mediaDetailFragment(scene, assetKey);
  }
}