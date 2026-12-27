import { Injectable } from '@angular/core';
import { Position, GridType } from '../models/grid.model';
import { OffsetType, getNeighbors, getDistance, getPositionsInRadius, areAdjacent } from '@elthoria/tactical-grid';

/** Injectable compatibility facade for the framework-neutral grid geometry. */
@Injectable({
  providedIn: 'root'
})
export class HexCoordinateService {
  getNeighbors(position: Position, gridType: GridType = 'square', offsetType?: OffsetType): Position[] {
    return getNeighbors(position, gridType, offsetType);
  }
  getDistance(from: Position, to: Position, gridType: GridType = 'square', offsetType?: OffsetType): number {
    return getDistance(from, to, gridType, offsetType);
  }
  getPositionsInRadius(center: Position, radius: number, gridType: GridType = 'square', offsetType?: OffsetType): Position[] {
    return getPositionsInRadius(center, radius, gridType, offsetType);
  }
  areAdjacent(pos1: Position, pos2: Position, gridType: GridType = 'square', offsetType?: OffsetType): boolean {
    return areAdjacent(pos1, pos2, gridType, offsetType);
  }
}
