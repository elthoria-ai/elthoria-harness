import { getCellGeometry, getGridDimensions, getNeighbors, type TacticalSubjectKind } from '@elthoria/tactical-grid';
import type { TacticalDisplayItem as Item, TacticalDisplayLayer as Layer, TacticalGridRenderState } from './types.js';

export const CELL_TYPE_NAME_MAP: Readonly<Record<string,string>> = Object.freeze({
  '.':'Floor','#':'Wall','~':'Water','^':'Rubble','+':'Door','/':'Secret Door','T':'Trap','P':'Puzzle','L':'Loot','O':'Portal','>':'Stairs Down','<':'Stairs Up','F':'Furniture','f':'Fallen Tree',
  '{':'Magic Circle','}':'Planar Gate',':':'Ley Line','`':'Corrupted Area',"'":'Sacred Shrine',',':'Vegetation',';':'Rock','|':'Chasm','_':'Bridge','[':'Alcove',']':'Pillar',
  '1':'Metal Ore','2':'Herbs','3':'Gems','4':'Wood','5':'Water Source','6':'Magic Crystal','7':'Fossil','8':'Food Source','9':'Enchanted Material','N':'NPC','$':'Merchant','!':'Quest Giver','@':'Guide','&':'Ally','?':'Mysterious NPC','E':'Entity','Q':'Boss',
  '=':'Frozen Water','"':'Grass','%':'Dense Grass','b':'Bush','d':'Sand Dune','c':'Cactus','q':'Quicksand','r':'Reed','v':'Steam Vent','A':'Stalagmite','*':'Crystal Formation','-':'Thin Ice','z':'Mosquito Swarm','I':'Standing Stone','w':'Seaweed','S':'Market Stall','a':'Astral Mist','V':'Chasm','W':'Deep Water','m':'Marble','X':'Crystallized Chaos','o':'Animal Burrow','g':'Sewer Gunk'
});
export const CELL_CLASS_MAP: Readonly<Record<string,string>> = Object.freeze({
  '.':'floor','#':'wall','~':'water','^':'rubble','+':'door','/':'secret-door','T':'trap','P':'puzzle','L':'loot','O':'portal','>':'stair-down','<':'stair-up','F':'obstacle','f':'fallen-tree',
  '{':'magic-circle','}':'portal',':':'magical','`':'corrupted-area',"'":'sacred-shrine',',':'vegetation',';':'rubble','|':'chasm','_':'bridge','[':'alcove',']':'pillar',
  '1':'resource','2':'resource','3':'resource','4':'resource','5':'resource','6':'resource','7':'resource','8':'resource','9':'resource','E':'entity','Q':'entity entity-boss','N':'npc','$':'npc merchant','!':'npc quest-giver','@':'npc guide','&':'npc ally','?':'npc mysterious',
  '%':'dense-grass','"':'grass','*':'crystal-formation','b':'bush','d':'dune','q':'quicksand','c':'cactus','r':'reed','v':'steam-vent','A':'stalagmite','z':'mosquito-swarm','w':'seaweed','a':'astral-mist','W':'deep-water','I':'standing-stone','o':'animal-burrow','g':'sewer-gunk','S':'market-stall','V':'chasm-terrain','X':'crystallized-chaos','m':'marble','=':'frozen-water','-':'thin-ice'
});
export const TERRAIN_CLASS_MAP: Readonly<Record<string,string>> = Object.freeze({
  stone_floor:'floor',stone_wall:'wall',shallow_water:'water',rubble:'rubble',grass:'grass',dense_grass:'dense-grass',wooden_floor:'wooden',marble_floor:'marble',carpet:'carpet',water:'water',deep_water:'deep-water',ice:'ice',sand:'sand',mud:'mud',snow:'snow',lava:'lava',obsidian:'obsidian',quicksand:'quicksand',magical_floor:'magical',blessed_ground:'blessed',cursed_ground:'cursed',cave_floor:'floor',cave_wall:'wall',stalagmite:'stalagmite',underground_pool:'underground-pool',crystal_formation:'crystal-formation',tree:'tree',bush:'bush',fallen_tree:'fallen-tree',sandstone:'wall',dune:'dune',cactus:'cactus',swamp_water:'swamp-water',reed:'reed',swamp_tree:'tree',steam_vent:'steam-vent',frozen_water:'frozen-water',thin_ice:'thin-ice',jungle_floor:'floor',dense_vegetation:'dense-vegetation',jungle_tree:'tree',vine_wall:'vine-wall',mosquito_swarm:'mosquito-swarm',muddy_trail:'muddy-trail',cobblestone:'cobblestone',brick_wall:'wall',wooden_wall:'wooden-wall',market_stall:'market-stall',fountain:'fountain',sewer_grate:'sewer-grate',balcony:'balcony',rooftop:'rooftop',beach_sand:'sand',tidal_rock:'wall',tide_pool:'tide-pool',seaweed:'seaweed',driftwood:'driftwood',coral:'coral',sea_cave_floor:'floor',tall_grass:'tall-grass',short_grass:'grass',boulder:'wall',wildflowers:'wildflowers',standing_stone:'standing-stone',animal_burrow:'animal-burrow',creek:'creek',cracked_stone:'floor',collapsed_wall:'collapsed-wall',ruined_wall:'wall',overgrown_floor:'overgrown-floor',crumbling_pillar:'crumbling-pillar',ancient_mosaic:'marble',sewer_stone:'floor',sewer_wall:'wall',sewer_water:'sewer-water',sewer_gunk:'sewer-gunk',drain_pipe:'drain-pipe',sewer_ledge:'floor',wooden_deck:'wooden',ship_hull:'wall',mast:'mast',cargo:'cargo',rigging:'rigging',hatch:'hatch',railing:'railing',void_floor:'void-floor',void_wall:'wall',energy_stream:'energy-stream',floating_rock:'floating-rock',portal_residue:'portal-residue',astral_mist:'astral-mist',crystallized_chaos:'crystallized-chaos',chasm:'chasm-terrain'
});
const markerColors: Readonly<Record<string,string>> = { entity:'#8B0000',loot:'#B8860B',trap:'#B22222',puzzle:'#4B0082',furniture:'#6D4C41' };
const at = (p: Item['position'] | null | undefined, x:number,y:number) => !!p && p.x === x && p.y === y;
const slug = (s:string) => s.toLowerCase().replace(/\s+/g,'-');

