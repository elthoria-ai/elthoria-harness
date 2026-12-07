-- Add icon fields to buffs table
ALTER TABLE buffs 
ADD COLUMN icon VARCHAR(255),
ADD COLUMN icon_path VARCHAR(255);

-- Add icon fields to feats table
ALTER TABLE feats
ADD COLUMN icon VARCHAR(255),
ADD COLUMN icon_path VARCHAR(255);

-- Add icon fields to class_features table
ALTER TABLE class_features
ADD COLUMN icon VARCHAR(255),
ADD COLUMN icon_path VARCHAR(255);

-- Create a directory structure for static icon storage
-- Note: This comment is for documentation - actual directory creation would be done through application code or manually

-- Example initial data for common buffs with custom icons
UPDATE buffs SET icon = 'shield' WHERE name = 'Shield of Faith';
UPDATE buffs SET icon = 'healing' WHERE name = 'Cure Wounds';
UPDATE buffs SET icon = 'visibility' WHERE name = 'See Invisibility';
UPDATE buffs SET icon = 'bolt' WHERE name = 'Lightning Bolt';
UPDATE buffs SET icon = 'local_fire_department' WHERE name = 'Fireball';

-- Example of setting custom path-based icons for feats
UPDATE feats SET icon_path = '/assets/icons/feats/power-attack.svg' WHERE name = 'Power Attack';
UPDATE feats SET icon_path = '/assets/icons/feats/dodge.svg' WHERE name = 'Dodge';

-- Example for class features
UPDATE class_features SET icon = 'fitness_center' WHERE name = 'Rage';
UPDATE class_features SET icon = 'pets' WHERE name = 'Wild Shape';
UPDATE class_features SET icon_path = '/assets/icons/class-features/sneak-attack.svg' WHERE name = 'Sneak Attack';
