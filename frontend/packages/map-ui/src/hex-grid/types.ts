export { HexDirection } from '@elthoria/hex-board-view';
import { HexDirection } from '@elthoria/hex-board-view';

export interface HexCoordinate {
  x: number;
  y: number;
}

export interface DirectionalCoordinate {
  direction: HexDirection;
  center: HexCoordinate;
}