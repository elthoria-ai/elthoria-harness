import { HexBoardHttpClient, HexBoardSession, type HexBoardSnapshot, type HexBoardTransport } from '@elthoria/hex-board';

export interface HexBoardHostView {
  snapshot: HexBoardSnapshot | null;
}

/** A zero-Angular host. The view receives server-confirmed snapshots, never speculative edits. */
export class HexBoardHost {
  private readonly session: HexBoardSession;

  constructor(
    baseUrl: string,
    transport: HexBoardTransport,
    view: HexBoardHostView,
    onSnapshot: (snapshot: HexBoardSnapshot | null) => void = () => {}
  ) {
    this.session = new HexBoardSession(new HexBoardHttpClient(baseUrl, transport), snapshot => {
      view.snapshot = snapshot;
      onSnapshot(snapshot);
    });
  }

  open(mapId: number, campaignId: number): Promise<void> {
    return this.session.open(mapId, campaignId);
  }

  refresh(): Promise<void> {
    return this.session.refresh();
  }

  setTerrain(coordinate: string, terrain: string, commandId: string): Promise<void> {
    return this.session.setTerrain(coordinate, terrain, commandId);
  }

  dispose(): void {
    this.session.dispose();
  }
}
