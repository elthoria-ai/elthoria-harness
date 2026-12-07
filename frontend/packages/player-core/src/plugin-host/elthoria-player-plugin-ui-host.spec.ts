import { of } from 'rxjs';

import {
  ELTHORIA_PLAYER_PLUGIN_API_VERSION,
  type ElthoriaInstallablePlayerPlugin,
  type ElthoriaPlayerPluginDefinition,
  type ElthoriaPlayerPluginHost,
  type ElthoriaPlayerPluginManifest,
  type ElthoriaPlayerUiContribution
} from '../plugin';
import type {
  ElthoriaPlayerPluginCatalogEntry
} from './elthoria-trusted-player-plugin-loader';
import type {
  ScenePlayerViewModel
} from '../scene-player-contracts.model';
import type {
  ScenePlayerExtensionEvent
} from '../scene-player-extension';
import type {
  ScenePlayerCommandRegistration
} from '../scene-player-command-registry';
import {
  ELTHORIA_PLAYER_PLUGIN_UI_FEEDBACK_MAX_LENGTH,
  TrustedElthoriaPlayerPluginUiHostController
} from './elthoria-player-plugin-ui-host';

describe('TrustedElthoriaPlayerPluginUiHostController', () => {
  it('projects a pending contribution and records the command result', async () => {
    const command = deferred<string>();
    const host = createHost(command.promise);
    const contribution = contributionFor('inspect', 'Inspect');
    const controller = createController(host, [
      plugin('rules', '1.0.0', contribution, 'inspect')
    ]);

    await controller.start();
    const projected = controller.snapshot.contributions['scene-header'][0];
    const activation = controller.activate(projected);

    await Promise.resolve();
    expect(controller.snapshot.commandStatus).toBe('pending');
    expect(controller.snapshot.pendingContribution).toBe(projected);

    command.resolve('Inspection complete.');
    await activation;

    expect(controller.snapshot.commandStatus).toBe('success');
    expect(controller.snapshot.message).toBe('Inspection complete.');
    expect(controller.snapshot.pendingContribution).toBeNull();
    expect(host.executed).toEqual(['inspect']);
  });

  it('captures command failures without losing the projected descriptor', async () => {
    const host = createHost(Promise.reject(new Error('command failed')));
    const contribution = contributionFor('inspect', 'Inspect');
    const controller = createController(host, [
      plugin('rules', '1.0.0', contribution, 'inspect')
    ]);

    await controller.start();
    const projected = controller.snapshot.contributions['scene-header'][0];
    await controller.activate(projected);

    expect(controller.snapshot.commandStatus).toBe('error');
    expect(controller.snapshot.message).toBe('command failed');
    expect(controller.snapshot.contributions['scene-header'][0]).toBe(projected);
  });

  it('publishes only bounded, explicitly displayable command feedback', async () => {
    const feedbackFor = async (result: unknown): Promise<string | null> => {
      const controller = createController(createHost(Promise.resolve(result)), [
        plugin('rules', '1.0.0', contributionFor('inspect', 'Inspect'), 'inspect')
      ]);
      await controller.start();
      await controller.activate(
        controller.snapshot.contributions['scene-header'][0]
      );
      return controller.snapshot.message;
    };

    expect(await feedbackFor('  Inspection complete.  '))
      .toBe('Inspection complete.');
    expect(await feedbackFor({ message: '  Scene ready.  ', detail: 'ignored' }))
      .toBe('Scene ready.');
    expect(await feedbackFor('   ')).toBeNull();
    expect(await feedbackFor(null)).toBeNull();
    expect(await feedbackFor({ detail: 'not for the live region' })).toBeNull();

    const oversized = 'x'.repeat(
      ELTHORIA_PLAYER_PLUGIN_UI_FEEDBACK_MAX_LENGTH + 25
    );
    const bounded = await feedbackFor(oversized);
    expect(bounded?.length).toBe(ELTHORIA_PLAYER_PLUGIN_UI_FEEDBACK_MAX_LENGTH);
    expect(bounded?.endsWith('…')).toBeTrue();
  });

  it('rejects stale clones and does not execute them', async () => {
    const host = createHost();
    const contribution = contributionFor('inspect', 'Inspect');
    const controller = createController(host, [
      plugin('rules', '1.0.0', contribution, 'inspect')
    ]);

    await controller.start();
    const staleClone = {
      ...controller.snapshot.contributions['scene-header'][0],
      action: {
        ...controller.snapshot.contributions['scene-header'][0].action
      }
    };

    await controller.activate(staleClone);

    expect(controller.snapshot.commandStatus).toBe('error');
    expect(controller.snapshot.message).toMatch(/stale|unregistered/);
    expect(host.executed).toEqual([]);
  });

  it('rejects stale owner references and version metadata', async () => {
    const host = createHost();
    const contribution = contributionFor('inspect', 'Inspect');
    const controller = createController(host, [
      plugin('rules', '1.0.0', contribution, 'inspect')
    ]);

    await controller.start();
    const oldReference = controller.snapshot.contributions['scene-header'][0];
    await controller.stop();
    await controller.start();

    await controller.activate(oldReference);
    expect(controller.snapshot.commandStatus).toBe('error');
    expect(controller.snapshot.message).toMatch(/stale|unregistered/);

    const liveReference = controller.snapshot.contributions['scene-header'][0];
    const internals = controller as unknown as {
      registry: {
        get(id: string): ElthoriaPlayerPluginManifest | undefined;
      };
    };
    const originalGet = internals.registry.get.bind(internals.registry);
    internals.registry.get = id => {
      const manifest = originalGet(id);
      return manifest ? { ...manifest, version: '2.0.0' } : undefined;
    };

    await controller.activate(liveReference);
    expect(controller.snapshot.commandStatus).toBe('error');
    expect(controller.snapshot.message).toMatch(/stale/);
  });

  it('keeps duplicate contribution ids distinct by owner and reference', async () => {
    const host = createHost();
    const first = contributionFor('first', 'Shared');
    const second = contributionFor('second', 'Shared');
    const controller = createController(host, [
      plugin('first-plugin', '1.0.0', first, 'first'),
      plugin('second-plugin', '1.0.0', second, 'second')
    ], ['first-plugin', 'second-plugin']);

    await controller.start();
    const projected = controller.snapshot.contributions['scene-header'];
    expect(projected.length).toBe(2);
    expect(projected[0].id).toBe(projected[1].id);
    expect(projected[0]).not.toBe(projected[1]);

    await controller.activate(projected[1]);
    await controller.activate(projected[0]);

    expect(host.executed).toEqual(['second', 'first']);
  });

  it('serializes activations per host without blocking another route instance', async () => {
    const firstCommand = deferred<void>();
    const firstHost = createHost(firstCommand.promise);
    const secondHost = createHost();
    const first = createController(firstHost, [
      plugin('first-route', '1.0.0', contributionFor('inspect', 'Inspect'), 'inspect')
    ]);
    const second = createController(secondHost, [
      plugin('second-route', '1.0.0', contributionFor('inspect', 'Inspect'), 'inspect')
    ]);

    await Promise.all([first.start(), second.start()]);
    const firstActivation = first.activate(
      first.snapshot.contributions['scene-header'][0]
    );
    await Promise.resolve();
    const secondActivation = second.activate(
      second.snapshot.contributions['scene-header'][0]
    );
    await Promise.resolve();
    await Promise.resolve();

    expect(first.snapshot.commandStatus).toBe('pending');
    expect(second.snapshot.commandStatus).toBe('success');
    expect(secondHost.executed).toEqual(['inspect']);

    firstCommand.resolve();
    await Promise.all([firstActivation, secondActivation]);
  });

  it('invalidates a deferred load when stopped', async () => {
    const imported = deferred<ElthoriaInstallablePlayerPlugin>();
    const host = createHost();
    const controller = createControllerWithCatalog(host, [{
      id: 'rules',
      version: '1.0.0',
      kind: 'extension',
      importPlugin: () => imported.promise
    }], ['rules']);

    const start = controller.start();
    await Promise.resolve();
    expect(controller.snapshot.phase).toBe('loading');

    const stop = controller.stop();
    expect(controller.snapshot.phase).toBe('stopped');
    expect(controller.snapshot.contributions['scene-header']).toEqual([]);
    expect(controller.snapshot.pendingContribution).toBeNull();

    imported.resolve(plugin('rules', '1.0.0', contributionFor('inspect', 'Inspect'), 'inspect'));
    await Promise.all([start, stop]);

    expect(controller.snapshot.phase).toBe('stopped');
    expect(controller.snapshot.contributions['scene-header']).toEqual([]);
  });

  it('ignores a deferred command completion after stop', async () => {
    const command = deferred<void>();
    const host = createHost(command.promise);
    const controller = createController(host, [
      plugin('rules', '1.0.0', contributionFor('inspect', 'Inspect'), 'inspect')
    ]);

    await controller.start();
    const projected = controller.snapshot.contributions['scene-header'][0];
    const activation = controller.activate(projected);
    await Promise.resolve();
    expect(controller.snapshot.commandStatus).toBe('pending');

    const stop = controller.stop();
    expect(controller.snapshot.phase).toBe('stopped');
    command.resolve();
    await Promise.all([activation, stop]);

    expect(controller.snapshot.phase).toBe('stopped');
    expect(controller.snapshot.commandStatus).toBe('idle');
    expect(controller.snapshot.pendingContribution).toBeNull();
  });

  it('waits for an active command before disposing its plugin', async () => {
    const command = deferred<void>();
    const host = createHost(command.promise);
    let disposed = false;
    const controller = createController(host, [
      plugin(
        'rules',
        '1.0.0',
        contributionFor('inspect', 'Inspect'),
        'inspect',
        () => {
          disposed = true;
        }
      )
    ]);

    await controller.start();
    const activation = controller.activate(
      controller.snapshot.contributions['scene-header'][0]
    );
    await Promise.resolve();

    const stop = controller.stop();
    await Promise.resolve();
    expect(controller.snapshot.phase).toBe('stopped');
    expect(disposed).toBeFalse();

    command.resolve();
    await Promise.all([activation, stop]);
    expect(disposed).toBeTrue();
  });

  it('bounds plugin startup so a stalled importer cannot block the host', async () => {
    const imported = deferred<ElthoriaInstallablePlayerPlugin>();
    const controller = createControllerWithCatalog(createHost(), [{
      id: 'rules',
      version: '1.0.0',
      kind: 'extension',
      importPlugin: () => imported.promise
    }], ['rules'], 1);

    await controller.start();

    expect(controller.snapshot.phase).toBe('error');
    expect(controller.snapshot.message).toMatch(/Timed out.*rules/);
    expect(controller.snapshot.contributions['scene-header']).toEqual([]);

    imported.resolve(
      plugin('rules', '1.0.0', contributionFor('inspect', 'Inspect'), 'inspect')
    );
    await controller.stop();
  });

  it('does not revive descriptor references retained across a partial-start retry', async () => {
    const host = createHost();
    const firstPlugin = plugin(
      'first-plugin',
      '1.0.0',
      contributionFor('first', 'First'),
      'first'
    );
    const secondPlugin = plugin(
      'second-plugin',
      '1.0.0',
      contributionFor('second', 'Second'),
      'second'
    );
    let secondAttempt = 0;
    const controller = createControllerWithCatalog(host, [
      {
        id: 'first-plugin',
        version: '1.0.0',
        kind: 'extension',
        importPlugin: async () => firstPlugin
      },
      {
        id: 'second-plugin',
        version: '1.0.0',
        kind: 'extension',
        importPlugin: async () => {
          secondAttempt += 1;
          if (secondAttempt === 1) {
            throw new Error('second plugin unavailable');
          }
          return secondPlugin;
        }
      }
    ], ['first-plugin', 'second-plugin']);

    await controller.start();
    expect(controller.snapshot.phase).toBe('error');
    const retainedReference = controller.snapshot.contributions['scene-header'][0];

    await controller.start();
    expect(controller.snapshot.phase).toBe('ready');
    const liveReference = controller.snapshot.contributions['scene-header'][0];
    expect(liveReference).not.toBe(retainedReference);

    await controller.activate(retainedReference);
    expect(controller.snapshot.commandStatus).toBe('error');
    expect(host.executed).toEqual([]);

    await controller.activate(liveReference);
    expect(controller.snapshot.commandStatus).toBe('success');
    expect(host.executed).toEqual(['first']);
  });

  it('prevalidates duplicate and unknown autoload ids before importing', async () => {
    let duplicateImported = false;
    const duplicateController = createControllerWithCatalog(createHost(), [{
      id: 'rules',
      version: '1.0.0',
      kind: 'extension',
      importPlugin: async () => {
        duplicateImported = true;
        return plugin('rules', '1.0.0', contributionFor('inspect', 'Inspect'), 'inspect');
      }
    }], ['rules', 'rules']);

    await duplicateController.start();

    expect(duplicateController.snapshot.phase).toBe('error');
    expect(duplicateController.snapshot.message).toMatch(/Duplicate/);
    expect(duplicateImported).toBeFalse();

    let unknownImported = false;
    const unknownController = createControllerWithCatalog(createHost(), [{
      id: 'rules',
      version: '1.0.0',
      kind: 'extension',
      importPlugin: async () => {
        unknownImported = true;
        return plugin('rules', '1.0.0', contributionFor('inspect', 'Inspect'), 'inspect');
      }
    }], ['missing']);

    await unknownController.start();

    expect(unknownController.snapshot.phase).toBe('error');
    expect(unknownController.snapshot.message).toMatch(/Unknown/);
    expect(unknownImported).toBeFalse();
  });
});

