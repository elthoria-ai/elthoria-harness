export interface SceneExperience {
  schemaVersion: string;
  id?: string;
  week: number;
  index: number;
  title?: string;
  locationId?: string;
  locationName?: string;
  scenario?: string;
  cast: SceneParticipant[];
  motivations: { [id: string]: string };
  turns: SceneTurnExperience[];
  worldChanges: string[];
  characterChanges: string[];
  groupChanges: string[];
  placeChanges: string[];
  sourceRefs: string[];
  endReason?: string;
  tension: number;
  visibility: number;
  media: SceneMediaPlan;
}

export interface SceneParticipant {
  id?: string;
  name?: string;
}

export interface SceneTurnExperience {
  index: number;
  actorId?: string;
  actorName?: string;
  actorKind?: string;
  groupMemberIds: string[];
  speech?: string;
  action?: string;
  topic?: string;
  tone?: string;
  referencedEntityIds: string[];
  changedEntityIds: string[];
  responsive: boolean;
  advancesScenario: boolean;
  visibility: number;
  emotionalHeat: number;
}

export interface SceneMediaPlan {
  cues: SceneMediaCue[];
}

export interface SceneMediaCue {
  id?: string;
  kind?: string;
  prompt?: string;
  assetRef?: string;
  optional: boolean;
}