import {
  ELTHORIA_PLAYER_CORE_API_VERSION,
  PlayLauncherEffect,
  PlayLauncherState,
  PlayLauncherWorkflowController,
  PrimaryWorldResolverPort,
  ScenePlayerCommandRegistry,
  ScenePlayerExtension,
  ScenePlayerExtensionRegistry,
  ScenePlayerIntegrationDescriptor,
  ScenePlayerIntegrationRegistration,
  ScenePlayerIntegrationRegistry,
  ScenePlayerStateStore,
  ScenePlayerViewModel,
  SimCommandResult,
  SimCommandSpec,
  SimCommandTransportPort,
  createInitialPlayLauncherState
} from '@elthoria/player-core';
import {
  ElthoriaInstallablePlayerPlugin,
  ElthoriaInstalledPlayerPlugin,
  ElthoriaPlayerPluginManifest,
  ElthoriaPlayerPluginRegistry
} from '@elthoria/player-core/plugin';
import {
  WorldSimulationCommandPort
} from '@elthoria/world-simulation-api/command-api';
import {
  WorldSimSummary,
  WorldSimulationReadPort
} from '@elthoria/world-simulation-api/read-api';
import {
  BehaviorSubject,
  firstValueFrom,
  Observable,
  of,
  Subscription
} from 'rxjs';

export interface EmbeddedSinglePlayerHostDependencies {
  readonly expectedPlayerApiVersion: number;
  readonly worldResolver: PrimaryWorldResolverPort;
  readonly commandTransport: SimCommandTransportPort;
  readonly integration: ScenePlayerIntegrationRegistration;
  readonly worldSimulation: {
    readonly read: WorldSimulationReadPort;
    readonly command: WorldSimulationCommandPort;
    readonly readApiVersion: string;
    readonly commandApiVersion: string;
  };
}

export interface EmbeddedSinglePlayerSnapshot {
  readonly launch: PlayLauncherState;
  readonly player: ScenePlayerViewModel;
  readonly lastCommand?: SimCommandResult;
}

/**
 * Minimal non-Angular composition example for the distributable player core.
 *
 * A real host can replace the injected read, command, and integration adapters
 * without changing the package-owned launcher, state, extension, or registry
 * behavior demonstrated here.
 */
export class EmbeddedSinglePlayerHost {
  private readonly launcher: PlayLauncherWorkflowController;
  private readonly stateStore = new ScenePlayerStateStore();
  private readonly commands = new ScenePlayerCommandRegistry();
  private readonly extensions = new ScenePlayerExtensionRegistry();
  private readonly integrations = new ScenePlayerIntegrationRegistry();
  private readonly plugins: ElthoriaPlayerPluginRegistry;
  private readonly subscriptions = new Subscription();
  private readonly unregisterIntegration: () => void;
  private readonly snapshotSubject: BehaviorSubject<EmbeddedSinglePlayerSnapshot>;

  private launchState = createInitialPlayLauncherState();
  private lastCommand?: SimCommandResult;
  private destroyed = false;

  readonly snapshot$: Observable<EmbeddedSinglePlayerSnapshot>;

  constructor(private readonly dependencies: EmbeddedSinglePlayerHostDependencies) {
    if (dependencies.expectedPlayerApiVersion !== ELTHORIA_PLAYER_CORE_API_VERSION) {
      throw new Error(
        `Unsupported @elthoria/player-core API version: expected ${dependencies.expectedPlayerApiVersion}, host supports ${ELTHORIA_PLAYER_CORE_API_VERSION}.`
      );
    }

    this.launcher = new PlayLauncherWorkflowController(dependencies.worldResolver);
    this.unregisterIntegration = this.integrations.register(dependencies.integration);
    this.plugins = new ElthoriaPlayerPluginRegistry({
      viewModel$: this.stateStore.state$,
      events$: this.extensions.events$,
      registerCommand: command => this.commands.register(command),
      registerExtension: extension => this.extensions.register(extension),
      registerIntegration: integration => this.integrations.register(integration)
    }, {
      worldSimulation: dependencies.worldSimulation
    });
    this.snapshotSubject = new BehaviorSubject<EmbeddedSinglePlayerSnapshot>({
      launch: this.launchState,
      player: this.stateStore.snapshot
    });
    this.snapshot$ = this.snapshotSubject.asObservable();

    this.subscriptions.add(this.stateStore.state$.subscribe(player => {
      this.publishSnapshot(player);
      this.extensions.emit({ type: 'state-changed', viewModel: player });
    }));
    this.subscriptions.add(this.launcher.state$.subscribe(state =>
      this.onLauncherState(state)
    ));
    this.subscriptions.add(this.launcher.effects$.subscribe(effect =>
      this.openWorld(effect)
    ));
  }

  get snapshot(): EmbeddedSinglePlayerSnapshot {
    return this.snapshotSubject.value;
  }

