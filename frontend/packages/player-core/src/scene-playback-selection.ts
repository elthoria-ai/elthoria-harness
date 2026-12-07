import { SceneExperience } from './scene/scene-experience.model';

export interface PlaySceneFragmentSelection {
  sceneIndex: number;
  mediaAssetKey?: string;
}

/**
 * Framework-neutral scene and media fragment selection helpers.
 */
export class ScenePlaybackSelection {
  sceneKey(scene?: SceneExperience): string | undefined {
    return scene
      ? scene.id || `${scene.week}:${scene.index}`
      : undefined;
  }

  sceneIndexForKey(
    sceneKey: string | undefined,
    scenes: SceneExperience[]
  ): number {
    if (!sceneKey) {
      return -1;
    }
    return scenes.findIndex(scene => this.sceneKey(scene) === sceneKey);
  }

  sceneIndexForFragment(
    fragment: string | undefined,
    scenes: SceneExperience[]
  ): number {
    if (!fragment) {
      return -1;
    }
    const normalizedFragment = fragment.startsWith('#')
      ? fragment.substring(1)
      : fragment;
    const sceneKey = new URLSearchParams(normalizedFragment).get('scene');
    return this.sceneIndexForKey(sceneKey || undefined, scenes);
  }

  mediaAssetKeyForFragment(fragment?: string): string | undefined {
    if (!fragment) {
      return undefined;
    }
    const normalizedFragment = fragment.startsWith('#')
      ? fragment.substring(1)
      : fragment;
    return new URLSearchParams(normalizedFragment).get('asset') || undefined;
  }

  resolveFragment(
    fragment: string | undefined,
    scenes: SceneExperience[]
  ): PlaySceneFragmentSelection {
    return {
      sceneIndex: this.sceneIndexForFragment(fragment, scenes),
      mediaAssetKey: this.mediaAssetKeyForFragment(fragment)
    };
  }

  mediaDetailFragment(
    scene?: SceneExperience,
    assetKey?: string
  ): string | undefined {
    const sceneKey = this.sceneKey(scene);
    return assetKey
      ? [
          sceneKey ? `scene=${encodeURIComponent(sceneKey)}` : undefined,
          `asset=${encodeURIComponent(assetKey)}`
        ].filter(Boolean).join('&')
      : sceneKey ? `scene=${encodeURIComponent(sceneKey)}` : undefined;
  }

  resolveInitialIndex(
    scenes: SceneExperience[],
    fragment: string | undefined,
    importedSceneKey: string | undefined,
    checkpointIndex: number
  ): number {
    const fragmentIndex = this.sceneIndexForFragment(fragment, scenes);
    if (fragmentIndex >= 0) {
      return fragmentIndex;
    }

    const importedIndex = this.sceneIndexForKey(importedSceneKey, scenes);
    if (importedIndex >= 0) {
      return importedIndex;
    }

    if (checkpointIndex >= 0) {
      return checkpointIndex;
    }

    return scenes.length - 1;
  }
}