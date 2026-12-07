import {
  IntegrationActionCatalog,
  IntegrationActionCatalogOptions,
  IntegrationActionDescriptor,
  IntegrationActionHandler,
  IntegrationActionRegistration
} from '@elthoria/integration-runtime';

export type ScenePlayerCommandHandler<TPayload = unknown, TResult = unknown> =
  IntegrationActionHandler<TPayload, TResult>;

export type ScenePlayerCommandRegistration<TPayload = unknown, TResult = unknown> =
  IntegrationActionRegistration<TPayload, TResult>;

export type ScenePlayerCommandDescriptor = IntegrationActionDescriptor;

export interface ScenePlayerCommandRegistryOptions {
  onError?: (error: unknown, commandId: string, payload: unknown) => void;
}

/**
 * Compatibility facade over the reusable integration action catalog. Existing
 * player hosts retain their command names and error wording while integrations,
 * desktop shells, and development tools share one implementation.
 */
export class ScenePlayerCommandRegistry extends IntegrationActionCatalog {
  constructor(options: ScenePlayerCommandRegistryOptions = {}) {
    const catalogOptions: IntegrationActionCatalogOptions = {
      entityLabel: 'Player command',
      onError: options.onError
    };
    super(catalogOptions);
  }
}
