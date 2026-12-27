import { Injectable } from '@angular/core';
import { BehaviorSubject, Observable } from 'rxjs';
import { Position, Marker, Grid } from '../models/grid.model';
import {
  MarkerDragState,
  DropValidationResult,
  MarkerDragEvent,
  MarkerDropEvent,
  MarkerDragOptions,
  DEFAULT_MARKER_DRAG_OPTIONS
} from '../models/marker-drag-drop.model';

@Injectable({
  providedIn: 'root'
})
export class MarkerDragDropService {
  private dragStateSubject = new BehaviorSubject<MarkerDragState | null>(null);
  public dragState$: Observable<MarkerDragState | null> = this.dragStateSubject.asObservable();

  private dragOptions: MarkerDragOptions = DEFAULT_MARKER_DRAG_OPTIONS;
  private currentGrid: Grid | null = null;

  constructor() {}

  /**
   * Set the current grid for validation
   */
  setGrid(grid: Grid | null): void {
    this.currentGrid = grid;
  }

  /**
   * Set drag options
   */
  setDragOptions(options: Partial<MarkerDragOptions>): void {
    this.dragOptions = { ...this.dragOptions, ...options };
  }

  /**
   * Get current drag options
   */
  getDragOptions(): MarkerDragOptions {
    return { ...this.dragOptions };
  }

  /**
   * Start dragging a marker
   */
  startDrag(marker: Marker, sourcePosition: Position): void {
    const dragState: MarkerDragState = {
      marker: marker,
      sourcePosition: sourcePosition,
      isDragging: true,
      dragStartTime: Date.now()
    };
    
    this.dragStateSubject.next(dragState);
    console.log('Started dragging marker:', marker.id, 'from position:', sourcePosition);
  }

  /**
   * End dragging (cancel)
   */
  endDrag(): void {
    console.log('Ended drag');
    this.dragStateSubject.next(null);
  }

  /**
   * Get current drag state
   */
  getCurrentDragState(): MarkerDragState | null {
    return this.dragStateSubject.value;
  }

  /**
   * Check if currently dragging
   */
  isDragging(): boolean {
    return this.dragStateSubject.value !== null;
  }

  /**
   * Validate if a marker can be dropped at the target position
   */
  validateDrop(targetPosition: Position, grid?: Grid): DropValidationResult {
    const dragState = this.getCurrentDragState();
    
    if (!dragState) {
      return {
        valid: false,
        reason: 'No active drag operation'
      };
    }

    const currentGrid = grid || this.currentGrid;
    
    if (!currentGrid) {
      return {
        valid: false,
        reason: 'No grid available for validation'
      };
    }

    // Check if target position is within grid bounds
    if (!this.isWithinBounds(targetPosition, currentGrid)) {
      return {
        valid: false,
        reason: 'Target position is outside grid bounds'
      };
    }

    // Check if dropping on the same position
    if (this.isSamePosition(dragState.sourcePosition, targetPosition)) {
      return {
        valid: false,
        reason: 'Cannot drop marker on its current position'
      };
    }

    // Check if target cell is accessible (not a wall, etc.)
    const cellType = this.getCellAt(targetPosition, currentGrid);
    if (cellType === '#') {
      return {
        valid: false,
        reason: 'Cannot place marker on wall'
      };
    }

    // Check if another marker already exists at target position
    const existingMarker = this.getMarkerAt(targetPosition, currentGrid);
    if (existingMarker && existingMarker.id !== dragState.marker.id) {
      return {
        valid: true,
        warnings: [`Another marker "${existingMarker.label || existingMarker.id}" exists at this position`]
      };
    }

    return {
      valid: true
    };
  }

  /**
   * Execute the drop operation
   */
  executeDrop(targetPosition: Position, grid: Grid): { success: boolean; marker?: Marker; error?: string } {
    const dragState = this.getCurrentDragState();
    
    if (!dragState) {
      return {
        success: false,
        error: 'No active drag operation'
      };
    }

    // Validate drop if required
    if (this.dragOptions.validateBeforeDrop) {
      const validation = this.validateDrop(targetPosition, grid);
      if (!validation.valid && !this.dragOptions.allowInvalidDrop) {
        this.endDrag();
        return {
          success: false,
          error: validation.reason || 'Invalid drop position'
        };
      }
    }

    // Update marker position
    const updatedMarker: Marker = {
      ...dragState.marker,
      position: { ...targetPosition },
      updatedAt: new Date()
    };

    // End drag operation
    this.endDrag();

    console.log('Dropped marker:', updatedMarker.id, 'at position:', targetPosition);

    return {
      success: true,
      marker: updatedMarker
    };
  }

  /**
   * Check if position is within grid bounds
   */
  private isWithinBounds(position: Position, grid: Grid): boolean {
    return position.x >= 0 && 
           position.x < grid.width && 
           position.y >= 0 && 
           position.y < grid.height;
  }

  /**
   * Check if two positions are the same
   */
  private isSamePosition(pos1: Position, pos2: Position): boolean {
    return pos1.x === pos2.x && pos1.y === pos2.y;
  }

  /**
   * Get cell type at position
   */
  private getCellAt(position: Position, grid: Grid): string {
    if (!this.isWithinBounds(position, grid)) {
      return '';
    }

    const cells = grid.cells.split('\n');
    if (position.y >= 0 && position.y < cells.length) {
      const row = cells[position.y];
      if (position.x >= 0 && position.x < row.length) {
        return row[position.x];
      }
    }
    
    return '';
  }

  /**
   * Get marker at position
   */
  private getMarkerAt(position: Position, grid: Grid): Marker | null {
    if (!grid.markers) {
      return null;
    }

    const markers = Object.values(grid.markers);
    return markers.find(m => 
      m.position.x === position.x && 
      m.position.y === position.y
    ) || null;
  }

  /**
   * Get valid drop zones for current drag state
   */
  getValidDropZones(grid: Grid): Position[] {
    const dragState = this.getCurrentDragState();
    
    if (!dragState) {
      return [];
    }

    const validZones: Position[] = [];

    // Check all grid positions
    for (let y = 0; y < grid.height; y++) {
      for (let x = 0; x < grid.width; x++) {
        const position: Position = { x, y };
        const validation = this.validateDrop(position, grid);
        
        if (validation.valid) {
          validZones.push(position);
        }
      }
    }

    return validZones;
  }

  /**
   * Calculate distance between two positions
   */
  getDistance(pos1: Position, pos2: Position): number {
    const dx = pos2.x - pos1.x;
    const dy = pos2.y - pos1.y;
    return Math.sqrt(dx * dx + dy * dy);
  }

  /**
   * Find nearest valid drop zone to a position
   */
  findNearestValidDropZone(position: Position, grid: Grid): Position | null {
    const validZones = this.getValidDropZones(grid);
    
    if (validZones.length === 0) {
      return null;
    }

    let nearest = validZones[0];
    let minDistance = this.getDistance(position, nearest);

    for (const zone of validZones) {
      const distance = this.getDistance(position, zone);
      if (distance < minDistance) {
        minDistance = distance;
        nearest = zone;
      }
    }

    return nearest;
  }

  /**
   * Create drag event
   */
  createDragEvent(marker: Marker, sourcePosition: Position, event: DragEvent): MarkerDragEvent {
    return {
      marker,
      sourcePosition,
      event
    };
  }

  /**
   * Create drop event
   */
  createDropEvent(marker: Marker, sourcePosition: Position, targetPosition: Position, event: DragEvent): MarkerDropEvent {
    return {
      marker,
      sourcePosition,
      targetPosition,
      event
    };
  }
}
