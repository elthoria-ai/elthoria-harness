import { EMPTY } from 'rxjs';

import {
  ScenePlayerStateSurfaceFactory,
  ScenePlayerStateSurfaceFactoryDependencies
} from './scene-player-state-surface-factory';

describe('ScenePlayer state-surface factory', () => {
  it('maps runtime controller streams into the reusable surface contract', () => {
    const state$ = EMPTY;
    const scenes$ = EMPTY;
    const dependencies = {
      mediaLoadController: { state$ },
      mediaGenerationController: { state$ },
      mediaProviderController: { state$ },
      mediaPlaybackWorkflowController: { state$ },
      activityWorkflowController: { state$ },
      journalWorkflowController: { state$ },
      mediaPreferencesWorkflowController: { state$ },
      mediaDetailController: { state$ },
      selectionController: { state$ },
      storyAdvanceWorkflowController: { state$, scenes$ },
      experienceLoadWorkflowController: { state$, scenes$ },
      integrationWorkflowController: {
        manifestState$: state$,
        integrationState$: state$
      }
    } as unknown as ScenePlayerStateSurfaceFactoryDependencies;

    const surface = new ScenePlayerStateSurfaceFactory().create(dependencies);

    expect(surface.mediaLoadState$).toBe(state$);
    expect(surface.storyAdvanceScenes$).toBe(scenes$);
    expect(surface.experienceLoadScenes$).toBe(scenes$);
    expect(surface.integrationManifestState$).toBe(state$);
    expect(surface.integrationState$).toBe(state$);
  });
});
