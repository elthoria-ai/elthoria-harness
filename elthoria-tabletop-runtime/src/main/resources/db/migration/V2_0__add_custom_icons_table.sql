-- Create the custom_icons table
CREATE TABLE custom_icons (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description VARCHAR(1000),
    icon_path VARCHAR(255) NOT NULL,
    material_icon_name VARCHAR(255),
    icon_type VARCHAR(50) NOT NULL,
    campaign_id BIGINT,
    CONSTRAINT fk_custom_icon_campaign FOREIGN KEY (campaign_id) REFERENCES campaigns(id) ON DELETE SET NULL
);

-- Create indexes for better performance
CREATE INDEX idx_custom_icon_name ON custom_icons(name);
CREATE INDEX idx_custom_icon_type ON custom_icons(icon_type);
CREATE INDEX idx_custom_icon_campaign ON custom_icons(campaign_id);

-- Insert some default icons for common buffs
INSERT INTO custom_icons (name, description, icon_path, material_icon_name, icon_type, campaign_id) 
VALUES 
('Shield of Faith', 'A shield with a holy symbol', '/assets/icons/buffs/shield-of-faith.svg', 'shield', 'BUFF', NULL),
('Mage Armor', 'An arcane shield', '/assets/icons/buffs/mage-armor.svg', 'security', 'BUFF', NULL),
('Invisibility', 'A transparent figure', '/assets/icons/buffs/invisibility.svg', 'visibility_off', 'BUFF', NULL),
('Haste', 'A running figure', '/assets/icons/buffs/haste.svg', 'speed', 'BUFF', NULL),
('Protection from Evil', 'A shield with a crossed-out demon', '/assets/icons/buffs/protection-from-evil.svg', 'block', 'BUFF', NULL);

-- Insert some default icons for common feats
INSERT INTO custom_icons (name, description, icon_path, material_icon_name, icon_type, campaign_id) 
VALUES 
('Power Attack', 'A sword with an impact burst', '/assets/icons/feats/power-attack.svg', 'flash_on', 'FEAT', NULL),
('Dodge', 'A figure dodging an attack', '/assets/icons/feats/dodge.svg', 'directions_run', 'FEAT', NULL),
('Improved Critical', 'A target with a bulls-eye', '/assets/icons/feats/improved-critical.svg', 'gps_fixed', 'FEAT', NULL),
('Great Fortitude', 'A sturdy shield', '/assets/icons/feats/great-fortitude.svg', 'fitness_center', 'FEAT', NULL),
('Spell Focus', 'A glowing wand', '/assets/icons/feats/spell-focus.svg', 'auto_fix_high', 'FEAT', NULL);

-- Insert some default icons for common class features
INSERT INTO custom_icons (name, description, icon_path, material_icon_name, icon_type, campaign_id) 
VALUES 
('Rage', 'An angry face', '/assets/icons/class-features/rage.svg', 'sentiment_very_dissatisfied', 'CLASS_FEATURE', NULL),
('Sneak Attack', 'A dagger in the shadows', '/assets/icons/class-features/sneak-attack.svg', 'visibility', 'CLASS_FEATURE', NULL),
('Wild Shape', 'A transforming figure', '/assets/icons/class-features/wild-shape.svg', 'pets', 'CLASS_FEATURE', NULL),
('Channel Divinity', 'A holy symbol with rays', '/assets/icons/class-features/channel-divinity.svg', 'light_mode', 'CLASS_FEATURE', NULL),
('Evasion', 'A figure evading damage', '/assets/icons/class-features/evasion.svg', 'directions_run', 'CLASS_FEATURE', NULL);
