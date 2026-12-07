import { BehaviorSubject } from 'rxjs';

import { ScenePlayerCommandRegistry } from '../scene-player-command-registry';
import {
  ScenePlayerViewModel
} from '../scene-player-contracts.model';
import {
  ScenePlayerExtensionEvent,
  ScenePlayerExtensionRegistry
} from '../scene-player-extension';
import { ScenePlayerIntegrationRegistry } from '../scene-player-integration-registry';
import {
  ELTHORIA_PLAYER_PLUGIN_API_VERSION,
  ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION,
  ELTHORIA_PLAYER_PLUGIN_STATE_API_VERSION,
  ElthoriaPlayerPluginContext,
  ElthoriaPlayerPluginManifest,
  compareSemanticVersions,
  defineElthoriaPlayerPlugin,
  defineElthoriaSystemModule,
  isSemanticVersion,
  validateElthoriaPlayerPluginManifest
} from './elthoria-player-plugin.model';
import { ElthoriaPlayerPluginRegistry } from './elthoria-player-plugin-registry';

describe('ElthoriaPlayerPluginRegistry', () => {
  const viewModel$ = new BehaviorSubject({} as ScenePlayerViewModel);
  let commands: ScenePlayerCommandRegistry;
  let extensions: ScenePlayerExtensionRegistry;
  let integrations: ScenePlayerIntegrationRegistry;
  let registry: ElthoriaPlayerPluginRegistry;
  let pluginStateValues: Map<string, string>;

  beforeEach(() => {
    commands = new ScenePlayerCommandRegistry();
    extensions = new ScenePlayerExtensionRegistry();
    integrations = new ScenePlayerIntegrationRegistry();
    pluginStateValues = new Map<string, string>();
    registry = new ElthoriaPlayerPluginRegistry({
      viewModel$,
      events$: extensions.events$,
      registerCommand: command => commands.register(command),
      registerExtension: extension => extensions.register(extension),
      registerIntegration: integration => integrations.register(integration)
    }, {
      pluginState: {
        apiVersion: ELTHORIA_PLAYER_PLUGIN_STATE_API_VERSION,
        store: {
          read: (pluginId, key) =>
            pluginStateValues.get(`${pluginId}:${key}`),
          write: (pluginId, key, value) => {
            pluginStateValues.set(`${pluginId}:${key}`, value);
          },
          remove: (pluginId, key) => {
            pluginStateValues.delete(`${pluginId}:${key}`);
          }
        }
      },
      worldSimulation: {
        read: {} as never,
        command: {} as never,
        readApiVersion: 'elthoria.world-simulation-read-api.v1',
        commandApiVersion: 'elthoria.world-simulation-command-api.v1'
      }
    });
  });

  it('owns every contribution and disposes it with the plugin', async () => {
    const events: ScenePlayerExtensionEvent['type'][] = [];
    let pluginDisposed = false;
    const installed = await registry.install(defineElthoriaSystemModule({
      manifest: manifest('test.rules'),
      setup: context => {
        context.registerCommand({
          id: 'test.rules.roll',
          execute: (payload: { modifier: number }) => payload.modifier + 10
        });
        context.registerExtension({
          id: 'test.rules.events',
          onEvent: event => events.push(event.type)
        });
        return () => {
          pluginDisposed = true;
        };
      }
    }));

    expect(registry.list().map(entry => entry.id)).toEqual(['test.rules']);
    expect(await commands.execute('test.rules.roll', { modifier: 2 })).toBe(12);
    extensions.emit({ type: 'stopped' });
    expect(events).toEqual(['stopped']);

    expect(await installed.dispose()).toBeTrue();
    expect(pluginDisposed).toBeTrue();
    expect(commands.size).toBe(0);
    expect(extensions.size).toBe(0);
    expect(registry.size).toBe(0);
  });

  it('rolls back registrations when setup fails', async () => {
    await expectAsync(registry.install(defineElthoriaPlayerPlugin({
      manifest: {
        ...manifest('test.broken'),
        kind: 'extension'
      },
      setup: context => {
        context.registerCommand({
          id: 'test.broken.command',
          execute: () => undefined
        });
        throw new Error('setup failed');
      }
    }))).toBeRejectedWithError('setup failed');

    expect(commands.size).toBe(0);
    expect(registry.size).toBe(0);
  });

  it('closes retained plugin contexts after uninstall and setup rollback', async () => {
    let installedContext: ElthoriaPlayerPluginContext | undefined;
    const installed = await registry.install(defineElthoriaPlayerPlugin({
      manifest: {
        ...manifest('test.retained-context'),
        kind: 'extension',
        requirements: baseRequirements()
      },
      setup: context => {
        installedContext = context;
      }
    }));

    expect(await installed.dispose()).toBeTrue();
    expect(() => installedContext!.registerCommand({
      id: 'test.retained-context.late-command',
      execute: () => undefined
    })).toThrowError(/context is no longer active/);
    expect(() => installedContext!.registerExtension({
      id: 'test.retained-context.late-extension',
      onEvent: () => undefined
    })).toThrowError(/context is no longer active/);
    expect(() => installedContext!.registerIntegration({
      id: 'test.retained-context.late-integration',
      adapter: {} as never
    })).toThrowError(/context is no longer active/);
    expect(commands.size).toBe(0);
    expect(extensions.size).toBe(0);
    expect(integrations.size).toBe(0);

    let rolledBackContext: ElthoriaPlayerPluginContext | undefined;
    await expectAsync(registry.install(defineElthoriaPlayerPlugin({
      manifest: {
        ...manifest('test.retained-rollback-context'),
        kind: 'extension',
        requirements: baseRequirements()
      },
      setup: context => {
        rolledBackContext = context;
        throw new Error('rollback closes context');
      }
    }))).toBeRejectedWithError('rollback closes context');

    expect(() => rolledBackContext!.registerCommand({
      id: 'test.retained-rollback-context.late-command',
      execute: () => undefined
    })).toThrowError(/context is no longer active/);
    expect(commands.size).toBe(0);
  });

  it('enforces dependency order and protects installed dependencies', async () => {
    await registry.install(defineElthoriaPlayerPlugin({
      manifest: {
        ...manifest('test.base'),
        kind: 'extension',
        version: '1.2.0',
        requirements: baseRequirements()
      },
      setup: () => undefined
    }));
    await registry.install(defineElthoriaPlayerPlugin({
      manifest: {
        ...manifest('test.consumer'),
        kind: 'integration',
        requirements: baseRequirements(),
        dependencies: [{
          id: 'test.base',
          minimumVersion: '1.1.0'
        }]
      },
      setup: () => undefined
    }));

    await expectAsync(registry.uninstall('test.base')).toBeRejectedWithError(
      /test.consumer.*depends on it/
    );
    expect(await registry.uninstall('test.consumer')).toBeTrue();
    expect(await registry.uninstall('test.base')).toBeTrue();
  });

  it('orders semantic prereleases for minimum dependency checks', () => {
    expect(compareSemanticVersions('1.0.0-beta.2', '1.0.0-beta.10'))
      .toBeLessThan(0);
    expect(compareSemanticVersions('1.0.0-beta.10', '1.0.0'))
      .toBeLessThan(0);
    expect(compareSemanticVersions('1.0.0', '1.0.0-beta.10'))
      .toBeGreaterThan(0);
  });

  it('accepts SemVer identifiers and rejects invalid numeric prereleases', () => {
    expect(isSemanticVersion('1.0.0-alpha.1+build.01')).toBeTrue();
    expect(isSemanticVersion('1.0.0-0')).toBeTrue();
    expect(isSemanticVersion('1.0.0-01')).toBeFalse();
    expect(isSemanticVersion('1.0.0-alpha..1')).toBeFalse();
    expect(isSemanticVersion('1.0.0+build..1')).toBeFalse();
  });

  it('validates declarative UI contributions and JSON-safe command payloads', () => {
    const valid = {
      ...manifest('test.ui'),
      kind: 'extension' as const,
      requirements: baseRequirements(),
      contributions: {
        commands: ['test.ui.inspect'],
        uiContributions: [{
          id: 'test.ui.inspect',
          kind: 'action' as const,
          placement: 'scene-command-panel' as const,
          label: 'Inspect',
          action: {
            kind: 'command' as const,
            commandId: 'test.ui.inspect',
            payload: { nested: ['safe', 1, true, null] }
          }
        }]
      }
    };
    expect(validateElthoriaPlayerPluginManifest(valid)).toEqual([]);

    const cyclic: Record<string, unknown> = {};
    cyclic['self'] = cyclic;
    const invalid = {
      ...valid,
      contributions: {
        commands: [],
        uiContributions: [
          {
            ...valid.contributions.uiContributions[0],
            id: ' ',
            label: 42,
            order: Number.POSITIVE_INFINITY,
            action: {
              kind: 'command' as const,
              commandId: 'test.ui.missing',
              payload: {
                cyclic,
                missing: undefined,
                nonFinite: Number.NaN
              }
            }
          },
          valid.contributions.uiContributions[0],
          valid.contributions.uiContributions[0]
        ]
      }
    } as unknown as ElthoriaPlayerPluginManifest;
    const errors = validateElthoriaPlayerPluginManifest(invalid).join(' ');
    expect(errors).toContain('non-empty id');
    expect(errors).toContain('order must be a finite number');
    expect(errors).toContain('not listed in contributions.commands');
    expect(errors).toContain('must not contain cycles');
    expect(errors).toContain('must contain only finite numbers');
    expect(errors).toContain('must not be undefined');
    expect(errors).toContain('duplicate UI contribution id');
  });

  it('rejects malformed runtime manifests without throwing raw TypeErrors', () => {
    const malformed: unknown[] = [
      null,
      42,
      {
        ...manifest('test.malformed-scalars'),
        id: 42,
        name: {},
        description: Symbol('description'),
        version: false,
        kind: null
      },
      {
        ...manifest('test.malformed-requirements'),
        requirements: null
      },
      {
        ...manifest('test.malformed-dependencies'),
        dependencies: {}
      },
      {
        ...manifest('test.malformed-dependency-record'),
        dependencies: [null]
      },
      {
        ...manifest('test.malformed-contributions'),
        contributions: { commands: {} }
      },
      {
        ...manifest('test.malformed-ui-array'),
        contributions: { uiContributions: {} }
      }
    ];

    for (const candidate of malformed) {
      let errors: readonly string[] = [];
      expect(() => {
        errors = validateElthoriaPlayerPluginManifest(candidate);
      }).not.toThrow();
      expect(errors.length).toBeGreaterThan(0);
    }
  });

  it('rejects revoked proxies without throwing raw runtime errors', () => {
    const revokedManifest = Proxy.revocable({}, {});
    revokedManifest.revoke();

    let manifestErrors: readonly string[] = [];
    expect(() => {
      manifestErrors = validateElthoriaPlayerPluginManifest(revokedManifest.proxy);
    }).not.toThrow();
    expect(manifestErrors.join(' ')).toContain('Plugin manifest must be an object.');

    const revokedContributions = Proxy.revocable([], {});
    revokedContributions.revoke();
    const candidate = {
      ...manifest('test.revoked-proxy'),
      contributions: {
        uiContributions: revokedContributions.proxy
      }
    };

    let contributionErrors: readonly string[] = [];
    expect(() => {
      contributionErrors = validateElthoriaPlayerPluginManifest(candidate);
    }).not.toThrow();
    expect(contributionErrors.join(' ')).toContain('could not be inspected safely');
  });

  it('rejects UI descriptor and action accessors without invoking them', () => {
    const contributions = {
      commands: ['test.accessors.label', 'test.accessors.action'],
      uiContributions: [
        {
          id: 'test.accessors.label',
          kind: 'action' as const,
          placement: 'scene-header' as const,
          label: 'Label',
          action: {
            kind: 'command' as const,
            commandId: 'test.accessors.label',
            payload: { safe: true }
          }
        },
        {
          id: 'test.accessors.action',
          kind: 'action' as const,
          placement: 'scene-footer-actions' as const,
          label: 'Action',
          action: {
            kind: 'command' as const,
            commandId: 'test.accessors.action'
          }
        }
      ]
    };
    Object.defineProperty(contributions.uiContributions[0], 'label', {
      configurable: true,
      enumerable: true,
      get: () => {
        throw new Error('label getter invoked');
      }
    });
    Object.defineProperty(contributions.uiContributions[0].action, 'payload', {
      configurable: true,
      enumerable: true,
      get: () => {
        throw new Error('payload getter invoked');
      }
    });
    Object.defineProperty(contributions.uiContributions[1], 'action', {
      configurable: true,
      enumerable: true,
      get: () => {
        throw new Error('action getter invoked');
      }
    });

    const candidate = {
      ...manifest('test.accessors'),
      kind: 'extension' as const,
      requirements: baseRequirements(),
      contributions
    };
    let errors: readonly string[] = [];
    expect(() => {
      errors = validateElthoriaPlayerPluginManifest(candidate);
    }).not.toThrow();
    expect(errors.join(' ')).toContain('must be a data property');
    expect(errors.join(' ')).not.toContain('getter invoked');
  });

  it('rejects sparse, custom, symbol-keyed, accessor, and overridden JSON payloads', () => {
    const customArray = [1];
    Object.setPrototypeOf(customArray, { custom: true });

    const overriddenArray = [1];
    Object.defineProperty(overriddenArray, 'map', {
      configurable: true,
      enumerable: false,
      value: () => {
        throw new Error('map invoked');
      }
    });

    const symbolPayload: Record<string, unknown> = { safe: true };
    Object.defineProperty(symbolPayload, Symbol('unsafe'), {
      configurable: true,
      enumerable: true,
      value: true
    });

    const accessorPayload: Record<string, unknown> = { safe: true };
    Object.defineProperty(accessorPayload, 'unsafe', {
      configurable: true,
      enumerable: true,
      get: () => {
        throw new Error('payload getter invoked');
      }
    });

    const customObject = { safe: true };
    Object.setPrototypeOf(customObject, { custom: true });

    const cases: Array<{ payload: unknown; message: string }> = [
      { payload: new Array(1), message: 'must not be sparse' },
      { payload: customArray, message: 'standard Array prototype' },
      { payload: overriddenArray, message: 'unsupported own key "map"' },
      { payload: symbolPayload, message: 'must not contain symbol keys' },
      { payload: accessorPayload, message: 'must be a data property' },
      { payload: customObject, message: 'only plain objects and arrays' }
    ];

    for (const { payload, message } of cases) {
      const candidate = {
        ...manifest('test.json-payload'),
        kind: 'extension' as const,
        requirements: baseRequirements(),
        contributions: {
          commands: ['test.json-payload.inspect'],
          uiContributions: [{
            id: 'test.json-payload.inspect',
            kind: 'action' as const,
            placement: 'scene-command-panel' as const,
            label: 'Inspect',
            action: {
              kind: 'command' as const,
              commandId: 'test.json-payload.inspect',
              payload
            }
          }]
        }
      };
      const errors = validateElthoriaPlayerPluginManifest(candidate).join(' ');
      expect(errors).toContain(message);
    }
  });

  it('rejects unknown contribution fields', () => {
    const candidate = {
      ...manifest('test.unknown-contribution-field'),
      kind: 'extension' as const,
      requirements: baseRequirements(),
      contributions: {
        commands: [],
        unexpected: ['test.unknown']
      }
    };
    const errors = validateElthoriaPlayerPluginManifest(candidate).join(' ');
    expect(errors).toContain('unsupported field "unexpected"');
  });

  it('rejects unknown manifest metadata fields instead of silently dropping them', () => {
    const topLevel = {
      ...manifest('test.unknown-top-level'),
      unexpected: true
    };
    const requirements = {
      ...manifest('test.unknown-requirements'),
      requirements: {
        ...baseRequirements(),
        unexpected: true
      }
    };
    const dependency = {
      ...manifest('test.unknown-dependency'),
      dependencies: [{
        id: 'test.base',
        unexpected: true
      }]
    };
    const ownProto = {
      ...manifest('test.unknown-proto')
    };
    Object.defineProperty(ownProto, '__proto__', {
      configurable: true,
      enumerable: true,
      value: { unexpected: true },
      writable: true
    });

    for (const { candidate, field } of [
      { candidate: topLevel, field: 'unexpected' },
      { candidate: requirements, field: 'unexpected' },
      { candidate: dependency, field: 'unexpected' },
      { candidate: ownProto, field: '__proto__' }
    ]) {
      expect(validateElthoriaPlayerPluginManifest(candidate).join(' '))
        .toContain(`unsupported field "${field}"`);
    }
  });

  it('clones an own __proto__ JSON key as data', async () => {
    const payload = { nested: true };
    Object.defineProperty(payload, '__proto__', {
      configurable: true,
      enumerable: true,
      value: { preserved: true },
      writable: true
    });
    const sourceManifest = {
      ...manifest('test.proto'),
      kind: 'extension' as const,
      requirements: baseRequirements(),
      contributions: {
        commands: ['test.proto.inspect'],
        uiContributions: [{
          id: 'test.proto.inspect',
          kind: 'action' as const,
          placement: 'scene-footer-actions' as const,
          label: 'Inspect',
          action: {
            kind: 'command' as const,
            commandId: 'test.proto.inspect',
            payload
          }
        }]
      }
    };

    const installed = await registry.install(defineElthoriaPlayerPlugin({
      manifest: sourceManifest,
      setup: context => {
        context.registerCommand({
          id: 'test.proto.inspect',
          execute: () => undefined
        });
      }
    }));
    const clonedPayload = installed.manifest.contributions!.uiContributions![0]
      .action.payload as unknown as { readonly [key: string]: unknown };

    expect(Object.prototype.hasOwnProperty.call(clonedPayload, '__proto__')).toBeTrue();
    expect(Object.getPrototypeOf(clonedPayload)).toBe(Object.prototype);
    expect((clonedPayload['__proto__'] as { preserved: boolean }).preserved)
      .toBeTrue();
  });

  it('requires UI action commands to be registered by their owning plugin', async () => {
    await registry.install(defineElthoriaPlayerPlugin({
      manifest: {
        ...manifest('test.command-owner'),
        kind: 'extension',
        requirements: baseRequirements(),
        contributions: {
          commands: ['shared.inspect']
        }
      },
      setup: context => {
        context.registerCommand({
          id: 'shared.inspect',
          execute: () => 'owned'
        });
      }
    }));

    await expectAsync(registry.install(defineElthoriaPlayerPlugin({
      manifest: {
        ...manifest('test.command-borrower'),
        kind: 'extension',
        requirements: baseRequirements(),
        contributions: {
          commands: ['shared.inspect'],
          uiContributions: [{
            id: 'borrowed-inspect',
            kind: 'action',
            placement: 'scene-command-panel',
            label: 'Borrow inspect',
            action: {
              kind: 'command',
              commandId: 'shared.inspect'
            }
          }]
        }
      },
      setup: () => undefined
    }))).toBeRejectedWithError(
      /test\.command-borrower.*register UI command "shared\.inspect" during setup/
    );

    expect(await commands.execute('shared.inspect', undefined)).toBe('owned');
    expect(registry.list().map(entry => entry.id)).toEqual(['test.command-owner']);
  });

  it('deep-copies and freezes installed UI contribution data', async () => {
    const payload = { nested: { count: 1 } };
    const sourceManifest = {
      ...manifest('test.ui-immutable'),
      kind: 'extension' as const,
      requirements: baseRequirements(),
      contributions: {
        commands: ['test.ui-immutable.inspect'],
        uiContributions: [{
          id: 'test.ui-immutable.inspect',
          kind: 'action' as const,
          placement: 'scene-footer-actions' as const,
          label: 'Inspect',
          action: {
            kind: 'command' as const,
            commandId: 'test.ui-immutable.inspect',
            payload
          }
        }]
      }
    };

    const installed = await registry.install(defineElthoriaPlayerPlugin({
      manifest: sourceManifest,
      setup: context => {
        context.registerCommand({
          id: 'test.ui-immutable.inspect',
          execute: () => undefined
        });
      }
    }));
    const contribution = installed.manifest.contributions!.uiContributions![0];

    expect(installed.manifest).not.toBe(sourceManifest);
    expect(Object.isFrozen(contribution)).toBeTrue();
    expect(Object.isFrozen(contribution.action)).toBeTrue();
    expect(Object.isFrozen(contribution.action.payload)).toBeTrue();
    expect(Object.isFrozen((contribution.action.payload as { nested: object }).nested)).toBeTrue();

    payload.nested.count = 2;
    expect((contribution.action.payload as { nested: { count: number } }).nested.count)
      .toBe(1);
    expect(() => {
      (contribution.action.payload as { nested: { count: number } }).nested.count = 3;
    }).toThrow();
  });

  it('reports manifest and host compatibility failures without setup', async () => {
    let setupCalled = false;
    const futureManifest = manifest('test.future');
    const incompatible = {
      ...futureManifest,
      requirements: {
        ...futureManifest.requirements,
        playerCoreApiVersion: 2
      }
    };

    expect(validateElthoriaPlayerPluginManifest(incompatible).length).toBe(0);
    await expectAsync(registry.install(defineElthoriaSystemModule({
      manifest: incompatible,
      setup: () => {
        setupCalled = true;
      }
    }))).toBeRejectedWithError(/requires player-core API 2/);
    expect(setupCalled).toBeFalse();
  });

  it('namespaces persistent JSON state and invalidates retained handles on disposal', async () => {
    const contexts: ElthoriaPlayerPluginContext[] = [];
    let restored: unknown;
    const definition = defineElthoriaPlayerPlugin({
      manifest: {
        ...manifest('test.persistent-state'),
        kind: 'extension',
        requirements: {
          ...baseRequirements(),
          pluginStateApiVersion: ELTHORIA_PLAYER_PLUGIN_STATE_API_VERSION
        }
      },
      setup: async context => {
        contexts.push(context);
        restored = await context.state!.get('world:7');
        if (restored === undefined) {
          await context.state!.set('world:7', {
            counter: 1,
            history: ['first']
          });
        }
      }
    });

    const installed = await registry.install(definition);
    expect(restored).toBeUndefined();
    expect(installed.manifest.requirements.pluginStateApiVersion)
      .toBe(ELTHORIA_PLAYER_PLUGIN_STATE_API_VERSION);
    expect(pluginStateValues.get('test.persistent-state:world:7'))
      .toBe('{"counter":1,"history":["first"]}');

    expect(await installed.dispose()).toBeTrue();
    await expectAsync(contexts[0].state!.get('world:7'))
      .toBeRejectedWithError(/context is no longer active/);

    await registry.install(definition);
    expect(restored).toEqual({ counter: 1, history: ['first'] });

    let isolated: unknown;
    await registry.install(defineElthoriaPlayerPlugin({
      manifest: {
        ...manifest('test.other-state-owner'),
        kind: 'extension',
        requirements: {
          ...baseRequirements(),
          pluginStateApiVersion: ELTHORIA_PLAYER_PLUGIN_STATE_API_VERSION
        }
      },
      setup: async context => {
        isolated = await context.state!.get('world:7');
      }
    }));
    expect(isolated).toBeUndefined();
  });

  it('rejects state-dependent modules before setup when the host omits the state API', async () => {
    let setupCalled = false;
    const unavailable = new ElthoriaPlayerPluginRegistry({
      viewModel$,
      events$: extensions.events$,
      registerCommand: command => commands.register(command),
      registerExtension: extension => extensions.register(extension),
      registerIntegration: integration => integrations.register(integration)
    }, {
      worldSimulation: {
        read: {} as never,
        command: {} as never,
        readApiVersion: 'elthoria.world-simulation-read-api.v1',
        commandApiVersion: 'elthoria.world-simulation-command-api.v1'
      }
    });
    const requiredManifest = manifest('test.state-required');

    await expectAsync(unavailable.install(defineElthoriaSystemModule({
      manifest: {
        ...requiredManifest,
        requirements: {
          ...requiredManifest.requirements,
          pluginStateApiVersion: ELTHORIA_PLAYER_PLUGIN_STATE_API_VERSION
        }
      },
      setup: () => {
        setupCalled = true;
      }
    }))).toBeRejectedWithError(/requires plugin state API 1; host provides none/);
    expect(setupCalled).toBeFalse();
  });

  function manifest(id: string): ElthoriaPlayerPluginManifest & {
    readonly kind: 'system-module';
  } {
    return {
      schemaVersion: ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION,
      id,
      name: id,
      version: '1.0.0',
      kind: 'system-module',
      requirements: {
        ...baseRequirements(),
        worldSimulationReadApiVersion:
          'elthoria.world-simulation-read-api.v1',
        worldSimulationCommandApiVersion:
          'elthoria.world-simulation-command-api.v1'
      }
    };
  }

  function baseRequirements() {
    return {
      playerCoreApiVersion: 1,
      pluginApiVersion: ELTHORIA_PLAYER_PLUGIN_API_VERSION
    };
  }
});