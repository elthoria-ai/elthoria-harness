import { SceneExperience } from './scene/scene-experience.model';
import {
  ScenePlayerCommandDependencies
} from './scene-player-capability-dependencies.model';
import { ScenePlayerCommandPort } from './scene-player-ports.model';
import { ScenePlayerStateStorePort } from './scene-player-state-store';

export class ScenePlayerCommandService {
  constructor(
    private readonly dependencies: ScenePlayerCommandDependencies,
    private readonly stateStore: ScenePlayerStateStorePort
  ) {}

  createPort(): ScenePlayerCommandPort {
    return {
      showScenes: scenes => this.showScenes(scenes),
      selectScene: (index, syncRoute = true) => this.selectScene(index, syncRoute),
      generateMedia: cue => this.dependencies.mediaGenerationWorkflowController.generate(cue, {
        scene: this.stateStore.snapshot.scene,
        generatingCueKey: this.stateStore.snapshot.generatingCueKey,
        mediaAssets: this.stateStore.snapshot.mediaAssets,
        generatedMediaAssets: this.stateStore.snapshot.generatedMediaAssets
      }),
      continueStory: () => this.dependencies.storyAdvanceWorkflowController.continueStory({
        simulationId: this.stateStore.snapshot.simulationId,
        advancing: this.stateStore.snapshot.advancing
      }),
      toggleSceneEventPolling: enabled => this.dependencies.activityWorkflowController.setPolling(
        { simulationId: this.stateStore.snapshot.simulationId },
        enabled
      ),
      loadSceneEvents: () => this.dependencies.activityWorkflowController.loadEvents({
        simulationId: this.stateStore.snapshot.simulationId
      }),
      handleSceneCommand: result => this.dependencies.activityWorkflowController.handleCommand(
        result,
        { simulationId: this.stateStore.snapshot.simulationId }
      ),
      toggleBookmark: () => this.toggleBookmark(),
      saveNote: note => this.saveNote(note),
      setOptionalMediaEnabled: enabled => this.dependencies.mediaPreferencesWorkflowController.setOptionalMediaEnabled(enabled),
      setSoundEnabled: enabled => this.dependencies.mediaPreferencesWorkflowController.setSoundEnabled(enabled),
      setReducedMotion: enabled => this.dependencies.mediaPreferencesWorkflowController.setReducedMotion(enabled),
      resetMediaPreferences: () => this.dependencies.mediaPreferencesWorkflowController.reset(),
      shouldRenderCue: cue => this.dependencies.mediaPreferencesWorkflowController.shouldRenderCue(
        cue,
        this.stateStore.snapshot.mediaPreferences
      ),
      journalFor: scene => this.dependencies.journalWorkflowController.journalFor(
        scene,
        this.stateStore.snapshot.simulationId
      )
    };
  }

  private showScenes(scenes: SceneExperience[]): SceneExperience | undefined {
    const state = this.stateStore.snapshot;
    const selectedScene = this.dependencies.playbackLifecycleController.showScenes(scenes, {
      simulationId: state.simulationId,
      importedMediaAssets: state.importedMediaAssets,
      generatedMediaAssets: state.generatedMediaAssets
    });
    this.stateStore.patch({
      mediaNotice: undefined,
      exportNotice: undefined,
      journalNotice: undefined,
      loading: false,
      advancing: false,
      error: undefined
    });
    return selectedScene;
  }

  private selectScene(index: number, syncRoute: boolean): SceneExperience | undefined {
    const state = this.stateStore.snapshot;
    const selectedScene = this.dependencies.playbackLifecycleController.selectScene(index, state.scenes, {
      simulationId: state.simulationId,
      importedMediaAssets: state.importedMediaAssets,
      generatedMediaAssets: state.generatedMediaAssets
    });
    const route = this.dependencies.route();
    if (selectedScene && syncRoute && route) {
      this.dependencies.mediaDetailWorkflowController.close(
        this.dependencies.routeAdapter.context(route, selectedScene)
      );
    }
    this.stateStore.patch({
      mediaNotice: undefined,
      exportNotice: undefined,
      journalNotice: undefined,
      error: undefined
    });
    return selectedScene;
  }

  private toggleBookmark(): string | undefined {
    const scene = this.stateStore.snapshot.scene;
    const notice = scene
      ? this.dependencies.journalWorkflowController.toggleBookmark(
        scene,
        this.stateStore.snapshot.simulationId
      )
      : undefined;
    this.stateStore.patch({ journalNotice: notice });
    return notice;
  }

  private saveNote(note: string): string | undefined {
    const scene = this.stateStore.snapshot.scene;
    const notice = scene
      ? this.dependencies.journalWorkflowController.saveNote(
        scene,
        note,
        this.stateStore.snapshot.simulationId
      )
      : undefined;
    this.stateStore.patch({ journalNotice: notice });
    return notice;
  }
}