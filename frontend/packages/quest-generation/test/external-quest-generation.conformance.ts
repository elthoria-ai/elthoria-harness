import {
  DEFAULT_WORLD_QUEST_HOOK_COUNT,
  ELTHORIA_QUEST_GENERATION_VERSION,
  WorldQuestGenerationClientPort,
  WorldQuestGenerationWorkflowController,
  WorldQuestMaterializationDraft,
  WORLD_QUEST_HOOK_SCHEMA_VERSION,
  WORLD_QUEST_MATERIALIZATION_RESULT_SCHEMA_VERSION
} from '@elthoria/quest-generation';

declare const client: WorldQuestGenerationClientPort;

const workflow = new WorldQuestGenerationWorkflowController(client);
const draft: WorldQuestMaterializationDraft = {
  title: 'The vanished road',
  summary: 'Caravans disappear beneath a moonless sky.'
};

const version: '1.0.0' = ELTHORIA_QUEST_GENERATION_VERSION;
const hookSchema: 'elthoria.quest-hook.v1' = WORLD_QUEST_HOOK_SCHEMA_VERSION;
const resultSchema: 'elthoria.quest-materialization-result.v1' =
  WORLD_QUEST_MATERIALIZATION_RESULT_SCHEMA_VERSION;

workflow.bindSimulation(42, 7);
workflow.forge(DEFAULT_WORLD_QUEST_HOOK_COUNT);
workflow.materialize(draft);

void version;
void hookSchema;
void resultSchema;
workflow.destroy();
