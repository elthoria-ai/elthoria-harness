-- Existing map_data remains the only board state. Receipts contain request hashes only.
-- A non-null version also protects updates made through legacy JPA map writers.
ALTER TABLE hex_campaign_map ADD COLUMN IF NOT EXISTS board_version BIGINT DEFAULT 0 NOT NULL;
ALTER TABLE hex_campaign_map ADD COLUMN IF NOT EXISTS board_command_receipts TEXT;
