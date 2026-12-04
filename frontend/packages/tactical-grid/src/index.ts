export type { Position, GridType, OffsetType, TacticalLayout, CellGeometry, GridDimensions } from './geometry.js';
export { normalizeLayout, getNeighbors, getDistance, getPositionsInRadius, areAdjacent,
  getCellGeometry, getGridDimensions } from './geometry.js';
export { TacticalGridController, copyTacticalContext, createTacticalIntent } from './interaction.js';
export type { TacticalInteractionMode, TacticalViewContext, TacticalSubjectKind, TacticalSubject,
  TacticalGridIntent, TacticalRequest } from './interaction.js';
export { TACTICAL_BOARD_SCHEMA, TACTICAL_COMMAND_SCHEMA, TACTICAL_RESULT_SCHEMA,
  TacticalBoardProtocolError, readTacticalBoardSnapshot, TacticalBoardHttpClient,
  TacticalBoardSession, toTacticalRendererGrid } from './persistence.js';
export type { TacticalBoardSnapshot, TacticalBoardSubject, TacticalBoardCommand,
  TacticalBoardResult, TacticalBoardTransport, TacticalRendererGrid } from './persistence.js';
