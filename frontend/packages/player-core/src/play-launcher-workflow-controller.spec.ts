import { of, Subject, throwError } from 'rxjs';

import {
  PLAY_LAUNCH_TARGET_SCHEMA_VERSION,
  parsePlayLauncherGameId,
  PlayLauncherEffect,
  PlayLaunchTarget
} from './play-launcher.model';
import { PlayLauncherWorkflowController } from './play-launcher-workflow-controller';
import { PlayWorldResolverPort } from './play-world-resolver.port';

describe('PlayLauncherWorkflowController', () => {
  const target = (gameId = 7, simulationId = 41): PlayLaunchTarget => ({
    schemaVersion: PLAY_LAUNCH_TARGET_SCHEMA_VERSION,
    gameId,
    simulationId,
    name: `World ${simulationId}`,
    simulationStatus: 'RUNNING'
  });

  function setup() {
    const resolver = jasmine.createSpyObj<PlayWorldResolverPort>(
      'resolver',
      ['findPrimary']
    );
    const workflow = new PlayLauncherWorkflowController(resolver);
    const effects: PlayLauncherEffect[] = [];
    const effectSubscription = workflow.effects$.subscribe(effect => effects.push(effect));
    return {
      resolver,
      workflow,
      effects,
      destroy: () => {
        effectSubscription.unsubscribe();
        workflow.destroy();
      }
    };
  }

  it('parses only positive safe route ids', () => {
    expect(parsePlayLauncherGameId('7')).toBe(7);
    expect(parsePlayLauncherGameId(' 7 ')).toBe(7);
    expect(parsePlayLauncherGameId(null)).toBeNull();
    expect(parsePlayLauncherGameId('')).toBeNull();
    expect(parsePlayLauncherGameId('0')).toBeNull();
    expect(parsePlayLauncherGameId('2.5')).toBeNull();
    expect(parsePlayLauncherGameId('1e2')).toBeNull();
    expect(parsePlayLauncherGameId('0x10')).toBeNull();
    expect(parsePlayLauncherGameId('not-a-number')).toBeNull();
  });

  it('resolves a campaign and emits a typed open-world effect', () => {
    const context = setup();
    context.resolver.findPrimary.and.returnValue(of(target()));

    expect(context.workflow.bindGame(7)).toBeTrue();

    expect(context.resolver.findPrimary).toHaveBeenCalledOnceWith(7);
    expect(context.effects).toEqual([{ kind: 'open-world', target: target() }]);
    let status = '';
    context.workflow.state$.subscribe(state => status = state.status).unsubscribe();
    expect(status).toBe('ready');
    context.destroy();
  });

  it('represents a campaign without a playable world as not found and retries', () => {
    const context = setup();
    context.resolver.findPrimary.and.returnValues(of(null), of(target()));
    let latest: string | undefined;
    const stateSubscription = context.workflow.state$.subscribe(state => latest = state.status);

    context.workflow.bindGame(7);

    expect(latest).toBe('not-found');
    expect(context.effects).toEqual([]);
    expect(context.workflow.retry()).toBeTrue();
    expect(context.effects).toEqual([{ kind: 'open-world', target: target() }]);
    stateSubscription.unsubscribe();
    context.destroy();
  });

  it('does not duplicate an in-flight request for the same campaign', () => {
    const context = setup();
    const response = new Subject<PlayLaunchTarget | null>();
    context.resolver.findPrimary.and.returnValue(response.asObservable());

    expect(context.workflow.bindGame(7)).toBeTrue();
    expect(context.workflow.bindGame(7)).toBeFalse();

    expect(context.resolver.findPrimary).toHaveBeenCalledTimes(1);
    context.destroy();
  });

  it('rejects invalid campaign ids without contacting the resolver', () => {
    const context = setup();
    let error = '';
    const stateSubscription = context.workflow.state$.subscribe(
      state => error = state.error || ''
    );

    context.workflow.bindGame(null);

    expect(context.resolver.findPrimary).not.toHaveBeenCalled();
    expect(error).toBe('That campaign could not be identified.');
    stateSubscription.unsubscribe();
    context.destroy();
  });

  it('cancels stale resolution when the route campaign changes', () => {
    const context = setup();
    const first = new Subject<PlayLaunchTarget | null>();
    context.resolver.findPrimary.and.returnValues(
      first.asObservable(),
      of(target(8, 82))
    );

    context.workflow.bindGame(7);
    context.workflow.bindGame(8);
    first.next(target(7, 71));

    expect(context.effects).toEqual([
      { kind: 'open-world', target: target(8, 82) }
    ]);
    context.destroy();
  });

  it('exposes request errors and can retry the current campaign', () => {
    const context = setup();
    context.resolver.findPrimary.and.returnValues(
      throwError(() => new Error('World service unavailable')),
      of(target())
    );
    let error = '';
    const stateSubscription = context.workflow.state$.subscribe(
      state => error = state.error || ''
    );

    context.workflow.bindGame(7);
    expect(error).toBe('World service unavailable');

    expect(context.workflow.retry()).toBeTrue();
    expect(context.effects.length).toBe(1);
    expect(context.resolver.findPrimary).toHaveBeenCalledTimes(2);
    stateSubscription.unsubscribe();
    context.destroy();
  });

  it('does not open a target returned for another campaign', () => {
    const context = setup();
    context.resolver.findPrimary.and.returnValue(of(target(8, 82)));
    let error = '';
    const stateSubscription = context.workflow.state$.subscribe(
      state => error = state.error || ''
    );

    context.workflow.bindGame(7);

    expect(context.effects).toEqual([]);
    expect(error).toBe('The primary world response did not match this campaign.');
    stateSubscription.unsubscribe();
    context.destroy();
  });

  it('reports only a navigation failure for the current launch target', () => {
    const context = setup();
    context.resolver.findPrimary.and.returnValues(
      of(target()),
      of(target(8, 82))
    );
    context.workflow.bindGame(7);
    const staleEffect = context.effects[0];
    context.workflow.bindGame(8);

    expect(context.workflow.reportNavigationFailure(staleEffect)).toBeFalse();
    expect(context.workflow.reportNavigationFailure(context.effects[1])).toBeTrue();

    let error = '';
    context.workflow.state$.subscribe(state => error = state.error || '').unsubscribe();
    expect(error).toBe('The playable world could not be opened.');
    context.destroy();
  });

  it('stops requests and effects after destruction', () => {
    const context = setup();
    const response = new Subject<PlayLaunchTarget | null>();
    context.resolver.findPrimary.and.returnValue(response.asObservable());
    context.workflow.bindGame(7);

    context.workflow.destroy();
    response.next(target());

    expect(context.effects).toEqual([]);
    expect(context.workflow.retry()).toBeFalse();
    context.destroy();
  });
});
