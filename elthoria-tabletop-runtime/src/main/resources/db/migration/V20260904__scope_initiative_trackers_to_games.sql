-- Campaign ownership for initiative trackers.
-- Null ownership is retained for ambiguous/NPC-only legacy rows; campaign-scoped
-- APIs intentionally ignore those rows instead of guessing an owner.
-- Manual/versioned equivalent of InitiativeTrackerSchemaBridge.
-- Existing rows stay null-owned and session-only; ownership is never guessed from
-- legacy entry data because that could expose a private browser tracker.
ALTER TABLE initiative_tracker ADD COLUMN IF NOT EXISTS game_id BIGINT;

CREATE INDEX IF NOT EXISTS idx_initiative_tracker_game_active
    ON initiative_tracker(game_id, is_active, updated_at, id);

ALTER TABLE initiative_tracker
    ADD CONSTRAINT IF NOT EXISTS fk_initiative_tracker_game
    FOREIGN KEY (game_id) REFERENCES game(id) ON DELETE CASCADE;
