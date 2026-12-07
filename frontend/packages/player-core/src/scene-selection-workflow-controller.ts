import { SceneExperience } from './scene/scene-experience.model';
import {
  ScenePlaybackLifecycleContext
} from './scene-player-port-contracts.model';
import { SceneMediaDetailRouteContext } from './scene-player-route.model';

export {
  ScenePlaybackLifecycleContext
} from './scene-player-port-contracts.model';
export {
  SceneMediaDetailRouteContext
} from './scene-player-route.model';

export interface SceneSelectionWorkflowContext {
  scenes: SceneExperience[];
  playbackLifecycleContext: ScenePlaybackLifecycleContext;
  mediaDetailWorkflowContext: SceneMediaDetailRouteContext;
  clearTransientState: () => void;
}

export interface SceneSelectionWorkflowLifecyclePort {
  selectScene(
    index: number,
    scenes: SceneExperience[],
    context: ScenePlaybackLifecycleContext
  ): SceneExperience | undefined;
}

export interface SceneSelectionWorkflowMediaDetailPort {
  close(
    context: SceneMediaDetailRouteContext,
    syncRoute?: boolean
  ): void;
}

export interface SceneSelectionWorkflowDependencies {
  playbackLifecycle: SceneSelectionWorkflowLifecyclePort;
  mediaDetail: SceneSelectionWorkflowMediaDetailPort;
}

/**
 * Framework-neutral scene selection workflow.
 *
 * Hosts provide lifecycle and media-detail ports so choosing a scene can keep
 * playback, transient UI and route state synchronized without Angular services.
 */
export class SceneSelectionWorkflowController {
  constructor(
    private readonly dependencies: SceneSelectionWorkflowDependencies
  ) {}

  select(
    index: number,
    context: SceneSelectionWorkflowContext,
    syncRoute = true
  ): SceneExperience | undefined {
    if (index < 0 || index >= context.scenes.length) {
      return undefined;
    }

    const selectedScene = this.dependencies.playbackLifecycle.selectScene(
      index,
      context.scenes,
      context.playbackLifecycleContext
    );
    if (!selectedScene) {
      return undefined;
    }

    context.clearTransientState();
    if (syncRoute) {
      this.dependencies.mediaDetail.close(
        context.mediaDetailWorkflowContext
      );
    }
    return selectedScene;
  }
}