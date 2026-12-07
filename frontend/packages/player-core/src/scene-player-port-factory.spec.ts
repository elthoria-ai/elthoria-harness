import { EMPTY } from 'rxjs';

import { ScenePlayerCapabilityDependencies } from './scene-player-capability-dependencies.model';
import { ScenePlayerPortFactory } from './scene-player-port-factory';

describe('ScenePlayer port factory', () => {
  it('assembles reusable command, media, navigation, integration, and session ports', () => {
    const dependencies = {
      stateStore: {},
      playbackLifecycleController: {},
      mediaGenerationWorkflowController: {},
      storyAdvanceWorkflowController: {},
      activityWorkflowController: {},
      journalWorkflowController: {},
      mediaPreferencesWorkflowController: {},
      mediaDetailWorkflowController: {},
      playbackWorkflowController: {},
      routeAdapter: {},
      route: () => undefined,
      playbackInputController: {},
      playbackFragmentWorkflowController: {},
      integrationWorkflowController: {
        manifestState$: EMPTY,
        integrationState$: EMPTY
      },
      playbackCheckpointService: {},
      sessionImportWorkflowController: {
        state$: EMPTY
      }
    } as unknown as ScenePlayerCapabilityDependencies;

    const assembly = new ScenePlayerPortFactory().create(dependencies);

    expect(assembly.commands).toBeDefined();
    expect(assembly.mediaService).toBeDefined();
    expect(assembly.mediaPorts.playback).toBeDefined();
    expect(assembly.mediaPorts.mediaDetail).toBeDefined();
    expect(assembly.navigation).toBeDefined();
    expect(assembly.integrationService).toBeDefined();
    expect(assembly.integration).toBeDefined();
    expect(assembly.sessionService).toBeDefined();
    expect(assembly.session).toBeDefined();
  });
});