export class TacticalPresentationModel {
  readonly rows: readonly (readonly string[])[];
  readonly visible: ReadonlySet<string>; readonly highlighted: ReadonlySet<string>;
  private readonly layerIndex = new Map<Layer, Map<string, readonly Item[]>>();
  constructor(readonly state: TacticalGridRenderState) {
    this.rows = Object.freeze(state.grid.cells.split('\n').map(row => Object.freeze(row.split(''))));
    this.visible = new Set(state.presentation.visibleCells); this.highlighted = new Set(state.presentation.highlightedMarkers);
  }
  get grid() { return this.state.grid; }
  get p() { return this.state.presentation; }
  get gridType() { return this.state.context.layout.gridType; }
  get isHexGrid() { return this.gridType !== 'square'; }
  get backgroundImageUrl() { return this.p.backgroundImageUrl ?? null; }
  get fogOfWarEnabled() { return this.p.fogOfWarEnabled ?? false; }
  get showCoordinates() { return this.p.showCoordinates ?? false; }
  get selectedPosition() { return this.p.selectedPosition; }
  get showMovementRange() { return this.p.showMovementRange ?? false; }
  get isMobile() { return this.p.isMobile ?? false; }
  get showGridLines() { return this.p.showGridLines ?? true; }
  get highlightedMarkers() { return this.highlighted; }
  get clickMode() { return this.p.clickMode ?? 'default'; }
  private allAt(layer: Layer,x:number,y:number): readonly Item[] {
    let index = this.layerIndex.get(layer);
    if (!index) {
      index = new Map();
      for (const item of Object.values(layer)) {
        const points = item.positions ?? [item.position,item.fromPosition,item.toPosition].filter(Boolean) as NonNullable<Item['position']>[];
        for (const p of points) { const key = `${p.x},${p.y}`; const items = index.get(key) ?? []; if (!items.includes(item)) index.set(key,[...items,item]); }
      }
      this.layerIndex.set(layer,index);
    }
    return index.get(`${x},${y}`) ?? [];
  }
  item(layer: Layer,x:number,y:number): Item|null { return this.allAt(layer,x,y)[0] ?? null; }
  cell(x:number,y:number) { return this.rows[y]?.[x] ?? ''; }
  isCellVisible(x:number,y:number) { return !this.fogOfWarEnabled || this.visible.has(`${x},${y}`); }
  shouldHideCell(x:number,y:number) { return !this.isCellVisible(x,y); }
  isCellOnFogEdge(x:number,y:number) {
    return this.fogOfWarEnabled && this.isCellVisible(x,y) && getNeighbors({x,y},this.gridType,this.state.context.layout.offsetType)
      .some(p => p.x >= 0 && p.y >= 0 && p.x < this.grid.width && p.y < this.grid.height && !this.isCellVisible(p.x,p.y));
  }
  isAccessPoint(x:number,y:number) { return this.fogOfWarEnabled && this.isCellVisible(x,y) && this.clickMode !== 'trap-secret' && !!this.p.accessPoints?.some(p => at(p,x,y)); }
  getTerrainClass(x:number,y:number) { return TERRAIN_CLASS_MAP[this.grid.terrainMap[`${x},${y}`]] ?? ''; }
  terrain(x:number,y:number) { return this.grid.terrainTypes[this.grid.terrainMap[`${x},${y}`]]; }
  hasTrap(x:number,y:number) { return !!this.item(this.grid.traps,x,y); }
  isTrapRevealed(x:number,y:number) { const item = this.item(this.grid.traps,x,y); return !!(item?.id && this.p.revealedTraps?.[item.id]); }
  hasSecret(x:number,y:number) { return !!this.item(this.grid.puzzles,x,y); }
  isSecretRevealed(x:number,y:number) { const item = this.item(this.grid.puzzles,x,y); return !!(item?.id && this.p.revealedSecrets?.[item.id]); }
  hasEntity(x:number,y:number) { return !!this.item(this.grid.entities,x,y); }
  hasLoot(x:number,y:number) { return !!this.item(this.grid.loot,x,y); }
  hasObstacle(x:number,y:number) { return !!this.item(this.grid.obstacles,x,y); }
  isObstacleMainPosition(x:number,y:number) { return at(this.item(this.grid.obstacles,x,y)?.positions?.[0],x,y); }
  getFurnitureAt(x:number,y:number) { return this.allAt(this.grid.obstacles,x,y).find(item => item.category !== undefined) ?? null; }
  hasFurniture(x:number,y:number) { return !!this.getFurnitureAt(x,y); }
  isPlayerCharacterAt(x:number,y:number) { return !!Object.values(this.p.playerEntities ?? {}).find(item => at(item.position,x,y)); }
  isInMovementRange(x:number,y:number) { return !!this.p.movementRange?.some(p => at(p,x,y)); }
  hasMarker(x:number,y:number) { return this.getMarkersAt(x,y).length > 0; }
  getMarkersAt(x:number,y:number): readonly Item[] {
    return [...this.allAt(this.grid.markers,x,y)].sort((a,b) => (b.zIndex ?? 0)-(a.zIndex ?? 0)
      || (Date.parse(a.createdAt ?? '') || 0)-(Date.parse(b.createdAt ?? '') || 0));
  }
  shouldShowMarker(marker:Item) { return !this.p.showOnlyHighlighted || this.highlighted.size === 0 || this.isMarkerHighlighted(marker); }
  isMarkerHighlighted(marker:Item) { return !!marker.id && this.highlighted.has(marker.id); }
  getMarkerImageUrl(marker:Item) { const map = this.p.customMarkerImages ?? {}; for (const key of [marker.label,marker.type,marker.id]) if (key && Object.prototype.hasOwnProperty.call(map,key)) return map[key] || null; return null; }
  hasMarkerImage(marker:Item) { return this.getMarkerImageUrl(marker) !== null; }
  getGridWrapperStyle(): Record<string,string> {
    const size = getGridDimensions(this.grid.width,this.grid.height,this.state.context.layout,this.state.cellSize);
    const style: Record<string,string> = {display:'block',position:'relative',padding:'0px',width:`${size.width}px`,height:`${size.height}px`};
    if (this.backgroundImageUrl) Object.assign(style, {'background-image':`url(${JSON.stringify(this.backgroundImageUrl)})`,'background-size':'100% 100%','background-position':'center','background-repeat':'no-repeat','background-color':'transparent'});
    return style;
  }
  getFogOfWarStyle(x:number,y:number): Record<string,string> {
    const cell = getCellGeometry({x,y},this.state.context.layout,this.state.cellSize);
    const style: Record<string,string> = {position:'absolute',left:`${cell.left}px`,top:`${cell.top}px`,width:`${cell.width}px`,height:`${cell.height}px`,margin:'0px','box-sizing':'border-box','clip-path':cell.clipPath};
    if (this.shouldHideCell(x,y)) style['--fog-opacity'] = String(this.p.fogOfWarOpacity ?? 1);
    if (this.backgroundImageUrl) style['--cell-opacity'] = String(this.p.gridCellOpacity ?? .6);
    return style;
  }
  getGridCellClasses(x:number,y:number):string {
    const cell = this.cell(x,y); const terrain = this.getTerrainClass(x,y);
    const classes = ['grid-cell',...(terrain ? ['floor',terrain] : [CELL_CLASS_MAP[cell] ?? ''])];
    if (cell === 'O') classes.push('portal'); if (cell === '>' || cell === '<') classes.push('stairway');
    if (this.item(this.grid.rooms,x,y)) classes.push('room');
    if (this.item(this.grid.passages,x,y)?.status === 'hidden') classes.push('secret');
    if (this.hasTrap(x,y)) classes.push('trap',this.isTrapRevealed(x,y)?'trap-revealed':'trap-hidden');
    if (this.hasSecret(x,y)) classes.push(this.isSecretRevealed(x,y)?'secret-revealed':'secret-hidden');
    const entity = this.item(this.grid.entities,x,y);
    if (entity) { classes.push('entity'); if (entity.type) classes.push(slug(entity.type)); if (entity.creatureType) classes.push(entity.creatureType.toLowerCase()); if (rating(entity) >= 10) classes.push('boss'); }
    if (this.isPlayerCharacterAt(x,y)) classes.push('player-character');
    if (this.hasObstacle(x,y)) { classes.push('obstacle',this.isObstacleMainPosition(x,y)?'obstacle-main':'obstacle-part'); const item = this.getFurnitureAt(x,y); if(item) classes.push('furniture',`furniture-${slug(item.category!)}`); }
    if (this.hasLoot(x,y)) classes.push('loot');
    if (at(this.selectedPosition,x,y)) classes.push('selected');
    if (this.showMovementRange && this.isInMovementRange(x,y)) classes.push('movement-range');
    const quest = this.item(this.p.questMarkers ?? {},x,y); if (quest && this.p.showQuestMarkers !== false) classes.push('quest-marker',`quest-${quest.type}`,`quest-${quest.status}`);
    if (this.shouldHideCell(x,y)) classes.push('fog-of-war-hidden'); else if (this.isCellOnFogEdge(x,y)) classes.push('fog-of-war-edge');
    if (this.isAccessPoint(x,y)) classes.push('access-point'); if (at(this.grid.entrance,x,y)) classes.push('entrance'); if (at(this.grid.exit,x,y)) classes.push('exit');
    for (const [layer,prefix] of [[this.grid.magicalFeatures,'magical'],[this.grid.naturalFeatures,'natural'],[this.grid.resourceNodes,'resource']] as const) { const item = this.item(layer,x,y); if (item) { classes.push(prefix); if(item.subType) classes.push(`${prefix}-${slug(item.subType)}`); } }
    if(this.isHexGrid) classes.push('hex-cell',this.gridType);
    return classes.filter(Boolean).join(' ');
  }
  getCellContent(_x:number,_y:number) { return ''; }
  getContentAsMarker(x:number,y:number): {symbol:string;color:string;type:TacticalSubjectKind}|null {
    const entity = this.item(this.grid.entities,x,y);
    if (entity) return {symbol:entitySymbol(entity),color:entityColor(entity),type:'entity'};
    if (this.hasLoot(x,y)) return {symbol:'♦',color:markerColors['loot'],type:'loot'};
    if (this.hasTrap(x,y) && this.isTrapRevealed(x,y)) return {symbol:'☢',color:markerColors['trap'],type:'trap'};
    if (this.hasSecret(x,y) && this.isSecretRevealed(x,y)) return {symbol:'✦',color:markerColors['puzzle'],type:'puzzle'};
    if (this.hasObstacle(x,y)) return {symbol:this.isObstacleMainPosition(x,y)?'⌂':'▪',color:markerColors['furniture'],type:'obstacle'};
    return null;
  }
  subject(kind:TacticalSubjectKind,x:number,y:number,marker?:Item) {
    const layers = {entity:this.grid.entities,loot:this.grid.loot,trap:this.grid.traps,puzzle:this.grid.puzzles,obstacle:this.grid.obstacles,marker:this.grid.markers};
    const item = marker ?? this.item(layers[kind],x,y); return {kind,id:item?.id ?? null};
  }
  private stat(entity:Item) { return (entity.statBlockId && this.grid.entityStats[entity.statBlockId]) || (entity.id && this.grid.entityStats[entity.id]) || Object.values(this.grid.entityStats).find(item => item.name === entity.type) || null; }
  getCellTitle(x:number,y:number):string {
    const parts = [`(${x},${y})`]; if (this.shouldHideCell(x,y)) return `${parts[0]} - Hidden by Fog of War`;
    const type = this.terrain(x,y)?.name ?? CELL_TYPE_NAME_MAP[this.cell(x,y)] ?? 'Unknown';
    if (!['Unknown','Floor','Wall'].includes(type)) parts.push(type);
    if(at(this.grid.entrance,x,y)) parts.push('Entrance'); if(at(this.grid.exit,x,y)) parts.push('Exit');
    for (const [layer,label,revealed] of [[this.grid.traps,'Trap',this.isTrapRevealed(x,y)],[this.grid.puzzles,'Secret',this.isSecretRevealed(x,y)]] as const) { const item = this.item(layer,x,y); if(item) { parts.push(`${label}: ${item.type || item.id}`); if(!revealed) parts.push('(Hidden)'); } }
    const entity = this.item(this.grid.entities,x,y); if(entity) { const stat = this.stat(entity); parts.push(`Entity: ${stat?.name || entity.name || entity.type || entity.id}`); const cr = stat?.cr || stat?.challengeRating || entity.challengeRating; if(cr) parts.push(`CR ${cr}`); }
    if(this.isPlayerCharacterAt(x,y)) parts.push('Player Character'); const loot = this.item(this.grid.loot,x,y); if(loot) parts.push(`Loot Container (${loot.id})`);
    const furniture = this.getFurnitureAt(x,y), obstacle = this.item(this.grid.obstacles,x,y); if(furniture) { parts.push(`Furniture: ${furniture.type}`); if(furniture.category) parts.push(`(${furniture.category})`); } else if(obstacle) parts.push(`Obstacle: ${obstacle.type || 'Unknown'}`);
    const marker = this.getMarkersAt(x,y)[0]; if(marker) { parts.push(`Marker: ${marker.type}`); if(marker.label) parts.push(`(${marker.label})`); }
    this.appendLocation(parts,x,y); const terrain = this.terrain(x,y); if(terrain?.name && terrain.name !== 'Stone Floor') parts.push(`Terrain: ${terrain.name}`);
    const quest = this.item(this.p.questMarkers ?? {},x,y); if(quest && this.p.showQuestMarkers !== false) parts.push(`Quest: ${quest.type}`); return parts.join(' - ');
  }
  private appendLocation(parts:string[],x:number,y:number) { const room = this.item(this.grid.rooms,x,y); if(room) parts.push(`Room: ${room.description || room.id}`); const passage = this.item(this.grid.passages,x,y); if(passage) {parts.push(`Passage: ${passage.type}`); if(passage.status === 'hidden') parts.push('(Hidden)');} }
  getCellDetailedInfo(x:number,y:number):string {
    if(this.shouldHideCell(x,y)) return `(${x},${y}) - Hidden by Fog of War`;
    const parts:string[] = [], terrain = this.terrain(x,y), type = terrain?.name ?? CELL_TYPE_NAME_MAP[this.cell(x,y)] ?? 'Unknown';
    if(type !== 'Unknown') parts.push(`Type: ${type}`); if(terrain?.name) {parts.push(`Terrain: ${terrain.name}`); if(terrain.movementCost && terrain.movementCost !== 1) parts.push(`Movement Cost: ${terrain.movementCost}`);}
    const entity = this.item(this.grid.entities,x,y); if(entity) { const stat = this.stat(entity); parts.push(`Entity: ${stat?.name || entity.name || entity.type || entity.id}`); if(entity.initiative != null) parts.push(`Initiative: ${entity.initiative}`); const cr = stat?.cr || stat?.challengeRating || entity.challengeRating, hp = stat?.hp || stat?.hitPoints || entity.hitPoints, ac = stat?.ac || stat?.armorClass; if(cr) parts.push(`CR: ${cr}`); if(hp) parts.push(`HP: ${hp}`); if(ac) parts.push(`AC: ${ac}`); }
    for (const [layer,label,revealed] of [[this.grid.traps,'Trap',this.isTrapRevealed(x,y)],[this.grid.puzzles,'Secret',this.isSecretRevealed(x,y)]] as const) {const item = this.item(layer,x,y); if(item) parts.push(`${label}: ${item.type || item.id} (${revealed?'Revealed':'Hidden'})`);}
    const loot = this.item(this.grid.loot,x,y); if(loot) parts.push(`Loot: ${loot.description || loot.id}`); const furniture = this.getFurnitureAt(x,y), obstacle = this.item(this.grid.obstacles,x,y); if(furniture) parts.push(`Furniture: ${furniture.type} (${furniture.category || 'General'})`); else if(obstacle) parts.push(`Obstacle: ${obstacle.type || 'Unknown'}`);
    this.appendLocation(parts,x,y); return parts.length ? parts.join(' | ') : `Cell (${x},${y})`;
  }
}
const typeSymbols:Record<string,string> = {humanoid:'♙',beast:'⁂',undead:'☠',dragon:'☡',elemental:'✤',construct:'⚉',monstrosity:'☥',fey:'✧',fiend:'♦',celestial:'✡',plant:'⚘',ooze:'∿',giant:'♠',goblinoid:'☹',boss:'♕','Ministry Guard':'♗'};
const typeColors:Record<string,string> = {humanoid:'#556B2F',beast:'#6D4C41',undead:'#37474F',dragon:'#8B0000',elemental:'#1565C0',construct:'#616161',monstrosity:'#4A0E4E',fey:'#2E7D32',fiend:'#B22222',celestial:'#DAA520',plant:'#33691E',ooze:'#558B2F',giant:'#4E342E',goblinoid:'#827717',boss:'#4A0E4E'};
const rating = (entity:Item) => typeof entity.challengeRating === 'string' ? parseFloat(entity.challengeRating) : (entity.challengeRating ?? NaN);
export function entitySymbol(entity:Item):string {
  if(entity.symbol && (entity.symbol.length > 1 || /^[\u2000-\uFFFF]/.test(entity.symbol))) return entity.symbol;
  const npc:Record<string,string> = {N:'☺','$':'⚖','!':'❗','@':'⌖','&':'❤','?':'❓'};
  if(entity.symbol && npc[entity.symbol]) return npc[entity.symbol];
  if(entity.symbol && 'f%bdcrvz wao gmq#.~+/*,\"=-_'.replace(/ /g,'').includes(entity.symbol)) return '⚔';
  if(entity.attitude?.toLowerCase() === 'friendly') return '☺'; if(entity.attitude?.toLowerCase() === 'neutral') return '☉'; if(entity.npcId) return '☺';
  if(rating(entity) >= 10) return '♕'; if(rating(entity) >= 5) return '♘';
  return typeSymbols[entity.creatureType || entity.type || ''] || '⚔';
}
export function entityColor(entity:Item):string {
  if(entity.challengeRating !== undefined) {const cr = rating(entity); return cr >= 9?'#4A0E4E':cr >= 7?'#8B0000':cr >= 5?'#B22222':cr >= 3?'#CC7722':cr >= 1?'#556B2F':'#2E7D32';}
  return typeColors[entity.creatureType || entity.type || ''] || markerColors['entity'];
}
