import { ELTHORIA_PLAYER_CORE_API_VERSION } from '../player-core-version';
import type {
  ScenePlayerCommandRegistration
} from '../scene-player-command-registry';
import type { ScenePlayerExtension } from '../scene-player-extension';
import type {
  ScenePlayerIntegrationRegistration
} from '../scene-player-integration-registry';
import {
  ELTHORIA_PLAYER_PLUGIN_API_VERSION,
  ElthoriaInstallablePlayerPlugin,
  ElthoriaInstalledPlayerPlugin,
  ElthoriaPlayerPluginContext,
  ElthoriaPlayerPluginDefinition,
  ElthoriaPlayerPluginDisposer,
  ElthoriaPlayerPluginHost,
  ElthoriaPlayerPluginManifest,
  ElthoriaSystemModuleContext,
  ElthoriaSystemModuleDefinition,
  ElthoriaWorldSimulationPluginContext,
  assertElthoriaPlayerPluginCompatible,
  cloneElthoriaPlayerPluginManifest
} from './elthoria-player-plugin.model';
import {
  ElthoriaPlayerPluginStateHost,
  createElthoriaPlayerPluginState
} from './elthoria-player-plugin-state.model';

export interface ElthoriaPlayerPluginRegistryOptions {
  readonly playerCoreApiVersion?: number;
  readonly pluginApiVersion?: number;
  readonly pluginState?: ElthoriaPlayerPluginStateHost;
  readonly worldSimulation?: ElthoriaWorldSimulationPluginContext;
}

interface PluginContextLifecycle {
  active: boolean;
}

interface InstalledPluginRecord {
  readonly definition: ElthoriaInstallablePlayerPlugin;
  readonly disposers: ElthoriaPlayerPluginDisposer[];
  readonly lifecycle: PluginContextLifecycle;
}

export class ElthoriaPlayerPluginRegistry {
  private readonly installed = new Map<string, InstalledPluginRecord>();
  private readonly installing = new Set<string>();

  constructor(
    private readonly host: ElthoriaPlayerPluginHost,
    private readonly options: ElthoriaPlayerPluginRegistryOptions = {}
  ) {}

  get size(): number {
    return this.installed.size;
  }

  list(): readonly ElthoriaPlayerPluginManifest[] {
    return Array.from(this.installed.values()).map(
      record => record.definition.manifest
    );
  }

  get(id: string): ElthoriaPlayerPluginManifest | undefined {
    return this.installed.get(id)?.definition.manifest;
  }

  async install(
    definition: ElthoriaInstallablePlayerPlugin
  ): Promise<ElthoriaInstalledPlayerPlugin> {
    const sourceManifest = definition.manifest;
    const manifest = sourceManifest;
    if (this.installed.has(manifest.id) || this.installing.has(manifest.id)) {
      throw new Error(`Player plugin "${manifest.id}" is already installed.`);
    }

    assertElthoriaPlayerPluginCompatible(manifest, this.environment());
    const installedDefinition = {
      ...definition,
      manifest: cloneElthoriaPlayerPluginManifest(sourceManifest)
    } as ElthoriaInstallablePlayerPlugin;
    const installedManifest = installedDefinition.manifest;
    this.installing.add(manifest.id);
    const disposers: ElthoriaPlayerPluginDisposer[] = [];
    const registeredCommandIds = new Set<string>();
    const lifecycle: PluginContextLifecycle = { active: true };
    const context = this.createContext(
      manifest.id,
      disposers,
      registeredCommandIds,
      lifecycle
    );

    try {
      const disposer = installedManifest.kind === 'system-module'
        ? await (installedDefinition as ElthoriaSystemModuleDefinition).setup(
            this.requireSystemModuleContext(manifest.id, context)
          )
        : await (installedDefinition as ElthoriaPlayerPluginDefinition).setup(context);
      if (disposer) {
        disposers.push(disposer);
      }
      assertUiContributionCommandsOwned(installedManifest, registeredCommandIds);
      this.installed.set(manifest.id, {
        definition: installedDefinition,
        disposers,
        lifecycle
      });
      return {
        manifest: installedManifest,
        dispose: () => this.uninstall(manifest.id)
      };
    } catch (error) {
      lifecycle.active = false;
      const cleanupErrors = await disposeOwned(disposers);
      if (cleanupErrors.length > 0) {
        throw new AggregateError(
          [error, ...cleanupErrors],
          `Player plugin "${manifest.id}" setup and rollback failed.`
        );
      }
      throw error;
    } finally {
      this.installing.delete(manifest.id);
    }
  }

