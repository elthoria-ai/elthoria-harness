-- First, remove any duplicate feat names by keeping only one instance
WITH duplicates AS (
    SELECT name, MIN(id) as min_id
    FROM feats
    GROUP BY name
    HAVING COUNT(*) > 1
)
DELETE FROM feats
WHERE id IN (
    SELECT f.id
    FROM feats f
    JOIN duplicates d ON f.name = d.name
    WHERE f.id > d.min_id
);

-- Then add the unique constraint
ALTER TABLE feats ADD CONSTRAINT uk_feat_name UNIQUE (name);