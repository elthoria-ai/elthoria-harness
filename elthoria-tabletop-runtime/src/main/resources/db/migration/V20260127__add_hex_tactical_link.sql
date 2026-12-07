-- Migration: Add tactical grid link fields to hex_location table
-- Purpose: Enable linking hex map locations to tactical grids for exploration flow

-- Add linked grid reference
ALTER TABLE hex_location ADD COLUMN IF NOT EXISTS linked_grid_id BIGINT;

-- Add point of interest type
ALTER TABLE hex_location ADD COLUMN IF NOT EXISTS poi_type VARCHAR(50);

-- Add exploration state fields
ALTER TABLE hex_location ADD COLUMN IF NOT EXISTS explored BOOLEAN DEFAULT FALSE;
ALTER TABLE hex_location ADD COLUMN IF NOT EXISTS exploration_progress INTEGER DEFAULT 0;

-- Add environment context fields
ALTER TABLE hex_location ADD COLUMN IF NOT EXISTS terrain_type VARCHAR(50);
ALTER TABLE hex_location ADD COLUMN IF NOT EXISTS climate VARCHAR(50);
ALTER TABLE hex_location ADD COLUMN IF NOT EXISTS danger_level INTEGER;

-- Add exploration state JSON storage
ALTER TABLE hex_location ADD COLUMN IF NOT EXISTS exploration_state CLOB;

-- Create index for faster grid lookups
CREATE INDEX IF NOT EXISTS idx_hex_location_linked_grid ON hex_location(linked_grid_id);

-- Create index for terrain-based queries
CREATE INDEX IF NOT EXISTS idx_hex_location_terrain ON hex_location(terrain_type);
