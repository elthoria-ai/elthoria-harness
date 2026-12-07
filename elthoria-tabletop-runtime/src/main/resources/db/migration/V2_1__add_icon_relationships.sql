-- Add icon relationships to buffs
ALTER TABLE buffs 
ADD COLUMN icon_id BIGINT,
ADD CONSTRAINT fk_buff_icon FOREIGN KEY (icon_id) REFERENCES custom_icons(id) ON DELETE SET NULL;

-- Add icon relationships to feats
ALTER TABLE feats 
ADD COLUMN icon_id BIGINT,
ADD CONSTRAINT fk_feat_icon FOREIGN KEY (icon_id) REFERENCES custom_icons(id) ON DELETE SET NULL;

-- Add icon relationships to class_features
ALTER TABLE class_features 
ADD COLUMN icon_id BIGINT,
ADD CONSTRAINT fk_class_feature_icon FOREIGN KEY (icon_id) REFERENCES custom_icons(id) ON DELETE SET NULL;

-- Create indexes for better performance
CREATE INDEX idx_buff_icon ON buffs(icon_id);
CREATE INDEX idx_feat_icon ON feats(icon_id);
CREATE INDEX idx_class_feature_icon ON class_features(icon_id);

-- Example mappings between icons and features (to be adjusted based on actual data)
-- These are just placeholders and should be updated based on your actual data
UPDATE buffs SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Shield of Faith' LIMIT 1) WHERE LOWER(name) = 'shield of faith';
UPDATE buffs SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Mage Armor' LIMIT 1) WHERE LOWER(name) = 'mage armor';
UPDATE buffs SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Invisibility' LIMIT 1) WHERE LOWER(name) = 'invisibility';
UPDATE buffs SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Haste' LIMIT 1) WHERE LOWER(name) = 'haste';
UPDATE buffs SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Protection from Evil' LIMIT 1) WHERE LOWER(name) = 'protection from evil';

UPDATE feats SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Power Attack' LIMIT 1) WHERE LOWER(name) = 'power attack';
UPDATE feats SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Dodge' LIMIT 1) WHERE LOWER(name) = 'dodge';
UPDATE feats SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Improved Critical' LIMIT 1) WHERE LOWER(name) LIKE '%improved critical%';
UPDATE feats SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Great Fortitude' LIMIT 1) WHERE LOWER(name) = 'great fortitude';
UPDATE feats SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Spell Focus' LIMIT 1) WHERE LOWER(name) LIKE '%spell focus%';

UPDATE class_features SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Rage' LIMIT 1) WHERE LOWER(name) = 'rage';
UPDATE class_features SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Sneak Attack' LIMIT 1) WHERE LOWER(name) = 'sneak attack';
UPDATE class_features SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Wild Shape' LIMIT 1) WHERE LOWER(name) = 'wild shape';
UPDATE class_features SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Channel Divinity' LIMIT 1) WHERE LOWER(name) LIKE '%channel%divinity%';
UPDATE class_features SET icon_id = (SELECT id FROM custom_icons WHERE name = 'Evasion' LIMIT 1) WHERE LOWER(name) = 'evasion';
