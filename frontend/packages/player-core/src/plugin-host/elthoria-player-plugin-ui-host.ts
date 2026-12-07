import { BehaviorSubject, type Observable } from 'rxjs';

import { ElthoriaPlayerPluginRegistry } from '../plugin/elthoria-player-plugin-registry';
import { TrustedElthoriaPlayerPluginLoader } from './elthoria-trusted-player-plugin-loader';
import type {
  ElthoriaPlayerPluginCatalogEntry,
  ElthoriaPlayerPluginTrustPolicy
} from './elthoria-trusted-player-plugin-loader';
import type {
  ElthoriaInstalledPlayerPlugin,
  ElthoriaPlayerPluginHost,
  ElthoriaPlayerPluginManifest,
  ElthoriaPlayerPluginRegistryOptions,
  ElthoriaPlayerUiContribution,
  ElthoriaPlayerUiPlacement,
  ElthoriaJsonValue
} from '../plugin';
import type {
  ScenePlayerCommandDescriptor
} from '../scene-player-command-registry';

export interface ElthoriaPlayerPluginUiCommandHost
  extends ElthoriaPlayerPluginHost {
  executeCommand(
    id: string,
    payload?: ElthoriaJsonValue
  ): unknown | Promise<unknown>;
  listCommands(): readonly ScenePlayerCommandDescriptor[];
}

export type ElthoriaPlayerPluginUiCommandFeedback =
  | string
  | { readonly message: string };

export const ELTHORIA_PLAYER_PLUGIN_UI_FEEDBACK_MAX_LENGTH = 1_000 as const;

export interface ElthoriaPlayerPluginUiHostOptions {
  readonly catalog: readonly ElthoriaPlayerPluginCatalogEntry[];
  readonly trustPolicy: ElthoriaPlayerPluginTrustPolicy;
  readonly autoloadIds: readonly string[];
  readonly startupTimeoutMs?: number;
  readonly registryOptions?: ElthoriaPlayerPluginRegistryOptions;
}

export type ElthoriaPlayerPluginUiHostPhase =
  | 'idle'
  | 'loading'
  | 'ready'
  | 'error'
  | 'stopped';

export type ElthoriaPlayerPluginUiHostCommandStatus =
  | 'idle'
  | 'pending'
  | 'success'
  | 'error';

export type ElthoriaPlayerPluginUiHostContributions = Readonly<
  Record<ElthoriaPlayerUiPlacement, readonly ElthoriaPlayerUiContribution[]>
>;

export interface ElthoriaPlayerPluginUiHostState {
  readonly phase: ElthoriaPlayerPluginUiHostPhase;
  readonly commandStatus: ElthoriaPlayerPluginUiHostCommandStatus;
  readonly message: string | null;
  readonly contributions: ElthoriaPlayerPluginUiHostContributions;
  readonly pendingContribution: ElthoriaPlayerUiContribution | null;
}

export function createInitialElthoriaPlayerPluginUiHostState(): ElthoriaPlayerPluginUiHostState {
  return freezeState({
    phase: 'idle',
    commandStatus: 'idle',
    message: null,
    contributions: emptyContributions(),
    pendingContribution: null
  });
}

interface ContributionOwner {
  readonly pluginId: string;
  readonly version: string;
  readonly descriptor: ElthoriaPlayerUiContribution;
}

export class TrustedElthoriaPlayerPluginUiHostController {
  private readonly stateSubject = new BehaviorSubject(
    createInitialElthoriaPlayerPluginUiHostState()
  );
  readonly state$: Observable<ElthoriaPlayerPluginUiHostState> =
    this.stateSubject.asObservable();

  private readonly registry: ElthoriaPlayerPluginRegistry;
  private loader?: TrustedElthoriaPlayerPluginLoader;
  private readonly ownerByContribution = new Map<
    ElthoriaPlayerUiContribution,
    ContributionOwner
  >();
  private projectedContributions = emptyContributions();
  private lifecycleToken = 0;
  private startOperation?: Promise<void>;
  private clearOperation?: Promise<void>;
  private activationTail: Promise<void> = Promise.resolve();

  constructor(
    private readonly host: ElthoriaPlayerPluginUiCommandHost,
    private readonly options: ElthoriaPlayerPluginUiHostOptions
  ) {
    this.registry = new ElthoriaPlayerPluginRegistry(
      host,
      options.registryOptions
    );
  }

