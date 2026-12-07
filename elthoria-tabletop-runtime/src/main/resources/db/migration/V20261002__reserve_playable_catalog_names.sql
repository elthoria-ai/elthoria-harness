-- H2 is the application's configured persistence backend. Reserve ONLY the exact
-- create-only player-safe Pathfinder 1e playable catalog namespace, for all writers.
-- No global uniqueness, destructive deduplication, renaming or receipt fabrication.
-- Existing qualified duplicates must be reviewed manually: this DDL must fail,
-- not silently choose an owner. The generated expression backfills existing rows
-- and is recomputed on every INSERT/UPDATE (including SQL outside JPA).
ALTER TABLE table_rollers ADD COLUMN IF NOT EXISTS managed_catalog_name VARCHAR(255)
    GENERATED ALWAYS AS (
        CASE WHEN REGEXP_LIKE(name, ' \[Pathfinder 1e; [0-9a-f]{64}\]$')
            THEN name ELSE NULL END
    ) CONSTRAINT uk_table_rollers_managed_catalog_name UNIQUE;

-- Also refuse an incomplete earlier/manual schema with the column but no index.
ALTER TABLE table_rollers ADD CONSTRAINT IF NOT EXISTS uk_table_rollers_managed_catalog_name
    UNIQUE (managed_catalog_name);
