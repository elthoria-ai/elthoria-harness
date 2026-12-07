import { ElthoriaPlayerPluginRegistry } from '../plugin/elthoria-player-plugin-registry';
import {
  cloneElthoriaPlayerPluginManifest,
  isSemanticVersion
} from '../plugin/elthoria-player-plugin.model';
import type {
  ElthoriaInstallablePlayerPlugin,
  ElthoriaInstalledPlayerPlugin,
  ElthoriaPlayerPluginKind,
  ElthoriaPlayerPluginManifest
} from '../plugin/elthoria-player-plugin.model';

const CATALOG_ID_PATTERN = /^[a-z0-9]+(?:[.-][a-z0-9]+)*$/;
const SUPPORTED_KINDS: readonly ElthoriaPlayerPluginKind[] = [
  'extension',
  'integration',
  'system-module'
];

export interface ElthoriaPlayerPluginCatalogDescriptor {
  readonly id: string;
  readonly version: string;
  readonly kind: ElthoriaPlayerPluginKind;
}

export type ElthoriaTrustedPlayerPluginCatalogDescriptor =
  ElthoriaPlayerPluginCatalogDescriptor;

export interface ElthoriaPlayerPluginCatalogEntry
  extends ElthoriaPlayerPluginCatalogDescriptor {
  readonly importPlugin: () => Promise<ElthoriaInstallablePlayerPlugin>;
}

export type ElthoriaTrustedPlayerPluginCatalogEntry =
  ElthoriaPlayerPluginCatalogEntry;

export interface ElthoriaPlayerPluginTrustPolicy {
  allows(
    descriptor: ElthoriaPlayerPluginCatalogDescriptor
  ): boolean | Promise<boolean>;
}

export type ElthoriaTrustedPlayerPluginTrustPolicy =
  ElthoriaPlayerPluginTrustPolicy;

export type ElthoriaPlayerPluginAllowlistPair =
  | readonly [id: string, version: string]
  | Readonly<Pick<ElthoriaPlayerPluginCatalogDescriptor, 'id' | 'version'>>;

export function createElthoriaPlayerPluginAllowlist(
  pairs: readonly ElthoriaPlayerPluginAllowlistPair[]
): ElthoriaPlayerPluginTrustPolicy {
  const allowedPairs = new Set(
    pairs.map(pair => {
      if (isAllowlistTuple(pair)) {
        return catalogKey(pair[0], pair[1]);
      }
      return catalogKey(pair.id, pair.version);
    })
  );

  return Object.freeze({
    allows: (descriptor: ElthoriaPlayerPluginCatalogDescriptor): boolean =>
      allowedPairs.has(catalogKey(descriptor.id, descriptor.version))
  });
}

export const createElthoriaTrustedPlayerPluginAllowlist =
  createElthoriaPlayerPluginAllowlist;

export const createElthoriaPlayerPluginAllowlistPolicy =
  createElthoriaPlayerPluginAllowlist;

interface LoadedPluginRecord {
  readonly installed: ElthoriaInstalledPlayerPlugin;
  readonly manifest: ElthoriaPlayerPluginManifest;
}

interface LatestPluginOperation {
  readonly kind: 'load' | 'unload';
  readonly operation: Promise<unknown>;
}

export class TrustedElthoriaPlayerPluginLoader {
  private readonly catalog = new Map<
    string,
    ElthoriaPlayerPluginCatalogEntry
  >();
  private readonly loaded = new Map<string, LoadedPluginRecord>();
  private readonly cleanupFailures = new Map<string, unknown>();
  private readonly successfulInstallOrder: string[] = [];
  private readonly operationTails = new Map<string, Promise<unknown>>();
  private readonly latestOperations = new Map<string, LatestPluginOperation>();
  private readonly loadOperations = new Map<
    string,
    Promise<ElthoriaInstalledPlayerPlugin>
  >();
  private readonly unloadOperations = new Map<string, Promise<boolean>>();
  private clearOperation?: Promise<void>;

  constructor(
    private readonly registry: ElthoriaPlayerPluginRegistry,
    entries: readonly ElthoriaPlayerPluginCatalogEntry[],
    private readonly trustPolicy: ElthoriaPlayerPluginTrustPolicy
  ) {
    if (
      !trustPolicy
      || typeof trustPolicy.allows !== 'function'
    ) {
      throw new Error('A player plugin trust policy is required.');
    }
    if (!Array.isArray(entries)) {
      throw new Error('A player plugin catalog is required.');
    }

    for (const entry of entries) {
      const normalizedEntry = normalizeCatalogEntry(entry);
      if (this.catalog.has(normalizedEntry.id)) {
        throw new Error(
          `Duplicate player plugin catalog id "${normalizedEntry.id}".`
        );
      }
      this.catalog.set(normalizedEntry.id, normalizedEntry);
    }
  }

  listCatalog(): readonly ElthoriaPlayerPluginCatalogDescriptor[] {
    return Array.from(this.catalog.values()).map(catalogDescriptor);
  }

