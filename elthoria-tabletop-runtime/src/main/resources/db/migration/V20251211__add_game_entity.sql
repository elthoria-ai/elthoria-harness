-- Migration: Add Game entity for multi-game support
-- This migration creates the Game table and adds game_id foreign keys to all related entities

-- Create the Game table
CREATE TABLE IF NOT EXISTS game (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description VARCHAR(2000),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_played_at TIMESTAMP,
    image_url VARCHAR(500),
    game_system VARCHAR(100)
);

-- Create a default game for existing data
INSERT INTO game (name, description, game_system, created_at)
SELECT 'Default Game', 'Auto-migrated game containing existing data', 'Pathfinder 1e', CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM game WHERE name = 'Default Game');

-- Get the default game ID (will be 1 for new databases)
-- Note: In H2, we can use a variable or subquery

-- Add game_id column to characters table
ALTER TABLE characters ADD COLUMN IF NOT EXISTS game_id BIGINT;
ALTER TABLE characters ADD CONSTRAINT IF NOT EXISTS fk_character_game FOREIGN KEY (game_id) REFERENCES game(id);
UPDATE characters SET game_id = (SELECT id FROM game WHERE name = 'Default Game' LIMIT 1) WHERE game_id IS NULL;

-- Add game_id column to act table
ALTER TABLE act ADD COLUMN IF NOT EXISTS game_id BIGINT;
ALTER TABLE act ADD CONSTRAINT IF NOT EXISTS fk_act_game FOREIGN KEY (game_id) REFERENCES game(id);
UPDATE act SET game_id = (SELECT id FROM game WHERE name = 'Default Game' LIMIT 1) WHERE game_id IS NULL;

-- Add game_id column to race table
ALTER TABLE race ADD COLUMN IF NOT EXISTS game_id BIGINT;
ALTER TABLE race ADD CONSTRAINT IF NOT EXISTS fk_race_game FOREIGN KEY (game_id) REFERENCES game(id);
UPDATE race SET game_id = (SELECT id FROM game WHERE name = 'Default Game' LIMIT 1) WHERE game_id IS NULL;

-- Add game_id column to rpg_class table
ALTER TABLE rpg_class ADD COLUMN IF NOT EXISTS game_id BIGINT;
ALTER TABLE rpg_class ADD CONSTRAINT IF NOT EXISTS fk_rpg_class_game FOREIGN KEY (game_id) REFERENCES game(id);
UPDATE rpg_class SET game_id = (SELECT id FROM game WHERE name = 'Default Game' LIMIT 1) WHERE game_id IS NULL;

-- Add game_id column to spells table
ALTER TABLE spells ADD COLUMN IF NOT EXISTS game_id BIGINT;
ALTER TABLE spells ADD CONSTRAINT IF NOT EXISTS fk_spell_game FOREIGN KEY (game_id) REFERENCES game(id);
UPDATE spells SET game_id = (SELECT id FROM game WHERE name = 'Default Game' LIMIT 1) WHERE game_id IS NULL;

-- Add game_id column to feats table
ALTER TABLE feats ADD COLUMN IF NOT EXISTS game_id BIGINT;
ALTER TABLE feats ADD CONSTRAINT IF NOT EXISTS fk_feat_game FOREIGN KEY (game_id) REFERENCES game(id);
UPDATE feats SET game_id = (SELECT id FROM game WHERE name = 'Default Game' LIMIT 1) WHERE game_id IS NULL;

-- Add game_id column to item table
ALTER TABLE item ADD COLUMN IF NOT EXISTS game_id BIGINT;
ALTER TABLE item ADD CONSTRAINT IF NOT EXISTS fk_item_game FOREIGN KEY (game_id) REFERENCES game(id);
UPDATE item SET game_id = (SELECT id FROM game WHERE name = 'Default Game' LIMIT 1) WHERE game_id IS NULL;

-- Add game_id column to buffs table
ALTER TABLE buffs ADD COLUMN IF NOT EXISTS game_id BIGINT;
ALTER TABLE buffs ADD CONSTRAINT IF NOT EXISTS fk_buff_game FOREIGN KEY (game_id) REFERENCES game(id);
UPDATE buffs SET game_id = (SELECT id FROM game WHERE name = 'Default Game' LIMIT 1) WHERE game_id IS NULL;

-- Add game_id column to notes table
ALTER TABLE notes ADD COLUMN IF NOT EXISTS game_id BIGINT;
ALTER TABLE notes ADD CONSTRAINT IF NOT EXISTS fk_note_game FOREIGN KEY (game_id) REFERENCES game(id);
UPDATE notes SET game_id = (SELECT id FROM game WHERE name = 'Default Game' LIMIT 1) WHERE game_id IS NULL;

-- Add game_id column to saved_grids table
ALTER TABLE saved_grids ADD COLUMN IF NOT EXISTS game_id BIGINT;
ALTER TABLE saved_grids ADD CONSTRAINT IF NOT EXISTS fk_saved_grid_game FOREIGN KEY (game_id) REFERENCES game(id);
UPDATE saved_grids SET game_id = (SELECT id FROM game WHERE name = 'Default Game' LIMIT 1) WHERE game_id IS NULL;

-- Add game_id column to saved_maps table
ALTER TABLE saved_maps ADD COLUMN IF NOT EXISTS game_id BIGINT;
ALTER TABLE saved_maps ADD CONSTRAINT IF NOT EXISTS fk_saved_map_game FOREIGN KEY (game_id) REFERENCES game(id);
UPDATE saved_maps SET game_id = (SELECT id FROM game WHERE name = 'Default Game' LIMIT 1) WHERE game_id IS NULL;

-- Add game_id column to chat_sessions table
ALTER TABLE chat_sessions ADD COLUMN IF NOT EXISTS game_id BIGINT;
ALTER TABLE chat_sessions ADD CONSTRAINT IF NOT EXISTS fk_chat_session_game FOREIGN KEY (game_id) REFERENCES game(id);
UPDATE chat_sessions SET game_id = (SELECT id FROM game WHERE name = 'Default Game' LIMIT 1) WHERE game_id IS NULL;

-- Create indexes for faster game-based queries
CREATE INDEX IF NOT EXISTS idx_character_game ON characters(game_id);
CREATE INDEX IF NOT EXISTS idx_act_game ON act(game_id);
CREATE INDEX IF NOT EXISTS idx_race_game ON race(game_id);
CREATE INDEX IF NOT EXISTS idx_rpg_class_game ON rpg_class(game_id);
CREATE INDEX IF NOT EXISTS idx_spell_game ON spells(game_id);
CREATE INDEX IF NOT EXISTS idx_feat_game ON feats(game_id);
CREATE INDEX IF NOT EXISTS idx_item_game ON item(game_id);
CREATE INDEX IF NOT EXISTS idx_buff_game ON buffs(game_id);
CREATE INDEX IF NOT EXISTS idx_note_game ON notes(game_id);
CREATE INDEX IF NOT EXISTS idx_saved_grid_game ON saved_grids(game_id);
CREATE INDEX IF NOT EXISTS idx_saved_map_game ON saved_maps(game_id);
CREATE INDEX IF NOT EXISTS idx_chat_session_game ON chat_sessions(game_id);
