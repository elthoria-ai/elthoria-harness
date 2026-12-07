export type ScenePlaybackShortcut = 'previous' | 'next' | 'first' | 'latest';

export interface ScenePlaybackKeyboardEvent {
  key: string;
  defaultPrevented: boolean;
  altKey?: boolean;
  ctrlKey?: boolean;
  metaKey?: boolean;
  shiftKey?: boolean;
  target?: unknown;
}

/**
 * Framework-neutral keyboard shortcut resolver for scene playback.
 *
 * Hosts can adapt browser, desktop or accessibility events to this small event
 * shape while retaining the same editable-target and boundary behavior.
 */
export class ScenePlaybackShortcuts {
  resolve(event: ScenePlaybackKeyboardEvent): ScenePlaybackShortcut | undefined {
    if (
      event.defaultPrevented ||
      event.altKey ||
      event.ctrlKey ||
      event.metaKey ||
      event.shiftKey ||
      this.isEditableTarget(event.target)
    ) {
      return undefined;
    }

    switch (event.key) {
      case 'ArrowLeft':
        return 'previous';
      case 'ArrowRight':
        return 'next';
      case 'Home':
        return 'first';
      case 'End':
        return 'latest';
      default:
        return undefined;
    }
  }

  targetIndex(
    shortcut: ScenePlaybackShortcut,
    currentIndex: number,
    sceneCount: number
  ): number | undefined {
    if (sceneCount < 1 || currentIndex < 0 || currentIndex >= sceneCount) {
      return undefined;
    }

    let targetIndex = currentIndex;
    switch (shortcut) {
      case 'previous':
        targetIndex -= 1;
        break;
      case 'next':
        targetIndex += 1;
        break;
      case 'first':
        targetIndex = 0;
        break;
      case 'latest':
        targetIndex = sceneCount - 1;
        break;
    }

    return targetIndex >= 0 && targetIndex < sceneCount && targetIndex !== currentIndex
      ? targetIndex
      : undefined;
  }

  private isEditableTarget(target: unknown): boolean {
    const element = target as { tagName?: string; isContentEditable?: boolean } | null | undefined;
    if (!element) {
      return false;
    }
    const tagName = element.tagName?.toLowerCase();
    return tagName === 'input' ||
      tagName === 'textarea' ||
      tagName === 'select' ||
      element.isContentEditable === true;
  }
}