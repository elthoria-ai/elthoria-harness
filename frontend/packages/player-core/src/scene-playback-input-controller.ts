import { MediaAsset } from './media/media-asset.model';
import {
  SceneMediaDetailKeyboardAction,
  ScenePlaybackInputAction
} from './scene-player-port-contracts.model';
import {
  ScenePlaybackKeyboardEvent,
  ScenePlaybackShortcut
} from './scene-playback-shortcuts';

export {
  ScenePlaybackInputAction
} from './scene-player-port-contracts.model';
export interface ScenePlaybackInputMediaPort {
  resolveKeyboardAction(
    key: string,
    mediaAssets: MediaAsset[]
  ): SceneMediaDetailKeyboardAction | undefined;
}

export interface ScenePlaybackInputShortcutPort {
  resolve(event: ScenePlaybackKeyboardEvent): ScenePlaybackShortcut | undefined;
  targetIndex(
    shortcut: ScenePlaybackShortcut,
    currentIndex: number,
    sceneCount: number
  ): number | undefined;
}

/**
 * Framework-neutral keyboard/input routing for scene playback.
 *
 * Media-detail keys take precedence over scene navigation, while focus trapping
 * and editable-target guards remain consistent across host environments.
 */
export class ScenePlaybackInputController {
  constructor(
    private readonly mediaDetail: ScenePlaybackInputMediaPort,
    private readonly shortcuts: ScenePlaybackInputShortcutPort
  ) {}

  resolve(
    event: ScenePlaybackKeyboardEvent,
    selectedMediaAsset: MediaAsset | undefined,
    mediaAssets: MediaAsset[],
    sceneCount: number,
    selectedSceneIndex: number
  ): ScenePlaybackInputAction | undefined {
    if (event.defaultPrevented) {
      return undefined;
    }

    if (selectedMediaAsset) {
      if (event.key === 'Tab') {
        return { kind: 'focus-trap' };
      }
      const mediaAction = this.mediaDetail.resolveKeyboardAction(
        event.key,
        mediaAssets
      );
      return mediaAction ? { kind: 'media', action: mediaAction } : undefined;
    }

    const shortcut = this.shortcuts.resolve(event);
    if (!shortcut || sceneCount < 2) {
      return undefined;
    }
    const targetIndex = this.shortcuts.targetIndex(
      shortcut,
      selectedSceneIndex,
      sceneCount
    );
    return targetIndex === undefined
      ? undefined
      : { kind: 'scene', targetIndex };
  }
}