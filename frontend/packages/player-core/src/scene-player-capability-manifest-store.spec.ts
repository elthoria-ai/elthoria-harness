import { ScenePlayerCapabilityManifestStore } from './scene-player-capability-manifest-store';

describe('ScenePlayerCapabilityManifestStore', () => {
  it('emits the initial manifest and refreshed snapshots', () => {
    let revision = 0;
    const store = new ScenePlayerCapabilityManifestStore(() => ({
      schemaVersion: 1,
      commands: [{ id: `command-${revision}` }],
      integrations: [],
      extensions: []
    }));
    const manifests: string[] = [];
    const subscription = store.manifest$.subscribe(manifest => {
      manifests.push(manifest.commands[0]?.id ?? 'none');
    });

    store.refresh();

    expect(manifests).toEqual(['command-0', 'command-0']);
    revision = 1;
    store.refresh();

    expect(manifests).toEqual(['command-0', 'command-0', 'command-1']);
    subscription.unsubscribe();
  });

  it('can read a current snapshot without publishing another event', () => {
    const store = new ScenePlayerCapabilityManifestStore(() => ({
      schemaVersion: 1,
      commands: [],
      integrations: [],
      extensions: []
    }));
    let emissions = 0;
    const subscription = store.manifest$.subscribe(() => emissions++);

    expect(store.snapshot().schemaVersion).toBe(1);
    expect(emissions).toBe(1);

    subscription.unsubscribe();
  });

  it('completes its observable on destroy', () => {
    const store = new ScenePlayerCapabilityManifestStore(() => ({
      schemaVersion: 1,
      commands: [],
      integrations: [],
      extensions: []
    }));
    let completed = false;
    store.manifest$.subscribe({ complete: () => completed = true });

    store.destroy();

    expect(completed).toBeTrue();
  });
});
