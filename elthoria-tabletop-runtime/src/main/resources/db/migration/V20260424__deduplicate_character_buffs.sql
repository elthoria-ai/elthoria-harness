-- Remove duplicate character_buff rows, keeping only the one with the lowest ID for each (character_id, buff_id) pair.
-- Uses a temporary table approach for H2 compatibility (avoids self-referencing subquery issues).
CREATE TABLE IF NOT EXISTS character_buffs_keep AS
    SELECT MIN(id) AS id FROM character_buffs GROUP BY character_id, buff_id;

DELETE FROM character_buffs
WHERE id NOT IN (SELECT id FROM character_buffs_keep);

DROP TABLE character_buffs_keep;

-- Add unique constraint to prevent future duplicates
ALTER TABLE character_buffs ADD CONSTRAINT uk_character_buff UNIQUE (character_id, buff_id);
