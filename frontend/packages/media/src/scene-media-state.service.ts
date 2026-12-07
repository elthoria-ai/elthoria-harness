import { MediaAsset } from './media-asset.model';
import { MediaCueLike, MediaSceneLike } from './media-scene.model';

export class SceneMediaStateService {
  sceneId(scene?: MediaSceneLike): string | undefined {
    return scene?.id || (
      scene && scene.week !== undefined && scene.index !== undefined
        ? `${scene.week}:${scene.index}`
        : undefined
    );
  }

  cueKey(scene: MediaSceneLike | undefined, cue: MediaCueLike): string {
    return `${this.sceneId(scene) || 'scene'}:${cue.id || cue.kind || 'media'}`;
  }

  mergeSceneMedia(
    scene: MediaSceneLike | undefined,
    catalogAssets: readonly MediaAsset[],
    importedAssets: readonly MediaAsset[],
    generatedAssets: Readonly<Record<string, MediaAsset>>
  ): MediaAsset[] {
    const sceneId = this.sceneId(scene);
    const merged = [...catalogAssets];

    for (const importedAsset of importedAssets) {
      const importedSceneId = importedAsset.metadata?.['sceneId'];
      if ((!importedSceneId || importedSceneId === sceneId)
        && !merged.some(asset => asset.id === importedAsset.id)) {
        merged.push(importedAsset);
      }
    }

    for (const cue of scene?.media?.cues || []) {
      const generatedAsset = generatedAssets[this.cueKey(scene, cue)];
      if (generatedAsset && !merged.some(asset => asset.id === generatedAsset.id)) {
        merged.push(generatedAsset);
      }
    }

    return merged;
  }

  assetForCue(
    scene: MediaSceneLike | undefined,
    mediaAssets: readonly MediaAsset[],
    generatedAssets: Readonly<Record<string, MediaAsset>>,
    cue: MediaCueLike
  ): MediaAsset | undefined {
    if (cue.assetRef) {
      const catalogAsset = mediaAssets.find(asset => asset.id === cue.assetRef);
      if (catalogAsset) {
        return catalogAsset;
      }
    }

    const sceneId = this.sceneId(scene);
    const cueId = cue.id || cue.kind;
    const persistedAsset = sceneId && cueId
      ? mediaAssets.find(asset =>
        asset.metadata?.['sceneId'] === sceneId && asset.metadata?.['cueId'] === cueId
      )
      : undefined;
    if (persistedAsset) {
      return persistedAsset;
    }

    return generatedAssets[this.cueKey(scene, cue)];
  }

  isAudioAsset(asset: MediaAsset): boolean {
    const kind = (asset.kind || '').toLowerCase();
    const contentType = (asset.contentType || '').toLowerCase();
    return contentType.startsWith('audio/')
      || ['audio', 'soundscape', 'music', 'voice', 'tts'].includes(kind);
  }

  isVideoAsset(asset: MediaAsset): boolean {
    const kind = (asset.kind || '').toLowerCase();
    const contentType = (asset.contentType || '').toLowerCase();
    return contentType.startsWith('video/')
      || ['video', 'cinematic', 'animation'].includes(kind);
  }

  isImageAsset(asset: MediaAsset): boolean {
    const kind = (asset.kind || '').toLowerCase();
    const contentType = (asset.contentType || '').toLowerCase();
    return contentType.startsWith('image/')
      || ['image', 'backdrop', 'portrait', 'map', 'icon', 'token'].includes(kind);
  }

  mediaAssetKey(asset: MediaAsset): string {
    return asset.id || asset.uri || asset.name;
  }

  mediaAssetFailureKey(asset: MediaAsset): string {
    return this.mediaAssetKey(asset);
  }

  mediaKinds(assets: readonly MediaAsset[]): string[] {
    return Array.from(new Set(
      (assets || [])
        .map(asset => asset.kind?.trim())
        .filter((kind): kind is string => Boolean(kind))
    )).sort((left, right) => left.localeCompare(right));
  }

  filterMediaAssets(assets: readonly MediaAsset[], query = '', kind = 'all'): MediaAsset[] {
    const normalizedQuery = query.trim().toLowerCase();
    return (assets || []).filter(asset =>
      (kind === 'all' || asset.kind === kind)
      && this.matchesMediaQuery(asset, normalizedQuery)
    );
  }

  mediaFailureKey(
    scene: MediaSceneLike | undefined,
    cue: MediaCueLike,
    asset: MediaAsset
  ): string {
    return this.cueKey(scene, cue) + ':' + (asset.id || asset.uri || 'media');
  }

  private matchesMediaQuery(asset: MediaAsset, query: string): boolean {
    if (!query) {
      return true;
    }
    return [asset.name, asset.kind, asset.source, ...(asset.tags || [])]
      .filter(Boolean)
      .some(value => value.toLowerCase().includes(query));
  }
}
