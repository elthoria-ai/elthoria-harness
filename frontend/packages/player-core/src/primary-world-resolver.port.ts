import { Observable } from 'rxjs';

import { PlayLaunchTarget } from './play-launcher.model';

/**
 * Resolves the minimal playable-world reference for a campaign.
 *
 * The versioned target is intentionally shared by launchers, commands, and
 * external player hosts instead of exposing the aggregate world model.
 */
export interface PrimaryWorldResolverPort {
  findPrimary(gameId: number): Observable<PlayLaunchTarget | null>;
}