  launch(gameId: number): boolean {
    this.assertActive();
    return this.launcher.bindGame(gameId);
  }

  retryLaunch(): boolean {
    this.assertActive();
    return this.launcher.retry();
  }

  commandCatalog(): Promise<SimCommandSpec[]> {
    this.assertActive();
    return firstValueFrom(this.dependencies.commandTransport.catalog());
  }

  async runCommand(text: string): Promise<SimCommandResult> {
    this.assertActive();
    const simulationId = this.readySimulationId();
    const result = await firstValueFrom(
      this.dependencies.commandTransport.run(simulationId, text)
    );
    this.recordCommand(simulationId, result);
    return result;
  }

  async whisper(coordinate: string): Promise<SimCommandResult> {
    this.assertActive();
    const simulationId = this.readySimulationId();
    const result = await firstValueFrom(
      this.dependencies.commandTransport.whisper(simulationId, coordinate)
    );
    this.recordCommand(simulationId, result);
    return result;
  }

  registerExtension(extension: ScenePlayerExtension): () => void {
    this.assertActive();
    return this.extensions.register(extension);
  }

  installPlugin(
    plugin: ElthoriaInstallablePlayerPlugin
  ): Promise<ElthoriaInstalledPlayerPlugin> {
    this.assertActive();
    return this.plugins.install(plugin);
  }

  listPlugins(): readonly ElthoriaPlayerPluginManifest[] {
    return this.plugins.list();
  }

  executePluginCommand<TPayload, TResult>(
    id: string,
    payload: TPayload
  ): Promise<TResult> {
    this.assertActive();
    return this.commands.execute(id, payload);
  }

  worldSummary(): Promise<WorldSimSummary> {
    this.assertActive();
    return firstValueFrom(
      this.dependencies.worldSimulation.read.summary(this.readySimulationId())
    );
  }

  advanceWorld(weeks = 1) {
    this.assertActive();
    return firstValueFrom(
      this.dependencies.worldSimulation.command.advance(
        this.readySimulationId(),
        { weeks }
      )
    );
  }

  listIntegrations(): readonly ScenePlayerIntegrationDescriptor[] {
    return this.integrations.list();
  }

  integration(id: string): ScenePlayerIntegrationRegistration['adapter'] | undefined {
    return this.integrations.get(id);
  }

  async destroy(): Promise<void> {
    if (this.destroyed) {
      return;
    }
    this.destroyed = true;
    this.launcher.destroy();
    this.extensions.emit({ type: 'stopped' });
    this.subscriptions.unsubscribe();
    await this.plugins.clear();
    this.unregisterIntegration();
    this.commands.clear();
    this.integrations.clear();
    this.extensions.clear();
    this.snapshotSubject.complete();
  }

  private onLauncherState(state: PlayLauncherState): void {
    this.launchState = state;

    if (state.status === 'loading') {
      this.lastCommand = undefined;
      this.stateStore.patch({
        simulationId: undefined,
        loading: true,
        error: undefined
      });
      return;
    }

    if (state.status === 'not-found') {
      this.stateStore.patch({
        simulationId: undefined,
        loading: false,
        error: 'No playable world is available for this campaign.'
      });
      return;
    }

    if (state.status === 'error') {
      this.stateStore.patch({
        simulationId: undefined,
        loading: false,
        error: state.error
      });
      return;
    }

    this.publishSnapshot(this.stateStore.snapshot);
  }

  private openWorld(effect: PlayLauncherEffect): void {
    const target = effect.target;
    this.stateStore.patch({
      simulationId: target.simulationId,
      loading: false,
      error: undefined
    });
    this.extensions.emit({
      type: 'started',
      route: {
        paramMap: of({
          get: name => name === 'simulationId' ? String(target.simulationId) : null
        })
      }
    });
  }

  private recordCommand(simulationId: number, result: SimCommandResult): void {
    if (this.destroyed || this.stateStore.snapshot.simulationId !== simulationId) {
      return;
    }
    this.lastCommand = result;
    this.stateStore.patch({
      error: result.error ? result.text : undefined
    });
  }

  private readySimulationId(): number {
    const simulationId = this.stateStore.snapshot.simulationId;
    if (!Number.isSafeInteger(simulationId) || (simulationId ?? 0) <= 0) {
      throw new Error('Launch a playable world before executing commands.');
    }
    return simulationId as number;
  }

  private publishSnapshot(player: ScenePlayerViewModel): void {
    if (!this.snapshotSubject || this.destroyed) {
      return;
    }
    this.snapshotSubject.next({
      launch: this.launchState,
      player,
      lastCommand: this.lastCommand
    });
  }

  private assertActive(): void {
    if (this.destroyed) {
      throw new Error('The embedded player host has been destroyed.');
    }
  }
}
