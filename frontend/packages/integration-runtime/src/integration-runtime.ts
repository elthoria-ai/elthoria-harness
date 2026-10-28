import {
  IntegrationActionCatalog,
  IntegrationActionCatalogOptions,
  IntegrationActionDescriptor,
  IntegrationActionRegistration
} from './integration-action-catalog';
import {
  IntegrationCatalog,
  IntegrationDescriptor,
  IntegrationRegistration
} from './integration-catalog';

export interface IntegrationRuntimeSnapshot {
  readonly integrations: readonly IntegrationDescriptor[];
  readonly actions: readonly IntegrationActionDescriptor[];
}

export type IntegrationRuntimeListener = (
  snapshot: IntegrationRuntimeSnapshot
) => void;

/**
 * Small composition root for hosts that need both integration discovery and
 * payload-based action dispatch. No Angular, browser, or transport assumptions.
 */
export class IntegrationRuntime<TAdapter = unknown> {
  readonly integrations: IntegrationCatalog<TAdapter>;
  readonly actions: IntegrationActionCatalog;

  private readonly listeners = new Set<IntegrationRuntimeListener>();

  constructor(options: IntegrationActionCatalogOptions = {}) {
    this.integrations = new IntegrationCatalog<TAdapter>();
    this.actions = new IntegrationActionCatalog(options);
  }

  registerIntegration(registration: IntegrationRegistration<TAdapter>): () => void {
    const unregister = this.integrations.register(registration);
    this.publish();
    return () => {
      unregister();
      this.publish();
    };
  }

  registerAction<TPayload, TResult>(
    action: IntegrationActionRegistration<TPayload, TResult>
  ): () => void {
    const unregister = this.actions.register(action);
    this.publish();
    return () => {
      unregister();
      this.publish();
    };
  }

  snapshot(): IntegrationRuntimeSnapshot {
    return {
      integrations: this.integrations.list(),
      actions: this.actions.list()
    };
  }

  subscribe(listener: IntegrationRuntimeListener): () => void {
    this.listeners.add(listener);
    listener(this.snapshot());
    return () => this.listeners.delete(listener);
  }

  private publish(): void {
    const snapshot = this.snapshot();
    for (const listener of this.listeners) {
      listener(snapshot);
    }
  }
}
