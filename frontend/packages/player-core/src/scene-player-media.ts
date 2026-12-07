import { MediaAsset } from './media/media-asset.model';
import {
  ScenePlayerMediaDependencies,
  ScenePlayerMediaPlaybackContext
} from './scene-player-capability-dependencies.model';
import { SceneMediaDetailRouteContext } from './scene-player-route.model';
import {
  ScenePlayerMediaDetailPort,
  ScenePlayerPlaybackPort
} from './scene-player-ports.model';
import { ScenePlayerStateStorePort } from './scene-player-state-store';

export interface ScenePlayerMediaPorts {
  playback: ScenePlayerPlaybackPort;
  mediaDetail: ScenePlayerMediaDetailPort;
}

export class ScenePlayerMediaService {
  constructor(
    private readonly dependencies: ScenePlayerMediaDependencies,
    private readonly stateStore: ScenePlayerStateStorePort
  ) {}

  createPorts(): ScenePlayerMediaPorts {
    const playback = this.dependencies.playbackWorkflowController;
    const detail = this.dependencies.mediaDetailWorkflowController;
    return {
      playback: {
        assetForCue: cue => playback.assetForCue(this.playbackContext(), cue),
        isAudioAsset: asset => playback.isAudioAsset(asset),
        isVideoAsset: asset => playback.isVideoAsset(asset),
        isImageAsset: asset => playback.isImageAsset(asset),
        mediaPlaybackError: (cue, asset) => playback.mediaPlaybackError(
          this.playbackContext(),
          cue,
          asset
        ),
        hasMediaPlaybackError: (cue, asset) => playback.hasMediaPlaybackError(
          this.playbackContext(),
          cue,
          asset
        ),
        retryMedia: (cue, asset) => playback.retryMedia(
          this.playbackContext(),
          cue,
          asset
        ),
        mediaShelfPlaybackError: asset => playback.mediaShelfPlaybackError(asset),
        hasMediaShelfPlaybackError: asset => playback.hasMediaShelfPlaybackError(asset),
        retryMediaShelf: asset => playback.retryMediaShelf(asset),
        cueKey: cue => playback.cueKey(this.stateStore.snapshot.scene, cue)
      },
      mediaDetail: {
        open: (asset, syncRoute = true) => detail.open(
          asset,
          this.detailContext(),
          syncRoute
        ),
        close: (syncRoute = true) => detail.close(
          this.detailContext(),
          syncRoute
        ),
        hasPrevious: () => detail.hasPrevious(this.stateStore.snapshot.mediaAssets),
        hasNext: () => detail.hasNext(this.stateStore.snapshot.mediaAssets),
        positionLabel: () => detail.positionLabel(this.stateStore.snapshot.mediaAssets),
        keyboardHint: () => detail.keyboardHint(),
        previous: () => detail.previous(
          this.stateStore.snapshot.mediaAssets,
          this.detailContext()
        ),
        next: () => detail.next(
          this.stateStore.snapshot.mediaAssets,
          this.detailContext()
        ),
        first: () => detail.first(
          this.stateStore.snapshot.mediaAssets,
          this.detailContext()
        ),
        last: () => detail.last(
          this.stateStore.snapshot.mediaAssets,
          this.detailContext()
        ),
        openPending: () => this.openPendingMediaAsset()
      }
    };
  }

  openPendingMediaAsset(): MediaAsset | undefined {
    if (!this.dependencies.route()) {
      return undefined;
    }
    const state = this.stateStore.snapshot;
    return this.dependencies.mediaDetailWorkflowController.openPending(
      state.pendingMediaAssetKey,
      state.mediaAssets,
      this.detailContext()
    );
  }

  closeMediaDetail(syncRoute: boolean): void {
    if (this.dependencies.route()) {
      this.dependencies.mediaDetailWorkflowController.close(
        this.detailContext(),
        syncRoute
      );
    }
  }

  private playbackContext(): ScenePlayerMediaPlaybackContext {
    const state = this.stateStore.snapshot;
    return {
      scene: state.scene,
      mediaAssets: state.mediaAssets,
      generatedMediaAssets: state.generatedMediaAssets
    };
  }

  private detailContext(): SceneMediaDetailRouteContext {
    return this.dependencies.routeAdapter.context(
      this.dependencies.route(),
      this.stateStore.snapshot.scene
    );
  }
}