import { Observable } from 'rxjs';

import { SceneIntegrationAdapterContract } from './scene-integration-adapter.model';
import { createScenePlayerCapabilityManifest, ScenePlayerCapabilityManifest } from './scene-player-capability-manifest';
import { ScenePlayerCapabilityManifestStore } from './scene-player-capability-manifest-store';
import {
  ScenePlayerCommandRegistration,
  ScenePlayerCommandRegistry
} from './scene-player-command-registry';
import { registerScenePlayerBuiltinCommands } from './scene-player-built-in-commands';
import { registerScenePlayerBuiltinIntegration } from './scene-player-built-in-integrations';
import {
  ScenePlayerExtension,
  ScenePlayerExtensionRegistry
} from './scene-player-extension';
import {
  ScenePlayerIntegrationRegistration,
  ScenePlayerIntegrationRegistry
} from './scene-player-integration-registry';
import { ScenePlayerCommandPort } from './scene-player-ports.model';

export interface ScenePlayerCapabilityRegistryCoordinatorDependencies {
  extensionRegistry?: ScenePlayerExtensionRegistry;
  commandRegistry?: ScenePlayerCommandRegistry;
  registerBuiltinCommands?: boolean;
  integrationAdapter?: SceneIntegrationAdapterContract;
  registerBuiltinIntegrations?: boolean;
  integrationRegistry?: ScenePlayerIntegrationRegistry;
}

/**
 * Owns the player capability registries and their live manifest.
 *
 * The composition root uses this coordinator to keep extension, command, and
 * integration lifecycle concerns reusable for browser, test, and development
 * hosts without coupling those hosts to the service graph.
 */
export class ScenePlayerCapabilityRegistryCoordinator {
  readonly extensionRegistry: ScenePlayerExtensionRegistry;
  readonly commandRegistry: ScenePlayerCommandRegistry;
  readonly integrationRegistry: ScenePlayerIntegrationRegistry;
  readonly capabilityManifest$: Observable<ScenePlayerCapabilityManifest>;

  private readonly capabilityManifestStore: ScenePlayerCapabilityManifestStore;
  private destroyed = false;

  constructor(
    dependencies: ScenePlayerCapabilityRegistryCoordinatorDependencies,
    commands: ScenePlayerCommandPort
  ) {
    this.extensionRegistry = dependencies.extensionRegistry ?? new ScenePlayerExtensionRegistry();
    this.commandRegistry = dependencies.commandRegistry ?? new ScenePlayerCommandRegistry();
    this.integrationRegistry = dependencies.integrationRegistry ?? new ScenePlayerIntegrationRegistry();

    if (dependencies.registerBuiltinCommands !== false) {
      registerScenePlayerBuiltinCommands(this.commandRegistry, commands);
    }
    if (dependencies.registerBuiltinIntegrations !== false && dependencies.integrationAdapter) {
      registerScenePlayerBuiltinIntegration(this.integrationRegistry, dependencies.integrationAdapter);
    }

    this.capabilityManifestStore = new ScenePlayerCapabilityManifestStore(() =>
      createScenePlayerCapabilityManifest(
        this.commandRegistry,
        this.integrationRegistry,
        this.extensionRegistry
      )
    );
    this.capabilityManifest$ = this.capabilityManifestStore.manifest$;
  }

  registerExtension(extension: ScenePlayerExtension): () => void {
    const dispose = this.extensionRegistry.register(extension);
    this.refreshCapabilityManifest();
    return () => {
      dispose();
      this.refreshCapabilityManifest();
    };
  }

  registerCommand<TPayload, TResult>(
    command: ScenePlayerCommandRegistration<TPayload, TResult>
  ): () => void {
    const dispose = this.commandRegistry.register(command);
    this.refreshCapabilityManifest();
    return () => {
      dispose();
      this.refreshCapabilityManifest();
    };
  }

  registerIntegration(registration: ScenePlayerIntegrationRegistration): () => void {
    const dispose = this.integrationRegistry.register(registration);
    this.refreshCapabilityManifest();
    return () => {
      dispose();
      this.refreshCapabilityManifest();
    };
  }

  executeCommand<TPayload, TResult>(id: string, payload: TPayload): Promise<TResult> {
    return this.commandRegistry.execute(id, payload);
  }

  listCommands() {
    return this.commandRegistry.list();
  }

  getIntegration(id: string) {
    return this.integrationRegistry.get(id);
  }

  listIntegrations() {
    return this.integrationRegistry.list();
  }

  getCapabilityManifest(): ScenePlayerCapabilityManifest {
    return this.capabilityManifestStore.snapshot();
  }

  destroy(): void {
    if (this.destroyed) {
      return;
    }
    this.destroyed = true;
    this.capabilityManifestStore.destroy();
    this.extensionRegistry.clear();
    this.commandRegistry.clear();
    this.integrationRegistry.clear();
  }

  private refreshCapabilityManifest(): void {
    this.capabilityManifestStore.refresh();
  }
}
