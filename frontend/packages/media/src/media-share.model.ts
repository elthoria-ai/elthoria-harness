import { MediaAsset } from './media-asset.model';

export interface MediaAssetSharePayload {
  schemaVersion: string;
  simulationId?: number;
  asset: MediaAsset;
  sourceUrl?: string;
}

export interface MediaManifestSharePayload {
  schemaVersion: string;
  simulationId?: number;
  sceneKey?: string;
  assets: MediaAsset[];
  sourceUrl?: string;
}