  getCatalogDescriptor(
    id: string
  ): ElthoriaPlayerPluginCatalogDescriptor | undefined {
    const entry = this.catalog.get(id);
    return entry ? catalogDescriptor(entry) : undefined;
  }

  listLoaded(): readonly ElthoriaPlayerPluginManifest[] {
    const manifests: ElthoriaPlayerPluginManifest[] = [];
    for (const id of [...this.successfulInstallOrder]) {
      const record = this.reconcileLoaded(id);
      if (record) {
        manifests.push(cloneManifest(record.manifest));
      }
    }
    return manifests;
  }

  isLoaded(id: string): boolean {
    return this.reconcileLoaded(id) !== undefined;
  }

  isQuarantined(id: string): boolean {
    return this.cleanupFailures.has(id);
  }

  load(id: string): Promise<ElthoriaInstalledPlayerPlugin> {
    const entry = this.requireCatalogEntry(id);
    if (this.cleanupFailures.has(id)) {
      const cleanupFailure = this.cleanupFailures.get(id);
      return Promise.reject(new AggregateError(
        [cleanupFailure],
        `Player plugin "${id}" is quarantined after a cleanup failure.`
      ));
    }
    if (this.clearOperation) {
      return Promise.reject(new Error(
        `Cannot load player plugin "${id}" while plugin cleanup is in progress.`
      ));
    }

    const latest = this.latestOperations.get(id);
    if (latest?.kind === 'load') {
      return latest.operation as Promise<ElthoriaInstalledPlayerPlugin>;
    }

    const operation = this.enqueue(id, () => this.performLoad(entry));
    this.loadOperations.set(id, operation);
    this.rememberLatestOperation(id, 'load', operation);
    this.removeWhenSettled(this.loadOperations, id, operation);
    return operation;
  }

  unload(id: string): Promise<boolean> {
    if (!this.catalog.has(id)) {
      return Promise.resolve(false);
    }

    const latest = this.latestOperations.get(id);
    if (latest?.kind === 'unload') {
      return latest.operation as Promise<boolean>;
    }

    const operation = this.enqueue(id, () => this.performUnload(id));
    this.unloadOperations.set(id, operation);
    this.rememberLatestOperation(id, 'unload', operation);
    this.removeWhenSettled(this.unloadOperations, id, operation);
    return operation;
  }

  clear(): Promise<void> {
    if (this.clearOperation) {
      return this.clearOperation;
    }

    const operation = this.performClear();
    this.clearOperation = operation;
    operation.then(
      () => {
        if (this.clearOperation === operation) {
          this.clearOperation = undefined;
        }
      },
      () => {
        if (this.clearOperation === operation) {
          this.clearOperation = undefined;
        }
      }
    );
    return operation;
  }

  private async performLoad(
    entry: ElthoriaPlayerPluginCatalogEntry
  ): Promise<ElthoriaInstalledPlayerPlugin> {
    if (this.cleanupFailures.has(entry.id)) {
      const cleanupFailure = this.cleanupFailures.get(entry.id);
      throw new AggregateError(
        [cleanupFailure],
        `Player plugin "${entry.id}" is quarantined after a cleanup failure.`
      );
    }

    const alreadyLoaded = this.reconcileLoaded(entry.id);
    if (alreadyLoaded) {
      return alreadyLoaded.installed;
    }

    const trusted = await this.trustPolicy.allows(catalogDescriptor(entry));
    if (trusted !== true) {
      throw new Error(
        `Player plugin "${entry.id}@${entry.version}" is not trusted.`
      );
    }

    const imported = await entry.importPlugin();
    if (!isObjectLike(imported)) {
      throw new Error(
        `Player plugin "${entry.id}@${entry.version}" importer must return an object with a manifest and setup function.`
      );
    }

    const definition = imported as Partial<ElthoriaInstallablePlayerPlugin>;
    if (
      !isObjectLike(definition.manifest)
      || typeof definition.setup !== 'function'
    ) {
      throw new Error(
        `Player plugin "${entry.id}@${entry.version}" importer must return an object with a manifest and setup function.`
      );
    }

    if (
      definition.manifest.id !== entry.id
      || definition.manifest.version !== entry.version
      || definition.manifest.kind !== entry.kind
    ) {
      throw new Error(
        `Imported player plugin metadata does not match catalog entry "${entry.id}@${entry.version}".`
      );
    }

    const installed = await this.registry.install(
      imported as ElthoriaInstallablePlayerPlugin
    );
    this.loaded.set(entry.id, {
      installed,
      manifest: cloneManifest(installed.manifest)
    });
    this.successfulInstallOrder.push(entry.id);
    return installed;
  }

  private async performUnload(id: string): Promise<boolean> {
    const loaded = this.reconcileLoaded(id);
    if (!loaded) {
      return false;
    }

    try {
      const result = await this.registry.uninstall(id);
      this.reconcileLoaded(id);
      return result;
    } catch (error) {
      const registryReleasedPlugin = this.registry.get(id) === undefined;
      this.reconcileLoaded(id);
      if (registryReleasedPlugin) {
        this.cleanupFailures.set(id, error);
      }
      throw error;
    }
  }

