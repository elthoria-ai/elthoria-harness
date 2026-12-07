import { ScenePlayerRuntimeService } from './scene-player-runtime';
import {
  ScenePlayerRuntimeDependencies,
  ScenePlayerRuntimeFactoryDependencies
} from './scene-player-runtime-dependencies.model';

export class ScenePlayerRuntimeFactory {
  create(dependencies: ScenePlayerRuntimeFactoryDependencies): ScenePlayerRuntimeService {
    const runtimeDependencies: ScenePlayerRuntimeDependencies = {
      mediaLoadController: dependencies.mediaLoadController,
      mediaGenerationController: dependencies.mediaGenerationController,
      mediaProviderController: dependencies.mediaProviderController,
      mediaPlaybackWorkflowController: dependencies.mediaPlaybackWorkflowController,
      activityWorkflowController: dependencies.activityWorkflowController,
      journalWorkflowController: dependencies.journalWorkflowController,
      mediaPreferencesWorkflowController: dependencies.mediaPreferencesWorkflowController,
      mediaDetailController: dependencies.mediaDetailController,
      selectionController: dependencies.selectionController,
      storyAdvanceWorkflowController: dependencies.storyAdvanceWorkflowController,
      experienceLoadWorkflowController: dependencies.experienceLoadWorkflowController,
      integrationWorkflowController: dependencies.integrationWorkflowController,
      sessionImportWorkflowController: dependencies.sessionImportWorkflowController,
      playbackFragmentWorkflowController: dependencies.playbackFragmentWorkflowController,
      travelWorkflowController: dependencies.travelWorkflowController
    };
    return new ScenePlayerRuntimeService(runtimeDependencies, dependencies.stateProjection);
  }
}
