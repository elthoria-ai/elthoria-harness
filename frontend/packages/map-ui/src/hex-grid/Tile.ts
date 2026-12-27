import { HexLocation } from '../models/HexLocation';

export class Tile {
  constructor(
    public x: number,
    public y: number,
    public location: HexLocation
  ) {}
}
