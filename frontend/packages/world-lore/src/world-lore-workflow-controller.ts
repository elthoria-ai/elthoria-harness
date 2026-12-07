import { BehaviorSubject, Observable, Subject, Subscription, take } from 'rxjs';

import { WorldLoreClientPort } from './world-lore-client.port';
import {
  createInitialWorldLoreWorkflowState,
  LoreConstraintAction,
  LoreConstraintIssue,
  LoreConstraintResolutionResult,
  LoreConstraintValidationResult,
  LoreIntakeApplyRequest,
  LoreIntakePreview,
  LoreIntakeResult,
  WorldLoreBookMutation,
  WorldLoreEntryMutation,
  WorldLoreWorkflowEvent,
  WorldLoreWorkflowState,
  WorldLoreWorkspace
} from './world-lore.model';

export class WorldLoreWorkflowController {
  private readonly stateSubject = new BehaviorSubject<WorldLoreWorkflowState>(
    createInitialWorldLoreWorkflowState()
  );
  private readonly eventSubject = new Subject<WorldLoreWorkflowEvent>();
  private operationSubscription?: Subscription;
  private workspaceSubscription?: Subscription;
  private catalogSubscription?: Subscription;
  private simulationId: number | null = null;
  private contextRevision = 0;
  private workspaceRequestRevision = 0;
  private refreshRevision = 0;
  private destroyed = false;

  readonly state$: Observable<WorldLoreWorkflowState> = this.stateSubject.asObservable();
  readonly events$: Observable<WorldLoreWorkflowEvent> = this.eventSubject.asObservable();

  constructor(private readonly client: WorldLoreClientPort) {}

  bindSimulation(
    simulationId: number | null | undefined,
    refreshRevision = 0
  ): boolean {
    if (this.destroyed) {
      return false;
    }
    const normalized = this.normalizeSimulationId(simulationId);
    const normalizedRefresh = Number.isFinite(refreshRevision) ? refreshRevision : 0;
    if (normalized === this.simulationId && normalizedRefresh === this.refreshRevision) {
      return false;
    }

    if (normalized === this.simulationId) {
      this.refreshRevision = normalizedRefresh;
      this.refreshWorkspace();
      return true;
    }

    this.contextRevision += 1;
    this.workspaceRequestRevision += 1;
    this.operationSubscription?.unsubscribe();
    this.workspaceSubscription?.unsubscribe();
    this.catalogSubscription?.unsubscribe();
    this.operationSubscription = undefined;
    this.workspaceSubscription = undefined;
    this.catalogSubscription = undefined;
    this.simulationId = normalized;
    this.refreshRevision = normalizedRefresh;
    this.publish(createInitialWorldLoreWorkflowState());
    if (normalized !== null) {
      this.refreshWorkspace();
    }
    return true;
  }

  refreshWorkspace(): boolean {
    if (this.destroyed || this.simulationId === null) {
      return false;
    }
    const revision = ++this.workspaceRequestRevision;
    const simulationId = this.simulationId;
    this.workspaceSubscription?.unsubscribe();
    this.publish({
      ...this.stateSubject.value,
      workspaceLoading: true,
      workspaceError: undefined
    });
    const subscription = this.client.readWorkspace(simulationId).pipe(take(1)).subscribe({
      next: workspace => this.completeWorkspace(revision, simulationId, workspace),
      error: error => this.failWorkspace(revision, simulationId, error)
    });
    if (!subscription.closed) {
      this.workspaceSubscription = subscription;
    }
    return true;
  }

  loadEntries(lorebookId: number): boolean {
    if (!this.canStartCatalog() || !Number.isFinite(lorebookId) || lorebookId <= 0) {
      return false;
    }
    const revision = this.contextRevision;
    this.publish({
      ...this.stateSubject.value,
      loadingEntriesFor: lorebookId,
      workspaceError: undefined
    });
    this.trackCatalog(this.client.loadEntries(lorebookId).pipe(take(1)).subscribe({
      next: entries => {
        if (!this.isCurrent(revision)) {
          return;
        }
        this.catalogSubscription = undefined;
        this.publish({
          ...this.stateSubject.value,
          loadingEntriesFor: null,
          entriesByBook: {
            ...this.stateSubject.value.entriesByBook,
            [lorebookId]: (entries ?? []).map(entry => ({ ...entry }))
          }
        });
      },
      error: error => this.failCatalog(revision, 'Loading lore entries failed', error)
    }));
    return true;
  }

