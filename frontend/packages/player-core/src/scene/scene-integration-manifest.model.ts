export interface SceneIntegrationManifest {
  schemaVersion: string;
  product: string;
  sceneSchemaVersion: string;
  eventSchemaVersion: string;
  /** Optional while older integration-manifest providers remain compatible. */
  worldSimulationReadApiVersion?: string;
  /** Projection versions advertised by the public world-simulation read API. */
  worldSimulationProjectionSchemaVersions?: Readonly<Record<string, string>>;
  /** Optional while older integration-manifest providers remain compatible. */
  worldSimulationCommandApiVersion?: string;
  /** Request schemas accepted by the trusted world-simulation command API. */
  worldSimulationCommandSchemaVersions?: Readonly<Record<string, string>>;
  /** Result schemas returned by the trusted world-simulation command API. */
  worldSimulationCommandResultSchemaVersions?: Readonly<Record<string, string>>;
  capabilities: string[];
  mediaKinds: string[];
  mediaProviders: string[];
  mcpTools: string[];
  endpointTemplates: { [name: string]: string };
}
