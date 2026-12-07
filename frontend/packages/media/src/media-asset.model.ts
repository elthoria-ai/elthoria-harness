export interface MediaAsset {
  id: string;
  kind: string;
  name: string;
  uri?: string;
  thumbnailUri?: string;
  contentType?: string;
  width?: number;
  height?: number;
  source: string;
  status: string;
  tags: string[];
  metadata: { [key: string]: string };
}