function createController(
  host: TestHost,
  plugins: readonly ElthoriaPlayerPluginDefinition[],
  autoloadIds = plugins.map(candidate => candidate.manifest.id)
): TrustedElthoriaPlayerPluginUiHostController {
  return createControllerWithCatalog(host, plugins.map(candidate => ({
    id: candidate.manifest.id,
    version: candidate.manifest.version,
    kind: candidate.manifest.kind,
    importPlugin: async () => candidate
  })), autoloadIds);
}

function createControllerWithCatalog(
  host: TestHost,
  catalog: readonly ElthoriaPlayerPluginCatalogEntry[],
  autoloadIds: readonly string[],
  startupTimeoutMs?: number
): TrustedElthoriaPlayerPluginUiHostController {
  return new TrustedElthoriaPlayerPluginUiHostController(host, {
    catalog,
    trustPolicy: { allows: () => true },
    autoloadIds,
    startupTimeoutMs
  });
}

function plugin(
  id: string,
  version: string,
  contribution: ElthoriaPlayerUiContribution,
  commandId: string,
  onDispose?: () => void
): ElthoriaPlayerPluginDefinition {
  const manifest: ElthoriaPlayerPluginManifest = {
    schemaVersion: 'elthoria.player-plugin.v1',
    id,
    name: id,
    version,
    kind: 'extension',
    requirements: {
      playerCoreApiVersion: 1,
      pluginApiVersion: ELTHORIA_PLAYER_PLUGIN_API_VERSION
    },
    contributions: {
      commands: [commandId],
      uiContributions: [contribution]
    }
  };

  return {
    manifest: manifest as ElthoriaPlayerPluginManifest & { readonly kind: 'extension' },
    setup: context => {
      context.registerCommand({
        id: commandId,
        execute: payload => payload
      });
      return onDispose;
    }
  };
}

