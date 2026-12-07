import { MediaAsset } from './media-asset.model';

export interface MediaGenerationRequest {
  sceneId: string;
  cueId: string;
  kind: string;
  prompt: string;
  preferredProvider?: string;
  style?: string;
  options: { [key: string]: string };
}

export interface MediaGenerationResult {
  providerId?: string;
  completed: boolean;
  assets: MediaAsset[];
  error?: string;
}
