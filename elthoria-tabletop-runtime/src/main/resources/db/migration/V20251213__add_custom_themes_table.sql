-- Migration to add custom_themes table for user-created themes
-- Date: 2025-12-13

CREATE TABLE IF NOT EXISTS custom_themes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    display_name VARCHAR(100) NOT NULL,
    description VARCHAR(500),

    -- Primary color RGB
    primary_red INTEGER NOT NULL,
    primary_green INTEGER NOT NULL,
    primary_blue INTEGER NOT NULL,

    -- Accent color RGB
    accent_red INTEGER NOT NULL,
    accent_green INTEGER NOT NULL,
    accent_blue INTEGER NOT NULL,

    -- Warn color RGB
    warn_red INTEGER NOT NULL,
    warn_green INTEGER NOT NULL,
    warn_blue INTEGER NOT NULL,

    -- Background gradient start RGB
    bg_start_red INTEGER NOT NULL,
    bg_start_green INTEGER NOT NULL,
    bg_start_blue INTEGER NOT NULL,

    -- Background gradient end RGB
    bg_end_red INTEGER NOT NULL,
    bg_end_green INTEGER NOT NULL,
    bg_end_blue INTEGER NOT NULL,

    -- Card background RGB + opacity
    card_red INTEGER NOT NULL,
    card_green INTEGER NOT NULL,
    card_blue INTEGER NOT NULL,
    card_opacity DOUBLE NOT NULL,

    -- Toolbar gradient start RGB
    toolbar_start_red INTEGER NOT NULL,
    toolbar_start_green INTEGER NOT NULL,
    toolbar_start_blue INTEGER NOT NULL,

    -- Toolbar gradient end RGB
    toolbar_end_red INTEGER NOT NULL,
    toolbar_end_green INTEGER NOT NULL,
    toolbar_end_blue INTEGER NOT NULL,

    -- Text color RGB
    text_red INTEGER NOT NULL,
    text_green INTEGER NOT NULL,
    text_blue INTEGER NOT NULL,
    text_muted_opacity DOUBLE NOT NULL,

    -- Additional settings
    is_dark_theme BOOLEAN NOT NULL DEFAULT FALSE,
    emoji VARCHAR(10)
);

-- Create index on name for faster lookups
CREATE INDEX IF NOT EXISTS idx_custom_themes_name ON custom_themes(name);
