import { BehaviorSubject } from 'rxjs';

import { ScenePlayerApi } from './scene-player-api.model';
import { ScenePlayerViewModel } from './scene-player-contracts.model';
import { ScenePlayerPresenter } from './scene-player-presenter';
import { createInitialScenePlayerViewModel } from './scene-player-state-factory';
import {
  ScenePlayerCommandPort,
  ScenePlayerIntegrationPort,
  ScenePlayerMediaDetailPort,
      ScenePlayerNavigationPort,
      ScenePlayerSessionPort,
      ScenePlayerTravelPort
} from './scene-player-ports.model';

describe('ScenePlayerPresenter', () => {
  function createHarness() {
    const initialViewModel = createInitialScenePlayerViewModel();
    const viewModel$ = new BehaviorSubject<ScenePlayerViewModel>(initialViewModel);
    const commands = jasmine.createSpyObj<ScenePlayerCommandPort>('commands', [
      'continueStory',
      'saveNote',
      'selectScene'
    ]);
    const integration = jasmine.createSpyObj<ScenePlayerIntegrationPort>('integration', [
      'exportStory',
      'copySceneLink'
    ]);
    const session = jasmine.createSpyObj<ScenePlayerSessionPort>('session', [
      'importFile'
    ]);
    const navigation = jasmine.createSpyObj<ScenePlayerNavigationPort>('navigation', [
      'sceneIndexForFragment',
      'mediaAssetKeyForFragment'
    ]);
    const mediaDetail = jasmine.createSpyObj<ScenePlayerMediaDetailPort>('mediaDetail', [
      'openPending'
    ]);
    const travel = jasmine.createSpyObj<ScenePlayerTravelPort>('travel', [
      'refresh',
      'plan',
      'cancel'
    ]);
    const syncViewModel = jasmine.createSpy('syncViewModel');

    commands.saveNote.and.returnValue('Note saved.');
    integration.copySceneLink.and.returnValue(Promise.resolve());
    session.importFile.and.returnValue(Promise.resolve());
    navigation.sceneIndexForFragment.and.returnValue(1);

    const api = {
      viewModel$,
      commands,
      integration,
      session,
      navigation,
      mediaDetail,
      travel,
      syncViewModel
    } as unknown as ScenePlayerApi;

    return {
      api,
      commands,
      integration,
      session,
      navigation,
      mediaDetail,
      travel,
      syncViewModel,
      viewModel$
    };
  }

  it('projects player state until the host disconnects', () => {
    const harness = createHarness();
    const presenter = new ScenePlayerPresenter(harness.api);

    harness.viewModel$.next({
      ...createInitialScenePlayerViewModel(),
      selectedSceneIndex: 2,
      loading: false
    });

    expect(presenter.selectedSceneIndex).toBe(2);
    expect(presenter.loading).toBeFalse();

    presenter.disconnect();
    harness.viewModel$.next({
      ...createInitialScenePlayerViewModel(),
      selectedSceneIndex: 4
    });

    expect(presenter.selectedSceneIndex).toBe(2);
  });

  it('delegates player, integration, session and navigation intents through the stable API', async () => {
    const harness = createHarness();
    const presenter = new ScenePlayerPresenter(harness.api);
    const file = new Blob(['{}'], { type: 'application/json' });

    presenter.continueStory();
    presenter.saveNote('Remember the gate.');
    presenter.refreshTravel();
    presenter.planTravel({ destinationRef: 'Amber Crossing', start: true });
    presenter.cancelTravel();
    expect(presenter.journalNotice).toBe('Note saved.');
    presenter.exportStory('json');
    await presenter.copySceneLink();
    await presenter.importSessionFile(file);
    (presenter as any).applySceneFragment('scene=second');

    expect(harness.syncViewModel).toHaveBeenCalledWith(presenter.viewModel);
    expect(harness.commands.continueStory).toHaveBeenCalled();
    expect(harness.commands.saveNote).toHaveBeenCalledWith('Remember the gate.');
    expect(harness.travel.refresh).toHaveBeenCalled();
    expect(harness.travel.plan).toHaveBeenCalledWith({
      destinationRef: 'Amber Crossing',
      start: true
    });
    expect(harness.travel.cancel).toHaveBeenCalled();
    expect(harness.integration.exportStory).toHaveBeenCalledWith('json');
    expect(harness.integration.copySceneLink).toHaveBeenCalled();
    expect(harness.session.importFile).toHaveBeenCalledWith(file);
    expect(harness.navigation.sceneIndexForFragment).toHaveBeenCalledWith('scene=second');
    expect(harness.commands.selectScene).toHaveBeenCalledWith(1, false);
    expect(harness.mediaDetail.openPending).toHaveBeenCalled();

    presenter.disconnect();
  });
});
