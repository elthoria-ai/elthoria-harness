import { Position, Marker } from './grid.model';

/**
 * Drag state for tracking what's being dragged
 */
export interface MarkerDragState {
  marker: Marker;
  sourcePosition: Position;
  isDragging: boolean;
  dragStartTime: number;
}

/**
 * Drop validation result
 */
export interface DropValidationResult {
  valid: boolean;
  reason?: string;
  warnings?: string[];
}

/**
 * Drag event data
 */
export interface MarkerDragEvent {
  marker: Marker;
  sourcePosition: Position;
  targetPosition?: Position;
  event: DragEvent;
}

/**
 * Drop event data
 */
export interface MarkerDropEvent {
  marker: Marker;
  sourcePosition: Position;
  targetPosition: Position;
  event: DragEvent;
}

/**
 * Drag options for markers
 */
export interface MarkerDragOptions {
  allowInvalidDrop?: boolean;
  showDropZones?: boolean;
  snapToGrid?: boolean;
  animateMovement?: boolean;
  validateBeforeDrop?: boolean;
}

/**
 * Marker drag configuration
 */
export const DEFAULT_MARKER_DRAG_OPTIONS: MarkerDragOptions = {
  allowInvalidDrop: false,
  showDropZones: true,
  snapToGrid: true,
  animateMovement: true,
  validateBeforeDrop: true
};
