export type IntegrationActionHandler<TPayload = unknown, TResult = unknown> =
  (payload: TPayload) => TResult | Promise<TResult>;

export interface IntegrationActionRegistration<TPayload = unknown, TResult = unknown> {
  readonly id: string;
  readonly description?: string;
  readonly execute: IntegrationActionHandler<TPayload, TResult>;
  readonly integrationId?: string;
}

export interface IntegrationActionDescriptor {
  readonly id: string;
  readonly description?: string;
  readonly integrationId?: string;
}

export interface IntegrationActionCatalogOptions {
  readonly onError?: (error: unknown, actionId: string, payload: unknown) => void;
  readonly entityLabel?: string;
}

/**
 * Generic action catalog shared by player integrations, desktop hosts, and
 * development tools. Registrations are payload-based and framework-neutral.
 */
export class IntegrationActionCatalog {
  private readonly actions = new Map<string, IntegrationActionRegistration<any, any>>();
  private readonly entityLabel: string;
  private readonly onError?: (
    error: unknown,
    actionId: string,
    payload: unknown
  ) => void;

  constructor(options: IntegrationActionCatalogOptions = {}) {
    this.entityLabel = options.entityLabel || 'Integration action';
    this.onError = options.onError;
  }

  get size(): number {
    return this.actions.size;
  }

  register<TPayload, TResult>(
    action: IntegrationActionRegistration<TPayload, TResult>
  ): () => void {
    if (!action.id.trim()) {
      throw new Error(`${this.entityLabel}s require a non-empty id.`);
    }
    if (typeof action.execute !== 'function') {
      throw new Error(
        `${this.entityLabel} "${action.id}" requires an execute handler.`
      );
    }
    if (this.actions.has(action.id)) {
      throw new Error(
        `${this.entityLabel} "${action.id}" is already registered.`
      );
    }

    this.actions.set(action.id, action);
    return () => {
      if (this.actions.get(action.id) === action) {
        this.actions.delete(action.id);
      }
    };
  }

  unregister(id: string): boolean {
    return this.actions.delete(id);
  }

  has(id: string): boolean {
    return this.actions.has(id);
  }

  list(): readonly IntegrationActionDescriptor[] {
    return Array.from(this.actions.values()).map(action => {
      const descriptor: IntegrationActionDescriptor = {
        id: action.id,
        description: action.description
      };
      if (action.integrationId !== undefined) {
        return {
          ...descriptor,
          integrationId: action.integrationId
        };
      }
      return descriptor;
    });
  }

  async execute<TPayload, TResult>(id: string, payload: TPayload): Promise<TResult> {
    const action = this.actions.get(id) as
      | IntegrationActionRegistration<TPayload, TResult>
      | undefined;
    if (!action) {
      throw new Error(`${this.entityLabel} "${id}" is not registered.`);
    }

    try {
      return await action.execute(payload);
    } catch (error) {
      this.onError?.(error, id, payload);
      throw error;
    }
  }

  clear(): void {
    this.actions.clear();
  }
}