  get snapshot(): ElthoriaPlayerPluginUiHostState {
    return this.stateSubject.value;
  }

  start(): Promise<void> {
    if (this.startOperation) {
      return this.startOperation;
    }
    if (this.snapshot.phase === 'ready') {
      return Promise.resolve();
    }

    const token = ++this.lifecycleToken;
    this.clearProjection();
    this.publish({
      ...createInitialElthoriaPlayerPluginUiHostState(),
      phase: 'loading',
      message: null
    });

    const previousClear = this.clearOperation;
    const operation = this.runStart(token, previousClear);
    this.startOperation = operation;
    operation.finally(() => {
      if (this.startOperation === operation) {
        this.startOperation = undefined;
      }
    }).catch(() => undefined);
    return operation;
  }

  stop(): Promise<void> {
    const token = ++this.lifecycleToken;
    this.startOperation = undefined;
    this.clearProjection();
    this.publish({
      ...createInitialElthoriaPlayerPluginUiHostState(),
      phase: 'stopped'
    });

    if (!this.loader) {
      return Promise.resolve();
    }

    const loader = this.loader;
    const clearOperation = this.activationTail.then(() => loader.clear());
    this.clearOperation = clearOperation;
    const settled = clearOperation.then(
      () => undefined,
      error => {
        if (token === this.lifecycleToken) {
          this.publish({
            ...this.snapshot,
            phase: 'error',
            message: errorMessage(error)
          });
        }
      }
    );
    settled.finally(() => {
      if (this.clearOperation === clearOperation) {
        this.clearOperation = undefined;
      }
    }).catch(() => undefined);
    return settled;
  }

  activate(contribution: ElthoriaPlayerUiContribution): Promise<void> {
    const token = this.lifecycleToken;
    const operation = this.activationTail.then(() =>
      this.performActivation(contribution, token)
    );
    this.activationTail = operation.catch(() => undefined);
    return operation;
  }

  private async runStart(
    token: number,
    previousClear: Promise<void> | undefined
  ): Promise<void> {
    try {
      if (previousClear) {
        await previousClear;
      }
      if (!this.isCurrentLifecycle(token)) {
        return;
      }

      const loader = this.ensureLoader();
      this.validateAutoloadIds(loader);

      for (const id of this.options.autoloadIds) {
        if (!this.isCurrentLifecycle(token)) {
          return;
        }

        this.publish({
          ...this.snapshot,
          phase: 'loading',
          commandStatus: 'idle',
          message: `Loading player plugin "${id}".`,
          pendingContribution: null
        });

        const installed = await this.loadWithTimeout(loader, id);
        if (!this.isCurrentLifecycle(token)) {
          return;
        }

        this.projectManifest(installed.manifest);
      }

      if (this.isCurrentLifecycle(token)) {
        this.publish({
          ...this.snapshot,
          phase: 'ready',
          commandStatus: 'idle',
          message: null,
          pendingContribution: null
        });
      }
    } catch (error) {
      if (this.isCurrentLifecycle(token)) {
        this.publish({
          ...this.snapshot,
          phase: 'error',
          commandStatus: 'idle',
          message: errorMessage(error),
          pendingContribution: null
        });
      }
    }
  }

  private ensureLoader(): TrustedElthoriaPlayerPluginLoader {
    if (!this.loader) {
      this.loader = new TrustedElthoriaPlayerPluginLoader(
        this.registry,
        this.options.catalog,
        this.options.trustPolicy
      );
    }
    return this.loader;
  }

  private validateAutoloadIds(
    loader: TrustedElthoriaPlayerPluginLoader
  ): void {
    const startupTimeoutMs = this.options.startupTimeoutMs;
    if (
      startupTimeoutMs !== undefined
      && (!Number.isFinite(startupTimeoutMs) || startupTimeoutMs <= 0)
    ) {
      throw new Error('Player plugin startup timeout must be a positive finite number.');
    }

    const seen = new Set<string>();
    const catalogIds = new Set(loader.listCatalog().map(entry => entry.id));

    for (const id of this.options.autoloadIds) {
      if (typeof id !== 'string' || !id.trim()) {
        throw new Error('Player plugin autoload ids must be non-empty strings.');
      }
      if (seen.has(id)) {
        throw new Error(`Duplicate player plugin autoload id "${id}".`);
      }
      if (!catalogIds.has(id)) {
        throw new Error(`Unknown player plugin autoload id "${id}".`);
      }
      seen.add(id);
    }
  }

