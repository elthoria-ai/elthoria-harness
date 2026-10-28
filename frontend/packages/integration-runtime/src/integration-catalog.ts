export interface IntegrationActionMetadata {
  readonly id: string;
  readonly description?: string;
}

export interface IntegrationRegistration<TAdapter = unknown> {
  readonly id: string;
  readonly label?: string;
  readonly capabilities?: readonly string[];
  readonly adapter: TAdapter;
  readonly actions?: readonly IntegrationActionMetadata[];
}

export interface IntegrationDescriptor {
  readonly id: string;
  readonly label?: string;
  readonly capabilities: readonly string[];
  readonly actions: readonly IntegrationActionMetadata[];
}

export class IntegrationCatalog<TAdapter = unknown> {
  private readonly integrations = new Map<string, IntegrationRegistration<TAdapter>>();
  private readonly entityLabel: string;

  constructor(entityLabel = 'Integration') {
    this.entityLabel = entityLabel;
  }

  get size(): number {
    return this.integrations.size;
  }

  register(registration: IntegrationRegistration<TAdapter>): () => void {
    if (!registration.id.trim()) {
      throw new Error(`${this.entityLabel}s require a non-empty id.`);
    }
    if (!registration.adapter) {
      throw new Error(
        `${this.entityLabel} "${registration.id}" requires an adapter.`
      );
    }
    if (this.integrations.has(registration.id)) {
      throw new Error(
        `${this.entityLabel} "${registration.id}" is already registered.`
      );
    }

    this.integrations.set(registration.id, {
      ...registration,
      capabilities: registration.capabilities
        ? [...registration.capabilities]
        : [],
      actions: registration.actions
        ? registration.actions.map(action => ({ ...action }))
        : []
    });
    return () => this.unregister(registration.id);
  }

  unregister(id: string): boolean {
    return this.integrations.delete(id);
  }

  get(id: string): TAdapter | undefined {
    return this.integrations.get(id)?.adapter;
  }

  list(): readonly IntegrationDescriptor[] {
    return Array.from(this.integrations.values()).map(integration => ({
      id: integration.id,
      label: integration.label,
      capabilities: [...(integration.capabilities ?? [])],
      actions: [...(integration.actions ?? [])].map(action => ({ ...action }))
    }));
  }

  clear(): void {
    this.integrations.clear();
  }
}
