import { BehaviorSubject, Subject } from 'rxjs';

import type {
  ElthoriaInstallablePlayerPlugin,
  ElthoriaPlayerPluginContributions,
  ElthoriaPlayerPluginDefinition,
  ElthoriaPlayerPluginKind,
  ElthoriaPlayerPluginManifest,
  ElthoriaPlayerPluginHost
} from '../plugin/elthoria-player-plugin.model';
import {
  ELTHORIA_PLAYER_PLUGIN_API_VERSION,
  ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION,
  defineElthoriaPlayerPlugin
} from '../plugin/elthoria-player-plugin.model';
import { ElthoriaPlayerPluginRegistry } from '../plugin/elthoria-player-plugin-registry';
import type { ScenePlayerExtensionEvent } from '../scene-player-extension';
import type { ScenePlayerViewModel } from '../scene-player-contracts.model';
import {
  TrustedElthoriaPlayerPluginLoader,
  createElthoriaPlayerPluginAllowlist
} from './elthoria-trusted-player-plugin-loader';
import type {
  ElthoriaPlayerPluginCatalogEntry
} from './elthoria-trusted-player-plugin-loader';

describe('TrustedElthoriaPlayerPluginLoader', () => {
  let registry: ElthoriaPlayerPluginRegistry;

  beforeEach(() => {
    registry = new ElthoriaPlayerPluginRegistry(createHost(), {
      worldSimulation: {
        read: {} as never,
        command: {} as never,
        readApiVersion: 'elthoria.world-simulation-read-api.v1',
        commandApiVersion: 'elthoria.world-simulation-command-api.v1'
      }
    });
  });

  it('rejects malformed catalog metadata and duplicate ids before importing', () => {
    const importer = jasmine.createSpy('importPlugin').and.resolveTo(plugin('valid'));

    expect(() => new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('Invalid ID', '1.0.0', 'extension', importer)],
      trusted()
    )).toThrowError(/Invalid player plugin catalog id/);
    expect(() => new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('valid', 'not-semver', 'extension', importer)],
      trusted()
    )).toThrowError(/Invalid semantic version/);
    expect(() => new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('valid', '1.0.0-01', 'extension', importer)],
      trusted()
    )).toThrowError(/Invalid semantic version/);
    expect(() => new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('valid', '1.0.0', 'unsupported', importer)],
      trusted()
    )).toThrowError(/Unsupported player plugin catalog kind/);
    expect(() => new TrustedElthoriaPlayerPluginLoader(
      registry,
      [
        catalog('valid', '1.0.0', 'extension', importer),
        catalog('valid', '2.0.0', 'extension', importer)
      ],
      trusted()
    )).toThrowError(/Duplicate player plugin catalog id/);
    expect(importer).not.toHaveBeenCalled();
  });

  it('exposes catalog descriptors without bypassing the trusted importer path', () => {
    const importer = jasmine.createSpy('importPlugin').and.resolveTo(plugin('catalog-view'));
    const loader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('catalog-view', '1.0.0', 'extension', importer)],
      trusted()
    );

    expect(loader.listCatalog()).toEqual([{
      id: 'catalog-view',
      version: '1.0.0',
      kind: 'extension'
    }]);
    expect(loader.getCatalogDescriptor('catalog-view')).toEqual({
      id: 'catalog-view',
      version: '1.0.0',
      kind: 'extension'
    });
    expect('importPlugin' in loader.listCatalog()[0]).toBeFalse();
    expect(importer).not.toHaveBeenCalled();
  });

  it('fails closed when trust rejects an entry before calling its importer', async () => {
    const importer = jasmine.createSpy('importPlugin').and.resolveTo(plugin('trusted'));
    const loader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('trusted', '1.0.0', 'extension', importer)],
      { allows: () => false }
    );

    await expectAsync(loader.load('trusted'))
      .toBeRejectedWithError(/is not trusted/);
    expect(importer).not.toHaveBeenCalled();
    expect(loader.listLoaded()).toEqual([]);
  });

  it('requires imported metadata to match the pinned catalog entry', async () => {
    const setup = jasmine.createSpy('setup');
    const loader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('catalogued', '1.0.0', 'extension', async () => ({
        ...plugin('different', '1.0.0'),
        setup
      }))],
      trusted()
    );

    await expectAsync(loader.load('catalogued'))
      .toBeRejectedWithError(/does not match catalog entry/);
    expect(setup).not.toHaveBeenCalled();
    expect(registry.size).toBe(0);
  });

  it('coalesces concurrent loads and runs trust, import, and setup once', async () => {
    const pending = deferred<ElthoriaInstallablePlayerPlugin>();
    const setup = jasmine.createSpy('setup');
    const importer = jasmine.createSpy('importPlugin')
      .and.callFake(() => pending.promise);
    const allows = jasmine.createSpy('allows').and.returnValue(true);
    const loader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('shared', '1.0.0', 'extension', importer)],
      { allows }
    );

    const first = loader.load('shared');
    const second = loader.load('shared');

    expect(second).toBe(first);
    await Promise.resolve();
    await Promise.resolve();
    expect(allows).toHaveBeenCalledTimes(1);

    pending.resolve(plugin('shared', '1.0.0', setup));
    await first;

    expect(importer).toHaveBeenCalledTimes(1);
    expect(setup).toHaveBeenCalledTimes(1);
    expect(loader.isLoaded('shared')).toBeTrue();
  });

  it('leaves no state after an install failure and permits retry', async () => {
    let failSetup = true;
    const importer = jasmine.createSpy('importPlugin').and.callFake(async () =>
      plugin('retryable', '1.0.0', () => {
        if (failSetup) {
          throw new Error('setup failed');
        }
      })
    );
    const loader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('retryable', '1.0.0', 'extension', importer)],
      trusted()
    );

    await expectAsync(loader.load('retryable'))
      .toBeRejectedWithError('setup failed');
    expect(loader.isLoaded('retryable')).toBeFalse();
    expect(registry.get('retryable')).toBeUndefined();

    failSetup = false;
    await loader.load('retryable');

    expect(importer).toHaveBeenCalledTimes(2);
    expect(loader.isLoaded('retryable')).toBeTrue();
  });

  it('serializes load and unload, and coalesces concurrent unloads', async () => {
    const pending = deferred<ElthoriaInstallablePlayerPlugin>();
    const importer = jasmine.createSpy('importPlugin')
      .and.callFake(() => pending.promise);
    const uninstall = spyOn(registry, 'uninstall').and.callThrough();
    const loader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('serialized', '1.0.0', 'extension', importer)],
      trusted()
    );

    const loading = loader.load('serialized');
    const firstUnload = loader.unload('serialized');
    const secondUnload = loader.unload('serialized');

    expect(secondUnload).toBe(firstUnload);
    expect(uninstall).not.toHaveBeenCalled();

    pending.resolve(plugin('serialized'));
    await loading;
    expect(await firstUnload).toBeTrue();
    expect(uninstall).toHaveBeenCalledOnceWith('serialized');
    expect(loader.isLoaded('serialized')).toBeFalse();
  });

  it('honors load-unload-load request order instead of stale coalescing', async () => {
    const firstImport = deferred<ElthoriaInstallablePlayerPlugin>();
    const importer = jasmine.createSpy('importPlugin').and.callFake(() =>
      importer.calls.count() === 1
        ? firstImport.promise
        : Promise.resolve(plugin('ordered'))
    );
    const loader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('ordered', '1.0.0', 'extension', importer)],
      trusted()
    );

    const firstLoad = loader.load('ordered');
    const unload = loader.unload('ordered');
    const secondLoad = loader.load('ordered');

    expect(secondLoad).not.toBe(firstLoad);
    firstImport.resolve(plugin('ordered'));
    await firstLoad;
    expect(await unload).toBeTrue();
    await secondLoad;

    expect(importer).toHaveBeenCalledTimes(2);
    expect(loader.isLoaded('ordered')).toBeTrue();
  });

  it('clears in reverse successful-install order', async () => {
    const disposed: string[] = [];
    const first = plugin('first', '1.0.0', () => () => {
      disposed.push('first');
    });
    const second = plugin('second', '1.0.0', () => () => {
      disposed.push('second');
    }, [
      { id: 'first', minimumVersion: '1.0.0' }
    ]);
    const loader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [
        catalog('first', '1.0.0', 'extension', async () => first),
        catalog('second', '1.0.0', 'extension', async () => second)
      ],
      trusted()
    );

    await loader.load('first');
    await loader.load('second');
    await loader.clear();

    expect(disposed).toEqual(['second', 'first']);
    expect(loader.listLoaded()).toEqual([]);
    expect(registry.size).toBe(0);
  });

  it('rejects same-id loads during clear and permits an explicit retry afterward', async () => {
    const disposalStarted = deferred<void>();
    const finishDisposal = deferred<void>();
    let firstInstall = true;
    const importer = jasmine.createSpy('importPlugin').and.callFake(async () =>
      plugin('during-clear', '1.0.0', () => {
        if (!firstInstall) {
          return undefined;
        }
        firstInstall = false;
        return async () => {
          disposalStarted.resolve();
          await finishDisposal.promise;
        };
      })
    );
    const loader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('during-clear', '1.0.0', 'extension', importer)],
      trusted()
    );

    await loader.load('during-clear');
    const clearing = loader.clear();
    await disposalStarted.promise;

    await expectAsync(loader.load('during-clear'))
      .toBeRejectedWithError(/while plugin cleanup is in progress/);
    expect(importer).toHaveBeenCalledTimes(1);

    finishDisposal.resolve();
    await clearing;
    await loader.load('during-clear');

    expect(importer).toHaveBeenCalledTimes(2);
    expect(loader.isLoaded('during-clear')).toBeTrue();
  });

  it('does not skip loaded manifests when reconciliation removes an earlier id', async () => {
    const loader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [
        catalog('removed-externally', '1.0.0', 'extension', async () =>
          plugin('removed-externally')
        ),
        catalog('still-loaded', '1.0.0', 'extension', async () =>
          plugin('still-loaded')
        )
      ],
      trusted()
    );

    await loader.load('removed-externally');
    await loader.load('still-loaded');
    await registry.uninstall('removed-externally');

    expect(loader.listLoaded().map(manifest => manifest.id)).toEqual(['still-loaded']);
  });

  it('returns independent immutable UI snapshots only after successful loads', async () => {
    const payload = { nested: { count: 1 } };
    const loader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('ui-visible', '1.0.0', 'extension', async () =>
        plugin(
          'ui-visible',
          '1.0.0',
          context => {
            context.registerCommand({
              id: 'ui-visible.inspect',
              execute: () => undefined
            });
          },
          undefined,
          {
            commands: ['ui-visible.inspect'],
            uiContributions: [{
              id: 'ui-visible.inspect',
              kind: 'action',
              placement: 'scene-header',
              label: 'Inspect',
              action: {
                kind: 'command',
                commandId: 'ui-visible.inspect',
                payload
              }
            }]
          }
        )
      )],
      trusted()
    );

    await loader.load('ui-visible');
    const first = loader.listLoaded()[0];
    payload.nested.count = 2;
    const second = loader.listLoaded()[0];

    expect(first).not.toBe(second);
    expect(first.contributions!.uiContributions).not.toBe(
      second.contributions!.uiContributions
    );
    expect((first.contributions!.uiContributions![0].action.payload as {
      nested: { count: number }
    }).nested.count).toBe(1);
    expect(Object.isFrozen(first.contributions!.uiContributions![0])).toBeTrue();
    expect(Object.isFrozen(first.contributions!.uiContributions![0].action.payload)).toBeTrue();

    const failedLoader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('ui-failed', '1.0.0', 'extension', async () =>
        plugin(
          'ui-failed',
          '1.0.0',
          () => {
            throw new Error('ui setup failed');
          },
          undefined,
          {
            commands: ['ui-failed.inspect'],
            uiContributions: [{
              id: 'ui-failed.inspect',
              kind: 'action',
              placement: 'scene-header',
              label: 'Inspect',
              action: {
                kind: 'command',
                commandId: 'ui-failed.inspect'
              }
            }]
          }
        )
      )],
      trusted()
    );
    await expectAsync(failedLoader.load('ui-failed'))
      .toBeRejectedWithError('ui setup failed');
    expect(failedLoader.listLoaded()).toEqual([]);
  });

  it('aggregates multiple cleanup failures while reconciling removed records', async () => {
    const loader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [
        catalog('first-failure', '1.0.0', 'extension', async () =>
          plugin('first-failure', '1.0.0', () => () => {
            throw new Error('first disposal failed');
          })
        ),
        catalog('second-failure', '1.0.0', 'extension', async () =>
          plugin('second-failure', '1.0.0', () => () => {
            throw new Error('second disposal failed');
          })
        )
      ],
      trusted()
    );

    await loader.load('first-failure');
    await loader.load('second-failure');

    let error: unknown;
    try {
      await loader.clear();
    } catch (caught) {
      error = caught;
    }

    expect(error instanceof AggregateError).toBeTrue();
    expect((error as AggregateError).errors.length).toBe(2);
    expect(loader.listLoaded()).toEqual([]);
    expect(registry.size).toBe(0);
  });

  it('quarantines a plugin after registry removal with failed cleanup', async () => {
    const importer = jasmine.createSpy('importPlugin').and.callFake(async () =>
      plugin('cleanup-failure', '1.0.0', () => () => {
        throw new Error('disposal failed');
      })
    );
    const loader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('cleanup-failure', '1.0.0', 'extension', importer)],
      trusted()
    );

    await loader.load('cleanup-failure');
    await expectAsync(loader.unload('cleanup-failure'))
      .toBeRejectedWithError(/disposal failed/);

    expect(loader.isLoaded('cleanup-failure')).toBeFalse();
    expect(loader.isQuarantined('cleanup-failure')).toBeTrue();
    expect(registry.get('cleanup-failure')).toBeUndefined();
    await expectAsync(loader.load('cleanup-failure'))
      .toBeRejectedWithError(/quarantined after a cleanup failure/);
    expect(importer).toHaveBeenCalledTimes(1);
  });

  it('keeps an already-queued load quarantined after deferred cleanup failure', async () => {
    const disposalStarted = deferred<void>();
    const finishDisposal = deferred<void>();
    const importer = jasmine.createSpy('importPlugin').and.callFake(async () =>
      plugin('queued-cleanup-failure', '1.0.0', () => async () => {
        disposalStarted.resolve();
        await finishDisposal.promise;
        throw false;
      })
    );
    const loader = new TrustedElthoriaPlayerPluginLoader(
      registry,
      [catalog('queued-cleanup-failure', '1.0.0', 'extension', importer)],
      trusted()
    );
    const originalUninstall = registry.uninstall.bind(registry);
    spyOn(registry, 'uninstall').and.callFake(async id => {
      try {
        return await originalUninstall(id);
      } catch {
        throw false;
      }
    });

    await loader.load('queued-cleanup-failure');
    const unloading = loader.unload('queued-cleanup-failure');
    await disposalStarted.promise;
    const queuedLoad = loader.load('queued-cleanup-failure');

    finishDisposal.resolve();
    await unloading.then(
      () => fail('Expected deferred cleanup to fail.'),
      error => expect(error).toBeFalse()
    );
    await expectAsync(queuedLoad)
      .toBeRejectedWithError(/quarantined after a cleanup failure/);

    expect(loader.isQuarantined('queued-cleanup-failure')).toBeTrue();
    expect(registry.get('queued-cleanup-failure')).toBeUndefined();
    expect(importer).toHaveBeenCalledTimes(1);
  });

  it('allowlists exact id and version pairs', () => {
    const policy = createElthoriaPlayerPluginAllowlist([
      { id: 'allowed', version: '1.0.0' }
    ]);

    expect(policy.allows({
      id: 'allowed',
      version: '1.0.0',
      kind: 'extension'
    })).toBeTrue();
    expect(policy.allows({
      id: 'allowed',
      version: '2.0.0',
      kind: 'extension'
    })).toBeFalse();
    expect(policy.allows({
      id: 'other',
      version: '1.0.0',
      kind: 'extension'
    })).toBeFalse();
  });

  function trusted() {
    return { allows: () => true };
  }

  function catalog(
    id: string,
    version: string,
    kind: string,
    importPlugin: () => Promise<ElthoriaInstallablePlayerPlugin>
  ): ElthoriaPlayerPluginCatalogEntry {
    return {
      id,
      version,
      kind: kind as ElthoriaPlayerPluginKind,
      importPlugin
    };
  }

  function plugin(
    id: string,
    version = '1.0.0',
    setup: ElthoriaPlayerPluginDefinition['setup'] = () => undefined,
    dependencies?: readonly { id: string; minimumVersion?: string }[],
    contributions?: ElthoriaPlayerPluginContributions
  ): ElthoriaPlayerPluginDefinition {
    const manifest: ElthoriaPlayerPluginManifest & { readonly kind: 'extension' } = {
      schemaVersion: ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION,
      id,
      name: id,
      version,
      kind: 'extension',
      requirements: {
        playerCoreApiVersion: 1,
        pluginApiVersion: ELTHORIA_PLAYER_PLUGIN_API_VERSION
      },
      dependencies,
      contributions
    };
    return defineElthoriaPlayerPlugin({ manifest, setup });
  }

  function createHost(): ElthoriaPlayerPluginHost {
    return {
      viewModel$: new BehaviorSubject({} as ScenePlayerViewModel),
      events$: new Subject<ScenePlayerExtensionEvent>(),
      registerCommand: () => () => undefined,
      registerExtension: () => () => undefined,
      registerIntegration: () => () => undefined
    };
  }

  function deferred<T>() {
    let resolve!: (value: T) => void;
    let reject!: (reason?: unknown) => void;
    const promise = new Promise<T>((resolvePromise, rejectPromise) => {
      resolve = resolvePromise;
      reject = rejectPromise;
    });
    return { promise, resolve, reject };
  }
});