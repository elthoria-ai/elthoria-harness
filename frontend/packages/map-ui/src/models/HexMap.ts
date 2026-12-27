import { HexLocation } from './HexLocation';

export interface HexMap {
    id?: number;
    name: string;
    description: string;
    hexLocations: HexLocation[];
}