  async uninstall(id: string): Promise<boolean> {
    const record = this.installed.get(id);
    if (!record) {
      return false;
    }

    const dependent = Array.from(this.installed.values()).find(candidate =>
      candidate.definition.manifest.dependencies?.some(
        dependency => dependency.id === id
      )
    );
    if (dependent) {
      throw new Error(
        `Cannot uninstall player plugin "${id}" while "${dependent.definition.manifest.id}" depends on it.`
      );
    }

    this.installed.delete(id);
    record.lifecycle.active = false;
    const errors = await disposeOwned(record.disposers);
    if (errors.length > 0) {
      throw new AggregateError(
        errors,
        `Player plugin "${id}" disposal failed.`
      );
    }
    return true;
  }

  async clear(): Promise<void> {
    for (const id of Array.from(this.installed.keys()).reverse()) {
      await this.uninstall(id);
    }
  }

  private environment() {
    return {
      playerCoreApiVersion:
        this.options.playerCoreApiVersion ?? ELTHORIA_PLAYER_CORE_API_VERSION,
      pluginApiVersion:
        this.options.pluginApiVersion ?? ELTHORIA_PLAYER_PLUGIN_API_VERSION,
      pluginStateApiVersion: this.options.pluginState?.apiVersion,
      worldSimulationReadApiVersion:
        this.options.worldSimulation?.readApiVersion,
      worldSimulationCommandApiVersion:
        this.options.worldSimulation?.commandApiVersion,
      installedPluginVersions: Object.fromEntries(
        Array.from(this.installed.values()).map(record => [
          record.definition.manifest.id,
          record.definition.manifest.version
        ])
      )
    };
  }

  private createContext(
    pluginId: string,
    disposers: ElthoriaPlayerPluginDisposer[],
    registeredCommandIds: Set<string>,
    lifecycle: PluginContextLifecycle
  ): ElthoriaPlayerPluginContext {
    const assertActive = (): void => {
      if (!lifecycle.active) {
        throw new Error(
          `Player plugin "${pluginId}" context is no longer active.`
        );
      }
    };
    const track = <T extends ElthoriaPlayerPluginDisposer>(disposer: T): T => {
      disposers.push(disposer);
      return disposer;
    };

    return {
      pluginId,
      state: this.options.pluginState
        ? createElthoriaPlayerPluginState(
            pluginId,
            this.options.pluginState,
            assertActive
          )
        : undefined,
      viewModel$: this.host.viewModel$,
      events$: this.host.events$,
      worldSimulation: this.options.worldSimulation,
      registerCommand: <TPayload, TResult>(
        command: ScenePlayerCommandRegistration<TPayload, TResult>
      ) => {
        assertActive();
        const unregister = this.host.registerCommand(command);
        registeredCommandIds.add(command.id);
        let active = true;
        return track(() => {
          if (!active) {
            return;
          }
          unregister();
          active = false;
          registeredCommandIds.delete(command.id);
        });
      },
      registerExtension: (extension: ScenePlayerExtension) => {
        assertActive();
        return track(this.host.registerExtension(extension));
      },
      registerIntegration: (registration: ScenePlayerIntegrationRegistration) => {
        assertActive();
        return track(this.host.registerIntegration(registration));
      }
    };
  }

  private requireSystemModuleContext(
    pluginId: string,
    context: ElthoriaPlayerPluginContext
  ): ElthoriaSystemModuleContext {
    const world = context.worldSimulation;
    if (!world?.command || !world.commandApiVersion) {
      throw new Error(
        `System module "${pluginId}" requires world-simulation read and command ports.`
      );
    }
    return {
      ...context,
      worldSimulation: {
        ...world,
        command: world.command,
        commandApiVersion: world.commandApiVersion
      }
    };
  }
}

function assertUiContributionCommandsOwned(
  manifest: ElthoriaPlayerPluginManifest,
  registeredCommandIds: ReadonlySet<string>
): void {
  for (const contribution of manifest.contributions?.uiContributions ?? []) {
    const commandId = contribution.action.commandId;
    if (!registeredCommandIds.has(commandId)) {
      throw new Error(
        `Player plugin "${manifest.id}" must register UI command "${commandId}" during setup.`
      );
    }
  }
}

async function disposeOwned(
  disposers: ElthoriaPlayerPluginDisposer[]
): Promise<unknown[]> {
  const errors: unknown[] = [];
  while (disposers.length > 0) {
    const disposer = disposers.pop();
    try {
      if (typeof disposer === 'function') {
        await disposer();
      } else {
        await disposer?.dispose();
      }
    } catch (error) {
      errors.push(error);
    }
  }
  return errors;
}