  private async performClear(): Promise<void> {
    const errors: unknown[] = [];
    const pendingOperations = [
      ...this.loadOperations.values(),
      ...this.unloadOperations.values()
    ];

    const settled = await Promise.allSettled(pendingOperations);
    for (const result of settled) {
      if (result.status === 'rejected') {
        errors.push(result.reason);
      }
    }

    for (const id of [...this.successfulInstallOrder].reverse()) {
      if (!this.reconcileLoaded(id)) {
        continue;
      }
      try {
        await this.unload(id);
      } catch (error) {
        errors.push(error);
      }
    }

    if (errors.length > 0) {
      throw new AggregateError(
        errors,
        'One or more player plugin cleanup operations failed.'
      );
    }
  }

  private requireCatalogEntry(
    id: string
  ): ElthoriaPlayerPluginCatalogEntry {
    const entry = this.catalog.get(id);
    if (!entry) {
      throw new Error(`No player plugin catalog entry for "${id}".`);
    }
    return entry;
  }

  private enqueue<T>(
    id: string,
    operation: () => Promise<T>
  ): Promise<T> {
    const previous = this.operationTails.get(id) ?? Promise.resolve();
    const current = previous.catch(() => undefined).then(operation);
    this.operationTails.set(id, current);
    this.removeWhenSettled(this.operationTails, id, current);
    return current;
  }

  private reconcileLoaded(id: string): LoadedPluginRecord | undefined {
    const record = this.loaded.get(id);
    if (!record) {
      return undefined;
    }
    if (!this.registry.get(id)) {
      this.forgetLoaded(id);
      return undefined;
    }
    return record;
  }

  private forgetLoaded(id: string): void {
    this.loaded.delete(id);
    let index = this.successfulInstallOrder.indexOf(id);
    while (index !== -1) {
      this.successfulInstallOrder.splice(index, 1);
      index = this.successfulInstallOrder.indexOf(id);
    }
  }

  private rememberLatestOperation(
    id: string,
    kind: LatestPluginOperation['kind'],
    operation: Promise<unknown>
  ): void {
    this.latestOperations.set(id, { kind, operation });
    operation.then(
      () => this.forgetLatestOperation(id, operation),
      () => this.forgetLatestOperation(id, operation)
    );
  }

  private forgetLatestOperation(
    id: string,
    operation: Promise<unknown>
  ): void {
    if (this.latestOperations.get(id)?.operation === operation) {
      this.latestOperations.delete(id);
    }
  }

  private removeWhenSettled<T>(
    map: Map<string, Promise<T>>,
    id: string,
    operation: Promise<T>
  ): void {
    operation.then(
      () => {
        if (map.get(id) === operation) {
          map.delete(id);
        }
      },
      () => {
        if (map.get(id) === operation) {
          map.delete(id);
        }
      }
    );
  }
}

function normalizeCatalogEntry(
  entry: ElthoriaPlayerPluginCatalogEntry
): ElthoriaPlayerPluginCatalogEntry {
  if (!isObjectLike(entry)) {
    throw new Error('Player plugin catalog entries must be objects.');
  }
  if (
    typeof entry.id !== 'string'
    || !CATALOG_ID_PATTERN.test(entry.id)
  ) {
    throw new Error(
      `Invalid player plugin catalog id "${String(entry.id)}".`
    );
  }
  if (
    typeof entry.version !== 'string'
    || !isSemanticVersion(entry.version)
  ) {
    throw new Error(
      `Invalid semantic version for player plugin catalog entry "${entry.id}".`
    );
  }
  if (
    typeof entry.kind !== 'string'
    || !SUPPORTED_KINDS.includes(entry.kind as ElthoriaPlayerPluginKind)
  ) {
    throw new Error(
      `Unsupported player plugin catalog kind "${String(entry.kind)}".`
    );
  }
  if (typeof entry.importPlugin !== 'function') {
    throw new Error(
      `Player plugin catalog entry "${entry.id}" requires importPlugin().`
    );
  }

  const descriptor = Object.freeze({
    id: entry.id,
    version: entry.version,
    kind: entry.kind as ElthoriaPlayerPluginKind
  });
  const importer = entry.importPlugin;
  return Object.freeze({
    ...descriptor,
    importPlugin: () => importer.call(entry)
  });
}

function catalogDescriptor(
  entry: ElthoriaPlayerPluginCatalogEntry
): ElthoriaPlayerPluginCatalogDescriptor {
  return Object.freeze({
    id: entry.id,
    version: entry.version,
    kind: entry.kind
  });
}

function cloneManifest(
  manifest: ElthoriaPlayerPluginManifest
): ElthoriaPlayerPluginManifest {
  return cloneElthoriaPlayerPluginManifest(manifest);
}

function isObjectLike(value: unknown): value is object {
  return (
    (typeof value === 'object' && value !== null)
    || typeof value === 'function'
  );
}

function isAllowlistTuple(
  pair: ElthoriaPlayerPluginAllowlistPair
): pair is readonly [id: string, version: string] {
  return Array.isArray(pair);
}

function catalogKey(id: string, version: string): string {
  return `${id}\u0000${version}`;
}