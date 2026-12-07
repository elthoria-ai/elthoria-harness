import { of } from 'rxjs';

import { ScenePlayerRuntimeDependencies } from './scene-player-runtime-dependencies.model';
import { createInitialSceneTravelState } from '@elthoria/world-travel';
import { ScenePlayerStateSurface } from './scene-player-state-surface.model';
import { ScenePlayerStateSurfaceService } from './scene-player-state-surface';

export interface ScenePlayerStateSurfaceFactoryDependencies extends ScenePlayerRuntimeDependencies {}

export class ScenePlayerStateSurfaceFactory {
  create(dependencies: ScenePlayerStateSurfaceFactoryDependencies): ScenePlayerStateSurface {
    return new ScenePlayerStateSurfaceService({
      mediaLoadState$: dependencies.mediaLoadController.state$,
      mediaGenerationState$: dependencies.mediaGenerationController.state$,
      mediaProviderState$: dependencies.mediaProviderController.state$,
      mediaPlaybackState$: dependencies.mediaPlaybackWorkflowController.state$,
      activityState$: dependencies.activityWorkflowController.state$,
      journalState$: dependencies.journalWorkflowController.state$,
      mediaPreferencesState$: dependencies.mediaPreferencesWorkflowController.state$,
      mediaDetailState$: dependencies.mediaDetailController.state$,
      selectionState$: dependencies.selectionController.state$,
      storyAdvanceState$: dependencies.storyAdvanceWorkflowController.state$,
      storyAdvanceScenes$: dependencies.storyAdvanceWorkflowController.scenes$,
      experienceLoadState$: dependencies.experienceLoadWorkflowController.state$,
      experienceLoadScenes$: dependencies.experienceLoadWorkflowController.scenes$,
      integrationManifestState$: dependencies.integrationWorkflowController.manifestState$,
      integrationState$: dependencies.integrationWorkflowController.integrationState$,
      travelState$: dependencies.travelWorkflowController?.state$
        ?? of(createInitialSceneTravelState())
    }).createSurface();
  }
}