  createBook(request: WorldLoreBookMutation): boolean {
    return this.runCatalogMutation(
      'create-book',
      'Lorebook created.',
      () => this.client.createBook({ ...request }),
      undefined
    );
  }

  updateBook(lorebookId: number, request: WorldLoreBookMutation): boolean {
    if (!this.validId(lorebookId)) {
      return false;
    }
    return this.runCatalogMutation(
      `update-book-${lorebookId}`,
      'Lorebook updated.',
      () => this.client.updateBook(lorebookId, { ...request }),
      lorebookId
    );
  }

  deleteBook(lorebookId: number): boolean {
    if (!this.validId(lorebookId)) {
      return false;
    }
    return this.runCatalogMutation(
      `delete-book-${lorebookId}`,
      'Lorebook deleted.',
      () => this.client.deleteBook(lorebookId),
      lorebookId,
      true
    );
  }

  createEntry(lorebookId: number, request: WorldLoreEntryMutation): boolean {
    if (!this.validId(lorebookId)) {
      return false;
    }
    return this.runCatalogMutation(
      `create-entry-${lorebookId}`,
      'Lore entry created.',
      () => this.client.createEntry(lorebookId, { ...request }),
      lorebookId
    );
  }

  updateEntry(
    lorebookId: number,
    entryId: number,
    request: WorldLoreEntryMutation
  ): boolean {
    if (!this.validId(lorebookId) || !this.validId(entryId)) {
      return false;
    }
    return this.runCatalogMutation(
      `update-entry-${entryId}`,
      'Lore entry updated.',
      () => this.client.updateEntry(lorebookId, entryId, { ...request }),
      lorebookId
    );
  }

  deleteEntry(lorebookId: number, entryId: number): boolean {
    if (!this.validId(lorebookId) || !this.validId(entryId)) {
      return false;
    }
    return this.runCatalogMutation(
      `delete-entry-${entryId}`,
      'Lore entry deleted.',
      () => this.client.deleteEntry(lorebookId, entryId),
      lorebookId
    );
  }


  preview(text: string): boolean {
    const normalized = text?.trim();
    if (!this.canStart() || this.simulationId === null || !normalized) {
      return false;
    }

    const revision = this.contextRevision;
    this.publish({
      ...this.stateSubject.value,
      previewing: true,
      preview: null,
      lastResult: null,
      notice: undefined,
      error: undefined
    });
    this.track(this.client.preview(this.simulationId, { text: normalized }).pipe(take(1)).subscribe({
      next: preview => this.completePreview(revision, preview),
      error: error => this.fail(revision, 'Preview failed', error)
    }));
    return true;
  }

  apply(request: LoreIntakeApplyRequest): boolean {
    if (
      !this.canStart()
      || this.simulationId === null
      || !request
      || (request.entities ?? []).length === 0
    ) {
      return false;
    }

    const revision = this.contextRevision;
    const persistedLore = request.persistLore !== false;
    this.publish({
      ...this.stateSubject.value,
      applying: true,
      lastResult: null,
      notice: undefined,
      error: undefined
    });
    this.track(this.client.apply(this.simulationId, request).pipe(take(1)).subscribe({
      next: result => this.completeApply(revision, result, persistedLore),
      error: error => this.fail(revision, 'Apply failed', error)
    }));
    return true;
  }

  validate(): boolean {
    if (!this.canStart() || this.simulationId === null) {
      return false;
    }

    const revision = this.contextRevision;
    this.publish({
      ...this.stateSubject.value,
      validating: true,
      error: undefined
    });
    this.track(this.client.validate(this.simulationId).pipe(take(1)).subscribe({
      next: validation => this.completeValidation(revision, validation),
      error: error => this.fail(revision, 'Validation failed', error)
    }));
    return true;
  }

