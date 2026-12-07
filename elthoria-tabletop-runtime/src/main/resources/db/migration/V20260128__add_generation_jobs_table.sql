-- Migration to add generation_jobs table for persisting AI encounter generation jobs

CREATE TABLE IF NOT EXISTS generation_jobs (
    id VARCHAR(36) PRIMARY KEY,
    name VARCHAR(255),
    status VARCHAR(20) NOT NULL,
    progress_percentage INT DEFAULT 0,
    current_stage VARCHAR(50),
    current_stage_description VARCHAR(255),

    -- Environment context
    terrain_type VARCHAR(50),
    climate VARCHAR(50),
    poi_name VARCHAR(255),
    danger_level INT DEFAULT 1,

    -- Party info
    party_size INT DEFAULT 0,
    average_level INT DEFAULT 1,

    -- Preferences
    difficulty VARCHAR(20),
    encounter_type VARCHAR(20),

    -- Generation mode
    generation_mode VARCHAR(30),

    -- Timing
    created_at TIMESTAMP,
    started_at TIMESTAMP,
    completed_at TIMESTAMP,

    -- Results (stored as TEXT for large content)
    result_json TEXT,
    antlr_text TEXT,
    error_message TEXT,

    -- Progress stages (stored as JSON string)
    stages_json TEXT,

    -- Chat messages (stored as JSON string)
    chat_messages_json TEXT,

    -- Streaming content
    streaming_content TEXT
);

-- Index on status for querying active jobs
CREATE INDEX IF NOT EXISTS idx_generation_jobs_status ON generation_jobs(status);

-- Index on created_at for ordering
CREATE INDEX IF NOT EXISTS idx_generation_jobs_created_at ON generation_jobs(created_at DESC);

-- Index on completed_at for history queries
CREATE INDEX IF NOT EXISTS idx_generation_jobs_completed_at ON generation_jobs(completed_at DESC);
