import { ScenePlayerApi } from './scene-player-api.model';
import { ScenePlayerHostApiAdapter } from './scene-player-host-api-adapter';
import { ScenePlayerViewModel } from './scene-player-contracts.model';

describe('ScenePlayer host API adapter', () => {
  it('projects the reusable API surface and delegates host compatibility calls', () => {
    const viewModel$ = {} as ScenePlayerApi['viewModel$'];
    const registerExtension = jasmine.createSpy('registerExtension').and.returnValue(() => undefined);
    const syncViewModel = jasmine.createSpy('syncViewModel');
    const api = {
      viewModel$,
      registerExtension,
      syncViewModel
    } as unknown as ScenePlayerApi;
    const adapter = new ScenePlayerHostApiAdapter(api);
    const extension = { id: 'host-extension' } as any;
    const viewModel = {} as ScenePlayerViewModel;

    expect(adapter.viewModel$).toBe(viewModel$);
    expect(adapter.registerExtension(extension)).toEqual(jasmine.any(Function));
    adapter.syncViewModel(viewModel);

    expect(registerExtension).toHaveBeenCalledWith(extension);
    expect(syncViewModel).toHaveBeenCalledWith(viewModel);
  });
});