function contributionFor(
  commandId: string,
  label: string
): ElthoriaPlayerUiContribution {
  return {
    id: 'shared-action',
    kind: 'action',
    placement: 'scene-header',
    label,
    action: {
      kind: 'command',
      commandId,
      payload: { source: commandId }
    }
  };
}

interface TestHost extends ElthoriaPlayerPluginHost {
  readonly executed: string[];
  executeCommand(id: string, payload?: unknown): Promise<unknown>;
  listCommands(): readonly { id: string; description?: string }[];
}

function createHost(commandResult: Promise<unknown> = Promise.resolve()): TestHost {
  const commands = new Map<string, ScenePlayerCommandRegistration<any, any>>();
  const executed: string[] = [];
  return {
    viewModel$: of({} as ScenePlayerViewModel),
    events$: of({ type: 'stopped' } as ScenePlayerExtensionEvent),
    executed,
    registerCommand: command => {
      commands.set(command.id, command);
      return () => commands.delete(command.id);
    },
    registerExtension: () => () => undefined,
    registerIntegration: () => () => undefined,
    listCommands: () => Array.from(commands.keys()).map(id => ({ id })),
    executeCommand: async (id, payload) => {
      executed.push(id);
      if (id === 'inspect') {
        return commandResult;
      }
      return commands.get(id)?.execute(payload);
    }
  };
}

function deferred<T>(): {
  readonly promise: Promise<T>;
  readonly resolve: (value: T | PromiseLike<T>) => void;
  readonly reject: (reason?: unknown) => void;
} {
  let resolve!: (value: T | PromiseLike<T>) => void;
  let reject!: (reason?: unknown) => void;
  const promise = new Promise<T>((resolvePromise, rejectPromise) => {
    resolve = resolvePromise;
    reject = rejectPromise;
  });
  return { promise, resolve, reject };
}