-- Add timeout configuration columns to agent_providers table
-- These allow configurable timeouts for AI GM agent interactions

ALTER TABLE agent_providers ADD COLUMN IF NOT EXISTS process_timeout_ms BIGINT DEFAULT 600000;
ALTER TABLE agent_providers ADD COLUMN IF NOT EXISTS sse_timeout_ms BIGINT DEFAULT 300000;
ALTER TABLE agent_providers ADD COLUMN IF NOT EXISTS response_timeout_ms BIGINT DEFAULT 300000;

-- Update existing records with default values
UPDATE agent_providers SET process_timeout_ms = 600000 WHERE process_timeout_ms IS NULL;
UPDATE agent_providers SET sse_timeout_ms = 300000 WHERE sse_timeout_ms IS NULL;
UPDATE agent_providers SET response_timeout_ms = 300000 WHERE response_timeout_ms IS NULL;