  private loadWithTimeout(
    loader: TrustedElthoriaPlayerPluginLoader,
    id: string
  ): Promise<ElthoriaInstalledPlayerPlugin> {
    const timeoutMs = this.options.startupTimeoutMs;
    if (timeoutMs === undefined) {
      return loader.load(id);
    }

    return new Promise((resolve, reject) => {
      const timeout = globalThis.setTimeout(() => {
        reject(new Error(
          `Timed out loading player plugin "${id}" after ${timeoutMs}ms.`
        ));
      }, timeoutMs);

      loader.load(id).then(
        installed => {
          globalThis.clearTimeout(timeout);
          resolve(installed);
        },
        error => {
          globalThis.clearTimeout(timeout);
          reject(error);
        }
      );
    });
  }

  private projectManifest(manifest: ElthoriaPlayerPluginManifest): void {
    const next: Record<
      ElthoriaPlayerUiPlacement,
      ElthoriaPlayerUiContribution[]
    > = {
      'scene-header': [...this.projectedContributions['scene-header']],
      'scene-command-panel': [
        ...this.projectedContributions['scene-command-panel']
      ],
      'scene-footer-actions': [
        ...this.projectedContributions['scene-footer-actions']
      ]
    };

    for (const contribution of manifest.contributions?.uiContributions ?? []) {
      const projectedContribution = cloneProjectedContribution(contribution);
      next[projectedContribution.placement].push(projectedContribution);
      this.ownerByContribution.set(projectedContribution, {
        pluginId: manifest.id,
        version: manifest.version,
        descriptor: contribution
      });
    }

    this.projectedContributions = freezeContributions(next);
    this.publish({
      ...this.snapshot,
      contributions: this.projectedContributions,
      commandStatus: 'idle',
      message: null,
      pendingContribution: null
    });
  }

  private async performActivation(
    contribution: ElthoriaPlayerUiContribution,
    token: number
  ): Promise<void> {
    if (!this.isCurrentLifecycle(token)) {
      return;
    }

    const owner = this.ownerByContribution.get(contribution);
    if (
      !owner
      || !this.containsProjectedReference(contribution)
    ) {
      this.failCommand(
        token,
        'Cannot activate a stale or unregistered player UI contribution.'
      );
      return;
    }

    const manifest = this.registry.get(owner.pluginId);
    const currentDescriptor = manifest?.contributions?.uiContributions?.find(
      candidate => candidate === owner.descriptor
    );
    if (
      !manifest
      || manifest.id !== owner.pluginId
      || manifest.version !== owner.version
      || !currentDescriptor
      || !sameContribution(currentDescriptor, contribution)
    ) {
      this.failCommand(
        token,
        `Player UI contribution "${contribution.id}" is stale.`
      );
      return;
    }

    const commandId = contribution.action.commandId;
    if (!manifest.contributions?.commands?.includes(commandId)) {
      this.failCommand(
        token,
        `Player plugin "${manifest.id}" does not declare UI command "${commandId}".`
      );
      return;
    }

    let registered = false;
    try {
      registered = this.host.listCommands().some(command => command.id === commandId);
    } catch (error) {
      this.failCommand(token, errorMessage(error));
      return;
    }
    if (!registered) {
      this.failCommand(
        token,
        `Player UI command "${commandId}" is not registered.`
      );
      return;
    }

    this.publish({
      ...this.snapshot,
      commandStatus: 'pending',
      message: null,
      pendingContribution: contribution
    });

    let result: unknown;
    try {
      result = await this.host.executeCommand(
        commandId,
        contribution.action.payload
      );
    } catch (error) {
      if (this.isCurrentLifecycle(token)) {
        this.publish({
          ...this.snapshot,
          commandStatus: 'error',
          message: errorMessage(error),
          pendingContribution: null
        });
      }
      return;
    }

    if (this.isCurrentLifecycle(token)) {
      this.publish({
        ...this.snapshot,
        commandStatus: 'success',
        message: commandResultMessage(result),
        pendingContribution: null
      });
    }
  }

  private failCommand(token: number, message: string): void {
    if (!this.isCurrentLifecycle(token)) {
      return;
    }
    this.publish({
      ...this.snapshot,
      commandStatus: 'error',
      message,
      pendingContribution: null
    });
  }

