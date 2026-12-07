-- Manual/versioned equivalent of RaceMovementSchemaBridge for existing H2 databases.
-- Unknown legacy policies remain null; names, special abilities and speed imply no policy.
-- Explicit policies are stored as UNREVIEWED, STANDARD or IGNORE_ARMOR_AND_LOAD_REDUCTION.
ALTER TABLE race ADD COLUMN IF NOT EXISTS armor_load_movement_policy VARCHAR(40);
