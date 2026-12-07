import { of } from 'rxjs';

import { ScenePlayerTravelWorkflowPort } from './scene-player-capability-ports.model';
import { ScenePlayerStateStore } from './scene-player-state-store';
import { ScenePlayerTravelService } from './scene-player-travel';

describe('ScenePlayerTravelService', () => {
  it('delegates through the stable port using the active simulation id', () => {
    const workflow = jasmine.createSpyObj<ScenePlayerTravelWorkflowPort>(
      'travelWorkflow',
      ['load', 'plan', 'cancel', 'destroy'],
      { state$: of({ loading: false, mutating: false }) }
    );
    workflow.load.and.returnValue(true);
    workflow.plan.and.returnValue(true);
    workflow.cancel.and.returnValue(true);
    const stateStore = new ScenePlayerStateStore();
    stateStore.patch({ simulationId: 42 });
    const port = new ScenePlayerTravelService(workflow, stateStore).createPort();
    const request = { destinationRef: 'Amber Crossing', start: true };

    expect(port.refresh()).toBeTrue();
    expect(port.plan(request)).toBeTrue();
    expect(port.cancel()).toBeTrue();
    expect(workflow.load).toHaveBeenCalledWith(42);
    expect(workflow.plan).toHaveBeenCalledWith(42, request);
    expect(workflow.cancel).toHaveBeenCalledWith(42);
  });

  it('keeps the public port inert when an optional host has no travel adapter', () => {
    const port = new ScenePlayerTravelService(
      undefined,
      new ScenePlayerStateStore()
    ).createPort();

    expect(port.refresh()).toBeFalse();
    expect(port.plan({ destinationRef: 'Anywhere' })).toBeFalse();
    expect(port.cancel()).toBeFalse();
  });
});
