-- Migration to add buff_type column to buffs table for debuff/condition support
-- This column categorizes buffs as BUFF, DEBUFF, CONDITION, CURSE, DISEASE, POISON, etc.

-- Add the buff_type column if it doesn't exist
ALTER TABLE buffs ADD COLUMN IF NOT EXISTS buff_type VARCHAR(50) DEFAULT 'UNSPECIFIED';

-- Update any existing buffs that have negative effects to be marked as DEBUFF
-- This is a best-effort migration - buffs with penalty values are likely debuffs
UPDATE buffs b SET buff_type = 'DEBUFF'
WHERE buff_type = 'UNSPECIFIED'
AND EXISTS (
    SELECT 1 FROM unified_bonus ub
    WHERE ub.buff_id = b.id
    AND (ub.penalty IS NOT NULL AND ub.penalty != 0)
);

-- Create index for efficient filtering by buff type
CREATE INDEX IF NOT EXISTS idx_buffs_buff_type ON buffs(buff_type);

-- Create index for game + buff_type queries
CREATE INDEX IF NOT EXISTS idx_buffs_game_buff_type ON buffs(game_id, buff_type);
