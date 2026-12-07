import { Observable } from 'rxjs';

import {
  LoreConstraintResolutionRequest,
  LoreConstraintResolutionResult,
  LoreConstraintValidationResult,
  LoreIntakeApplyRequest,
  LoreIntakePreview,
  LoreIntakePreviewRequest,
  LoreIntakeResult,
  WorldLoreBookMutation,
  WorldLoreEntry,
  WorldLoreEntryMutation,
  WorldLoreWorkspace
} from './world-lore.model';

export interface WorldLoreCatalogClientPort {
  readWorkspace(simulationId: number): Observable<WorldLoreWorkspace>;
  loadEntries(lorebookId: number): Observable<readonly WorldLoreEntry[]>;
  createBook(request: WorldLoreBookMutation): Observable<WorldLoreBookMutation & { id: number }>;
  updateBook(
    lorebookId: number,
    request: WorldLoreBookMutation
  ): Observable<WorldLoreBookMutation & { id: number }>;
  deleteBook(lorebookId: number): Observable<void>;
  createEntry(lorebookId: number, request: WorldLoreEntryMutation): Observable<WorldLoreEntry>;
  updateEntry(
    lorebookId: number,
    entryId: number,
    request: WorldLoreEntryMutation
  ): Observable<WorldLoreEntry>;
  deleteEntry(lorebookId: number, entryId: number): Observable<void>;
}

export interface WorldLoreIntakeClientPort {
  preview(simulationId: number, request: LoreIntakePreviewRequest): Observable<LoreIntakePreview>;
  apply(simulationId: number, request: LoreIntakeApplyRequest): Observable<LoreIntakeResult>;
}

export interface WorldLoreClientPort
  extends WorldLoreCatalogClientPort, WorldLoreIntakeClientPort {
  validate(simulationId: number): Observable<LoreConstraintValidationResult>;
  resolve(
    simulationId: number,
    request: LoreConstraintResolutionRequest
  ): Observable<LoreConstraintResolutionResult>;
}
