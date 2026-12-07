-- Add new columns to faction_organization table
ALTER TABLE FACTION_ORGANIZATION ADD COLUMN IF NOT EXISTS game_id BIGINT;
ALTER TABLE FACTION_ORGANIZATION ADD COLUMN IF NOT EXISTS alignment VARCHAR(255);
ALTER TABLE FACTION_ORGANIZATION ADD COLUMN IF NOT EXISTS influence INTEGER;
ALTER TABLE FACTION_ORGANIZATION ADD COLUMN IF NOT EXISTS leader VARCHAR(255);
ALTER TABLE FACTION_ORGANIZATION ADD COLUMN IF NOT EXISTS headquarters VARCHAR(255);
ALTER TABLE FACTION_ORGANIZATION ADD COLUMN IF NOT EXISTS status VARCHAR(255);
ALTER TABLE FACTION_ORGANIZATION ADD COLUMN IF NOT EXISTS relationships CLOB;

ALTER TABLE FACTION_ORGANIZATION ADD CONSTRAINT IF NOT EXISTS fk_faction_game FOREIGN KEY (game_id) REFERENCES GAME(id);

-- Faction territory collection table
CREATE TABLE IF NOT EXISTS faction_territory (
    faction_id BIGINT NOT NULL,
    territory VARCHAR(255),
    CONSTRAINT fk_faction_territory FOREIGN KEY (faction_id) REFERENCES FACTION_ORGANIZATION(id)
);

-- Faction resources collection table
CREATE TABLE IF NOT EXISTS faction_resources (
    faction_id BIGINT NOT NULL,
    resource VARCHAR(255),
    CONSTRAINT fk_faction_resources FOREIGN KEY (faction_id) REFERENCES FACTION_ORGANIZATION(id)
);

-- Faction goals list collection table
CREATE TABLE IF NOT EXISTS faction_goals_list (
    faction_id BIGINT NOT NULL,
    goal VARCHAR(255),
    CONSTRAINT fk_faction_goals_list FOREIGN KEY (faction_id) REFERENCES FACTION_ORGANIZATION(id)
);

-- Region table
CREATE TABLE IF NOT EXISTS region (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    game_id BIGINT,
    name VARCHAR(255),
    description VARCHAR(4000),
    terrain_type VARCHAR(255),
    climate VARCHAR(255),
    danger_level INTEGER,
    ruler VARCHAR(255),
    parent_region_id BIGINT,
    status VARCHAR(255),
    controlling_faction_id BIGINT,
    population VARCHAR(255),
    notable_features CLOB,
    CONSTRAINT fk_region_game FOREIGN KEY (game_id) REFERENCES GAME(id)
);

-- Region hexes collection table
CREATE TABLE IF NOT EXISTS region_hexes (
    region_id BIGINT NOT NULL,
    hex_coordinate VARCHAR(255),
    CONSTRAINT fk_region_hexes FOREIGN KEY (region_id) REFERENCES REGION(id)
);

-- Region special rules collection table
CREATE TABLE IF NOT EXISTS region_special_rules (
    region_id BIGINT NOT NULL,
    special_rule VARCHAR(255),
    CONSTRAINT fk_region_special_rules FOREIGN KEY (region_id) REFERENCES REGION(id)
);

-- Point of Interest table
CREATE TABLE IF NOT EXISTS point_of_interest (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    game_id BIGINT,
    name VARCHAR(255),
    description VARCHAR(4000),
    poi_type VARCHAR(255),
    coordinate VARCHAR(255),
    region_id BIGINT,
    danger_rating INTEGER,
    discovery_dc INTEGER,
    status VARCHAR(255),
    linked_grid_id BIGINT,
    loot_table CLOB,
    CONSTRAINT fk_poi_game FOREIGN KEY (game_id) REFERENCES GAME(id)
);

-- POI inhabitants collection table
CREATE TABLE IF NOT EXISTS poi_inhabitants (
    poi_id BIGINT NOT NULL,
    inhabitant VARCHAR(255),
    CONSTRAINT fk_poi_inhabitants FOREIGN KEY (poi_id) REFERENCES POINT_OF_INTEREST(id)
);

-- POI notable features collection table
CREATE TABLE IF NOT EXISTS poi_notable_features (
    poi_id BIGINT NOT NULL,
    feature VARCHAR(255),
    CONSTRAINT fk_poi_notable_features FOREIGN KEY (poi_id) REFERENCES POINT_OF_INTEREST(id)
);

-- POI quest hooks collection table
CREATE TABLE IF NOT EXISTS poi_quest_hooks (
    poi_id BIGINT NOT NULL,
    quest_hook VARCHAR(255),
    CONSTRAINT fk_poi_quest_hooks FOREIGN KEY (poi_id) REFERENCES POINT_OF_INTEREST(id)
);

-- POI secrets collection table
CREATE TABLE IF NOT EXISTS poi_secrets (
    poi_id BIGINT NOT NULL,
    secret VARCHAR(255),
    CONSTRAINT fk_poi_secrets FOREIGN KEY (poi_id) REFERENCES POINT_OF_INTEREST(id)
);
