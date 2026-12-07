# @elthoria/quest-generation

Provider-neutral quest proposal and materialization behavior for Elthoria-compatible single-player hosts.

The package owns:

- versioned quest-hook and materialization-result contracts;
- a host-provided generation/materialization port;
- deterministic request normalization and proposal identity;
- reactive single-flight workflow state;
- cancellation and stale-response protection across world changes;
- polished, overridable player copy shared with quest UIs.

HTTP, Angular dependency injection, persistence, MCP transport, world-simulation policy, and Studio authoring remain outside this artifact.

```ts
import {
  WorldQuestGenerationWorkflowController,
  WorldQuestGenerationClientPort
} from '@elthoria/quest-generation';

declare const client: WorldQuestGenerationClientPort;

const workflow = new WorldQuestGenerationWorkflowController(client);
workflow.bindSimulation(42, 7);
workflow.forge();
```
