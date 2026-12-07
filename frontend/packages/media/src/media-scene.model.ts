export interface MediaSceneLike {
  id?: string;
  week?: number;
  index?: number;
  scenario?: string;
  media?: {
    cues: readonly MediaCueLike[];
  };
}

export interface MediaCueLike {
  id?: string;
  kind?: string;
  prompt?: string;
  assetRef?: string;
  optional: boolean;
}
