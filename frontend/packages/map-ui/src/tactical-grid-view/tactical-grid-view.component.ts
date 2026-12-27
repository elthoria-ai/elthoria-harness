import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, ChangeDetectorRef, Component, ElementRef, EventEmitter, Input, OnDestroy, Output } from '@angular/core';
import { TacticalGridController, type Position, type TacticalGridIntent, type TacticalSubject } from '@elthoria/tactical-grid';
import {
  TacticalPresentationModel,
  createTacticalRenderState,
  type TacticalDisplayItem,
  type TacticalGridRenderState
} from '@elthoria/tactical-grid-view';

@Component({ selector:'elthoria-tactical-grid-view', standalone:true, imports:[CommonModule],
  templateUrl:'./tactical-grid-view.component.html', styleUrls:['./_board.scss'], changeDetection:ChangeDetectionStrategy.OnPush })
export class TacticalGridViewComponent implements OnDestroy {
  @Output() readonly tacticalIntent = new EventEmitter<TacticalGridIntent>();
  @Output() readonly tacticalInteractionError = new EventEmitter<string>();
  model: TacticalPresentationModel | null = null;
  error = '';
  private readonly controller = new TacticalGridController();
  private destroyed = false;
  private cleanup: Array<() => void> = [];
  private timer: ReturnType<typeof setTimeout> | null = null;
  private from: Position | null = null;
  private dropPosition: Position | null = null;
  private suppressClickUntil = 0;
  private timerCleanup: Array<() => void> = [];
  private focus = new Set<string>();
  constructor(private readonly host: ElementRef<HTMLElement>, private readonly cdr: ChangeDetectorRef) {}
  @Input() set state(value:TacticalGridRenderState|null) {
    this.cancelDrag(); this.cancelTimer(); this.focus.clear(); this.suppressClickUntil = 0; this.model = null;
    this.controller.setContext(null); this.error = '';
    if (!value || this.destroyed) return;
    try {
      if(value.schemaVersion !== 'elthoria.tactical-render.v1') throw new TypeError('Invalid tactical render schema');
      const state = createTacticalRenderState({grid:value.grid,revision:value.context.revision,layout:value.context.layout,mode:value.mode,cellSize:value.cellSize,presentation:value.presentation});
      if(value.context.gridId !== state.grid.id || value.context.width !== state.grid.width || value.context.height !== state.grid.height) throw new TypeError('Mismatched tactical render context');
      this.model = new TacticalPresentationModel(state); this.controller.setContext(state.context);
    } catch(error) {this.error = error instanceof Error?error.message:'Invalid tactical render state'; this.tacticalInteractionError.emit(this.error);}
  }
  get state():TacticalGridRenderState|null { return this.model?.state ?? null; }
  private valid(x:number,y:number):boolean {
    const v = this.model; return !!v && Number.isSafeInteger(x) && Number.isSafeInteger(y) && x >= 0 && y >= 0 && x < v.grid.width && y < v.grid.height && v.isCellVisible(x,y);
  }
  onCellClick(x:number,y:number):void {
    if(this.destroyed || !this.valid(x,y)) return;
    if(Date.now() < this.suppressClickUntil) {this.suppressClickUntil = 0; return;}
    const intent = this.controller.request({type:this.state?.mode === 'controlled' && this.model!.isAccessPoint(x,y)?'explore':'select',position:{x,y}});
    if(intent) this.tacticalIntent.emit(intent);
  }
  isDraggingMarker(x:number,y:number) { return this.from?.x === x && this.from?.y === y; }
  isMarkerHighlighted(marker:TacticalDisplayItem) { return !!marker.id && (this.focus.size ? this.focus.has(marker.id) : this.model!.isMarkerHighlighted(marker)); }
  get hasHighlights() { return this.focus.size > 0 || !!this.model?.highlighted.size; }
  shouldShowMarker(marker:TacticalDisplayItem) { return !this.model?.p.showOnlyHighlighted || !this.hasHighlights || this.isMarkerHighlighted(marker); }
  onMarkerRightClick(event:Event,marker:TacticalDisplayItem):void {
    event.preventDefault(); event.stopPropagation(); if(!marker.id) return;
    this.focus.has(marker.id)?this.focus.delete(marker.id):this.focus.add(marker.id); this.cdr.markForCheck();
  }
  onMarkerTouchStart(event:TouchEvent,marker:TacticalDisplayItem):void {
    event.stopPropagation(); this.cancelTimer();
    const doc = this.host.nativeElement.ownerDocument;
    const cancel = () => {this.cancelTimer();this.cancelDrag();};
    doc.addEventListener('visibilitychange',cancel); this.timerCleanup.push(() => doc.removeEventListener('visibilitychange',cancel));
    if(doc.defaultView) {doc.defaultView.addEventListener('blur',cancel);this.timerCleanup.push(() => doc.defaultView?.removeEventListener('blur',cancel));}
    this.timer = setTimeout(() => {this.cancelTimer(); if(!this.destroyed) {this.onMarkerRightClick(event,marker); this.cdr.detectChanges();}},500);
  }
  onMarkerTouchEnd():void { this.cancelTimer(); }
  private cancelTimer():void { if(this.timer !== null) clearTimeout(this.timer); this.timer = null; this.timerCleanup.splice(0).forEach(remove => remove()); }
  onMarkerMouseDown(event:MouseEvent,x:number,y:number,marker:TacticalDisplayItem):void {
    if(event.button !== 0) return;
    event.stopPropagation();
    // Exact clicked marker identity, not whichever sorted marker happens to be first.
    if(!this.model?.getMarkersAt(x,y).includes(marker) || !this.shouldShowMarker(marker)) return;
    this.begin(event,{kind:'marker',id:marker.id ?? null},x,y);
  }
  onContentMarkerMouseDown(event:MouseEvent,x:number,y:number):void {
    if(event.button !== 0) return;
    event.stopPropagation(); const content = this.model?.getContentAsMarker(x,y); if(content) this.begin(event,this.model!.subject(content.type,x,y),x,y);
  }
  private begin(event:MouseEvent,subject:TacticalSubject,x:number,y:number):void {
    this.cancelDrag(); if(this.destroyed || this.model?.isMobile || this.state?.mode !== 'controlled' || !this.valid(x,y) || this.model?.cell(x,y) === '#') return;
    event.preventDefault();
    try {
      if(!this.controller.beginDrag(subject,{x,y})) return;
      this.from = {x,y}; const doc = this.host.nativeElement.ownerDocument;
      const listen = (target:EventTarget,type:string,fn:EventListener) => { target.addEventListener(type,fn); this.cleanup.push(() => target.removeEventListener(type,fn)); };
      listen(doc,'mousemove',((e:MouseEvent) => {this.dropPosition = this.hit(e.clientX,e.clientY); this.cdr.detectChanges();}) as EventListener);
      listen(doc,'mouseup',((e:MouseEvent) => {const p = this.hit(e.clientX,e.clientY); try {if(p && this.preview(p.x,p.y)) {const intent = this.controller.drop(p); if(intent) {this.suppressClickUntil = Date.now() + 50; this.tacticalIntent.emit(intent);}}} finally {this.cancelDrag(); if(!this.destroyed) this.cdr.detectChanges();}}) as EventListener);
      listen(doc,'keydown',((e:KeyboardEvent) => {if(e.key === 'Escape') {this.cancelDrag();this.cdr.detectChanges();}}) as EventListener);
      listen(doc,'visibilitychange',(() => {this.cancelDrag();this.cancelTimer();this.cdr.detectChanges();}) as EventListener);
      if(doc.defaultView) listen(doc.defaultView,'blur',(() => {this.cancelDrag();this.cancelTimer();this.cdr.detectChanges();}) as EventListener);
    } catch(error) {this.cancelDrag();this.tacticalInteractionError.emit(error instanceof Error?error.message:'Invalid drag source');}
  }
  private hit(x:number,y:number):Position|null {
    const root = this.host.nativeElement, doc = root.ownerDocument;
    const node = doc.elementFromPoint(x,y)?.closest<HTMLElement>('.grid-cell[data-x][data-y]');
    if(!node || !root.contains(node)) return null;
    const position = {x:Number(node.dataset['x']),y:Number(node.dataset['y'])}; return this.valid(position.x,position.y)?position:null;
  }
  private preview(x:number,y:number):TacticalGridIntent|null {
    if(this.state?.mode !== 'controlled' || !this.valid(x,y) || this.model?.cell(x,y) === '#') return null;
    try {return this.controller.previewDrop({x,y});} catch {return null;}
  }
  isValidMarkerDropZone(x:number,y:number) { return this.dropPosition?.x === x && this.dropPosition?.y === y && !!this.preview(x,y); }
  isInvalidMarkerDropZone(x:number,y:number) { return !!this.from && this.dropPosition?.x === x && this.dropPosition?.y === y && !this.preview(x,y); }
  cancelDrag():void {this.controller.cancelDrag(); this.from = null; this.dropPosition = null; this.cleanup.splice(0).forEach(remove => remove());}
  ngOnDestroy():void {this.destroyed = true;this.cancelDrag();this.cancelTimer();this.controller.setContext(null);this.model = null;}
}