  resolve(issue: LoreConstraintIssue, action: LoreConstraintAction): boolean {
    const validation = this.stateSubject.value.validation;
    const currentIssue = validation?.issues.find(candidate =>
      candidate.key === issue?.key && candidate.atomKey === issue?.atomKey
    );
    if (!currentIssue) {
      this.publish({
        ...this.stateSubject.value,
        error: 'Lore constraints changed. Validate again before resolving this issue.'
      });
      return false;
    }
    if (!this.canStart() || this.simulationId === null) {
      return false;
    }

    const revision = this.contextRevision;
    this.publish({
      ...this.stateSubject.value,
      resolvingKey: currentIssue.key,
      notice: undefined,
      error: undefined
    });
    this.track(this.client.resolve(this.simulationId, {
      constraintKey: currentIssue.key,
      atomKey: currentIssue.atomKey,
      action
    }).pipe(take(1)).subscribe({
      next: result => this.completeResolution(revision, result),
      error: error => this.fail(revision, 'Resolve failed', error)
    }));
    return true;
  }

  discardPreview(): void {
    if (this.destroyed || this.stateSubject.value.applying) {
      return;
    }
    this.publish({
      ...this.stateSubject.value,
      preview: null,
      notice: undefined,
      error: undefined
    });
  }

  destroy(): void {
    if (this.destroyed) {
      return;
    }
    this.destroyed = true;
    this.contextRevision += 1;
    this.workspaceRequestRevision += 1;
    this.operationSubscription?.unsubscribe();
    this.workspaceSubscription?.unsubscribe();
    this.catalogSubscription?.unsubscribe();
    this.operationSubscription = undefined;
    this.workspaceSubscription = undefined;
    this.catalogSubscription = undefined;
    this.stateSubject.complete();
    this.eventSubject.complete();
  }

  private completePreview(revision: number, preview: LoreIntakePreview): void {
    if (!this.isCurrent(revision)) {
      return;
    }
    this.operationSubscription = undefined;
    this.publish({
      ...this.stateSubject.value,
      previewing: false,
      preview: {
        ...preview,
        entities: [...(preview?.entities ?? [])],
        relations: [...(preview?.relations ?? [])],
        skippedNames: [...(preview?.skippedNames ?? [])],
        warnings: [...(preview?.warnings ?? [])]
      },
      notice: (preview?.entities ?? []).length === 0
        ? 'No entities were recognized. Tag lines with a kind and try again.'
        : undefined,
      error: undefined
    });
  }

  private completeApply(
    revision: number,
    result: LoreIntakeResult,
    persistedLore: boolean
  ): void {
    if (!this.isCurrent(revision)) {
      return;
    }
    this.operationSubscription = undefined;
    this.publish({
      ...this.stateSubject.value,
      applying: false,
      preview: null,
      lastResult: result,
      validation: result.validation ?? this.stateSubject.value.validation,
      notice: result.message || 'Lore applied.',
      error: undefined
    });
    this.eventSubject.next({
      type: 'lore-applied',
      result,
      worldChanged: true,
      persistedLore
    });
    if (persistedLore) {
      this.refreshWorkspace();
    }
  }

  private completeValidation(
    revision: number,
    validation: LoreConstraintValidationResult
  ): void {
    if (!this.isCurrent(revision)) {
      return;
    }
    this.operationSubscription = undefined;
    this.publish({
      ...this.stateSubject.value,
      validating: false,
      validation,
      error: undefined
    });
  }

  private completeResolution(
    revision: number,
    result: LoreConstraintResolutionResult
  ): void {

    if (!this.isCurrent(revision)) {
      return;
    }
    this.operationSubscription = undefined;
    const worldChanged = result.action === 'RETCON_SIM';
    this.publish({
      ...this.stateSubject.value,
      resolvingKey: null,
      lastResolution: result,
      notice: result.message || 'Lore constraint resolved.',
      error: undefined
    });
    this.eventSubject.next({
      type: 'constraint-resolved',
      result,
      worldChanged,
      persistedLore: result.action === 'FLAG_LORE'
    });
    if (result.action === 'FLAG_LORE') {
      this.refreshWorkspace();
    }
    this.validate();
  }

  private completeWorkspace(
    requestRevision: number,
    simulationId: number,
    workspace: WorldLoreWorkspace
  ): void {
    if (
      this.destroyed
      || requestRevision !== this.workspaceRequestRevision
      || simulationId !== this.simulationId
    ) {
      return;
    }
    this.workspaceSubscription = undefined;
    this.publish({
      ...this.stateSubject.value,
      workspaceLoading: false,
      workspace: {
        ...workspace,
        lorebooks: (workspace?.lorebooks ?? []).map(book => ({ ...book })),
        actions: (workspace?.actions ?? []).map(action => ({ ...action }))
      },
      workspaceError: undefined
    });
  }

