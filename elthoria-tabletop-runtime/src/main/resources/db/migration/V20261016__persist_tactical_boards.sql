-- grid_data is the only canonical tactical state. No ownership is inferred for old saves.
ALTER TABLE saved_grids ADD COLUMN IF NOT EXISTS board_version BIGINT DEFAULT 0 NOT NULL;
ALTER TABLE saved_grids ADD COLUMN IF NOT EXISTS tactical_managed BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE saved_grids ADD COLUMN IF NOT EXISTS board_command_receipts TEXT;