  private containsProjectedReference(
    contribution: ElthoriaPlayerUiContribution
  ): boolean {
    return Object.values(this.projectedContributions).some(entries =>
      entries.some(candidate => candidate === contribution)
    );
  }

  private clearProjection(): void {
    this.projectedContributions = emptyContributions();
    this.ownerByContribution.clear();
  }

  private isCurrentLifecycle(token: number): boolean {
    return token === this.lifecycleToken && this.snapshot.phase !== 'stopped';
  }

  private publish(state: ElthoriaPlayerPluginUiHostState): void {
    this.stateSubject.next(freezeState(state));
  }
}

function emptyContributions(): ElthoriaPlayerPluginUiHostContributions {
  return freezeContributions({
    'scene-header': [],
    'scene-command-panel': [],
    'scene-footer-actions': []
  });
}

function freezeContributions(
  contributions: Readonly<
    Record<ElthoriaPlayerUiPlacement, readonly ElthoriaPlayerUiContribution[]>
  >
): ElthoriaPlayerPluginUiHostContributions {
  return Object.freeze({
    'scene-header': Object.freeze([...contributions['scene-header']]),
    'scene-command-panel': Object.freeze([
      ...contributions['scene-command-panel']
    ]),
    'scene-footer-actions': Object.freeze([
      ...contributions['scene-footer-actions']
    ])
  });
}

function freezeState(
  state: ElthoriaPlayerPluginUiHostState
): ElthoriaPlayerPluginUiHostState {
  return Object.freeze({
    ...state,
    contributions: freezeContributions(state.contributions)
  });
}

function cloneProjectedContribution(
  contribution: ElthoriaPlayerUiContribution
): ElthoriaPlayerUiContribution {
  return Object.freeze({
    ...contribution,
    action: Object.freeze({ ...contribution.action })
  });
}

function sameContribution(
  left: ElthoriaPlayerUiContribution,
  right: ElthoriaPlayerUiContribution
): boolean {
  return (
    left.id === right.id
    && left.kind === right.kind
    && left.placement === right.placement
    && left.label === right.label
    && left.description === right.description
    && left.ariaLabel === right.ariaLabel
    && left.order === right.order
    && sameJson(left.action, right.action)
  );
}

function sameJson(left: unknown, right: unknown): boolean {
  if (Object.is(left, right)) {
    return true;
  }
  if (
    typeof left !== 'object'
    || left === null
    || typeof right !== 'object'
    || right === null
  ) {
    return false;
  }
  if (Array.isArray(left) || Array.isArray(right)) {
    if (!Array.isArray(left) || !Array.isArray(right) || left.length !== right.length) {
      return false;
    }
    return left.every((value, index) => sameJson(value, right[index]));
  }

  const leftRecord = left as Record<string, unknown>;
  const rightRecord = right as Record<string, unknown>;
  const leftKeys = Object.keys(leftRecord).sort();
  const rightKeys = Object.keys(rightRecord).sort();
  return (
    leftKeys.length === rightKeys.length
    && leftKeys.every((key, index) =>
      key === rightKeys[index]
      && sameJson(leftRecord[key], rightRecord[key])
    )
  );
}

function commandResultMessage(result: unknown): string | null {
  if (result === undefined || result === null) {
    return null;
  }
  if (typeof result === 'string') {
    return normalizeFeedbackMessage(result);
  }
  if (typeof result === 'object' && !Array.isArray(result)) {
    try {
      const descriptor = Object.getOwnPropertyDescriptor(result, 'message');
      if (descriptor && 'value' in descriptor && typeof descriptor.value === 'string') {
        return normalizeFeedbackMessage(descriptor.value);
      }
    } catch {
      return null;
    }
  }
  return null;
}

function normalizeFeedbackMessage(message: string): string | null {
  const normalized = message.trim();
  if (!normalized) {
    return null;
  }
  if (normalized.length <= ELTHORIA_PLAYER_PLUGIN_UI_FEEDBACK_MAX_LENGTH) {
    return normalized;
  }
  return `${normalized.slice(
    0,
    ELTHORIA_PLAYER_PLUGIN_UI_FEEDBACK_MAX_LENGTH - 1
  ).trimEnd()}…`;
}

function errorMessage(error: unknown): string {
  if (error instanceof Error && error.message) {
    return error.message;
  }
  return String(error);
}