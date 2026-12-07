import {
  IntegrationCatalog,
  IntegrationDescriptor,
  IntegrationRegistration
} from '@elthoria/integration-runtime';

import type { SceneIntegrationAdapterContract } from './scene-integration-adapter.model';

export interface ScenePlayerIntegrationRegistration
  extends IntegrationRegistration<SceneIntegrationAdapterContract> {}

export interface ScenePlayerIntegrationDescriptor {
  readonly id: string;
  readonly label?: string;
  readonly capabilities: readonly string[];
}

/**
 * Framework-neutral registry for adapters that connect the player to external
 * systems such as VTTs, journals, automation tools, or desktop hosts.
 *
 * Registration is metadata-only: the existing player integration workflow keeps
 * its active host adapter, while external consumers can discover and use any
 * additional adapter through this stable contract.
 */
export class ScenePlayerIntegrationRegistry {
  private readonly catalog = new IntegrationCatalog<SceneIntegrationAdapterContract>(
    'Player integration'
  );

  get size(): number {
    return this.catalog.size;
  }

  register(registration: ScenePlayerIntegrationRegistration): () => void {
    if (!registration.id.trim()) {
      throw new Error('Player integrations require a non-empty id.');
    }
    if (!registration.adapter) {
      throw new Error(`Player integration "${registration.id}" requires an adapter.`);
    }
    if (this.catalog.get(registration.id)) {
      throw new Error(`Player integration "${registration.id}" is already registered.`);
    }

    return this.catalog.register(registration);
  }

  unregister(id: string): boolean {
    return this.catalog.unregister(id);
  }

  get(id: string): SceneIntegrationAdapterContract | undefined {
    return this.catalog.get(id);
  }

  list(): readonly ScenePlayerIntegrationDescriptor[] {
    return this.catalog.list().map((integration: IntegrationDescriptor) => ({
      id: integration.id,
      label: integration.label,
      capabilities: integration.capabilities
    }));
  }

  clear(): void {
    this.catalog.clear();
  }
}