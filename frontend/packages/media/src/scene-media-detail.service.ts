import { MediaAsset } from './media-asset.model';

export type SceneMediaDetailKeyboardAction = 'close' | 'previous' | 'next' | 'first' | 'last';

export class SceneMediaDetailService {
  selectedIndex(assets: readonly MediaAsset[], selected?: MediaAsset): number {
    if (!selected) {
      return -1;
    }
    const selectedKey = this.assetKey(selected);
    return assets.findIndex(asset => this.assetKey(asset) === selectedKey);
  }

  hasPrevious(assets: readonly MediaAsset[], selected?: MediaAsset): boolean {
    return this.selectedIndex(assets, selected) > 0;
  }

  hasNext(assets: readonly MediaAsset[], selected?: MediaAsset): boolean {
    const selectedIndex = this.selectedIndex(assets, selected);
    return selectedIndex >= 0 && selectedIndex < assets.length - 1;
  }

  previous(assets: readonly MediaAsset[], selected?: MediaAsset): MediaAsset | undefined {
    const selectedIndex = this.selectedIndex(assets, selected);
    return selectedIndex > 0 ? assets[selectedIndex - 1] : undefined;
  }

  next(assets: readonly MediaAsset[], selected?: MediaAsset): MediaAsset | undefined {
    const selectedIndex = this.selectedIndex(assets, selected);
    return this.hasNext(assets, selected) ? assets[selectedIndex + 1] : undefined;
  }

  first(assets: readonly MediaAsset[], selected?: MediaAsset): MediaAsset | undefined {
    return this.hasPrevious(assets, selected) ? assets[0] : undefined;
  }

  last(assets: readonly MediaAsset[], selected?: MediaAsset): MediaAsset | undefined {
    return this.hasNext(assets, selected) ? assets[assets.length - 1] : undefined;
  }

  positionLabel(assets: readonly MediaAsset[], selected?: MediaAsset): string {
    const selectedIndex = this.selectedIndex(assets, selected);
    return selectedIndex >= 0
      ? 'Media ' + (selectedIndex + 1) + ' of ' + assets.length
      : 'Media detail';
  }

  keyboardHint(): string {
    return 'Use ArrowLeft/ArrowRight to browse, Home/End to jump, and Escape to close.';
  }

  resolveKeyboardAction(
    key: string,
    assets: readonly MediaAsset[],
    selected?: MediaAsset
  ): SceneMediaDetailKeyboardAction | undefined {
    switch (key) {
      case 'Escape':
        return 'close';
      case 'ArrowLeft':
        return this.hasPrevious(assets, selected) ? 'previous' : undefined;
      case 'ArrowRight':
        return this.hasNext(assets, selected) ? 'next' : undefined;
      case 'Home':
        return this.hasPrevious(assets, selected) ? 'first' : undefined;
      case 'End':
        return this.hasNext(assets, selected) ? 'last' : undefined;
      default:
        return undefined;
    }
  }

  private assetKey(asset: MediaAsset): string {
    return asset.id || asset.name;
  }
}
