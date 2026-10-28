import {
  IntegrationCatalog,
  IntegrationRuntime
} from '@elthoria/integration-runtime';
import type {
  IntegrationActionRegistration,
  IntegrationRuntimeSnapshot
} from '@elthoria/integration-runtime';

const action: IntegrationActionRegistration<{ value: number }, number> = {
  id: 'external.example.action',
  execute: payload => payload.value + 1
};
const catalog: IntegrationCatalog<{ connect(): void }> = new IntegrationCatalog();
const runtime: IntegrationRuntime<{ connect(): void }> = new IntegrationRuntime();
const snapshot: IntegrationRuntimeSnapshot = runtime.snapshot();

void action;
void catalog;
void snapshot;