  private failWorkspace(requestRevision: number, simulationId: number, error: unknown): void {
    if (
      this.destroyed
      || requestRevision !== this.workspaceRequestRevision
      || simulationId !== this.simulationId
    ) {
      return;
    }
    this.workspaceSubscription = undefined;
    this.publish({
      ...this.stateSubject.value,
      workspaceLoading: false,
      workspaceError: `Loading Lore workspace failed: ${this.errorMessage(error)}`
    });
  }

  private runCatalogMutation<T>(
    operation: string,
    message: string,
    request: () => Observable<T>,
    reloadEntriesFor?: number,
    removeEntries = false
  ): boolean {
    if (!this.canStartCatalog()) {
      return false;
    }
    const revision = this.contextRevision;
    this.publish({
      ...this.stateSubject.value,
      catalogMutating: true,
      catalogOperation: operation,
      workspaceError: undefined
    });
    this.trackCatalog(request().pipe(take(1)).subscribe({
      next: () => {
        if (!this.isCurrent(revision)) {
          return;
        }
        this.catalogSubscription = undefined;
        const entriesByBook = { ...this.stateSubject.value.entriesByBook };
        if (removeEntries && reloadEntriesFor !== undefined) {
          delete entriesByBook[reloadEntriesFor];
        }
        this.publish({
          ...this.stateSubject.value,
          catalogMutating: false,
          catalogOperation: null,
          entriesByBook,
          notice: message
        });
        this.eventSubject.next({
          type: 'catalog-updated',
          message,
          worldChanged: false,
          persistedLore: false
        });
        this.refreshWorkspace();
        if (!removeEntries && reloadEntriesFor !== undefined) {
          this.loadEntries(reloadEntriesFor);
        }
      },
      error: error => this.failCatalog(revision, 'Lore catalog update failed', error)
    }));
    return true;
  }

  private failCatalog(revision: number, prefix: string, error: unknown): void {
    if (!this.isCurrent(revision)) {
      return;
    }
    this.catalogSubscription = undefined;
    this.publish({
      ...this.stateSubject.value,
      catalogMutating: false,
      catalogOperation: null,
      loadingEntriesFor: null,
      workspaceError: `${prefix}: ${this.errorMessage(error)}`
    });
  }

  private fail(revision: number, prefix: string, error: unknown): void {
    if (!this.isCurrent(revision)) {
      return;
    }
    this.operationSubscription = undefined;
    this.publish({
      ...this.stateSubject.value,
      previewing: false,
      applying: false,
      validating: false,
      resolvingKey: null,
      error: `${prefix}: ${this.errorMessage(error)}`
    });
  }

  private canStart(): boolean {
    const state = this.stateSubject.value;
    return !this.destroyed
      && this.simulationId !== null
      && !state.previewing
      && !state.applying
      && !state.validating
      && state.resolvingKey === null;
  }

  private canStartCatalog(): boolean {
    const state = this.stateSubject.value;
    return !this.destroyed
      && this.simulationId !== null
      && !state.catalogMutating
      && state.loadingEntriesFor === null;
  }

  private track(subscription: Subscription): void {
    // A synchronous completion may start a follow-up operation (resolution refresh).
    // Do not let the already-closed outer subscription overwrite that live subscription.
    if (!subscription.closed) {
      this.operationSubscription = subscription;
    }
  }

  private trackCatalog(subscription: Subscription): void {
    if (!subscription.closed) {
      this.catalogSubscription = subscription;
    }
  }

  private validId(id: number): boolean {
    return Number.isFinite(id) && id > 0;
  }

  private isCurrent(revision: number): boolean {
    return !this.destroyed && revision === this.contextRevision;
  }

  private normalizeSimulationId(simulationId: number | null | undefined): number | null {
    return simulationId !== null
      && simulationId !== undefined
      && Number.isFinite(simulationId)
      && simulationId > 0
        ? simulationId
        : null;
  }

  private errorMessage(error: unknown): string {
    if (error instanceof Error && error.message) {
      return error.message;
    }
    if (
      error
      && typeof error === 'object'

      && 'message' in error
      && typeof error.message === 'string'
    ) {
      return error.message;
    }
    return 'Lore could not be updated.';
  }

  private publish(state: WorldLoreWorkflowState): void {
    if (!this.destroyed) {
      this.stateSubject.next(state);
    }
  }
}
