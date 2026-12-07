-- Add chat folders for organizing chat sessions and reference files
-- This migration creates tables for:
-- 1. chat_folders - folder hierarchy for organizing chats
-- 2. chat_folder_files - reference files that agents can read

-- Create chat_folders table
CREATE TABLE IF NOT EXISTS chat_folders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description CLOB,
    parent_folder_id BIGINT,
    game_id BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    sort_order INT DEFAULT 0,
    expanded BOOLEAN DEFAULT TRUE,
    icon VARCHAR(100) DEFAULT 'folder',
    color VARCHAR(20),
    CONSTRAINT fk_chat_folder_parent FOREIGN KEY (parent_folder_id) REFERENCES chat_folders(id) ON DELETE CASCADE,
    CONSTRAINT fk_chat_folder_game FOREIGN KEY (game_id) REFERENCES game(id) ON DELETE SET NULL
);

-- Create chat_folder_files table
CREATE TABLE IF NOT EXISTS chat_folder_files (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    original_filename VARCHAR(500),
    file_path VARCHAR(1000) NOT NULL,
    content_type VARCHAR(255),
    file_size BIGINT,
    description CLOB,
    tags VARCHAR(500),
    folder_id BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    auto_inject BOOLEAN DEFAULT TRUE,
    priority INT DEFAULT 0,
    category VARCHAR(50) DEFAULT 'REFERENCE',
    CONSTRAINT fk_chat_folder_file_folder FOREIGN KEY (folder_id) REFERENCES chat_folders(id) ON DELETE CASCADE
);

-- Add folder_id to chat_sessions table
ALTER TABLE chat_sessions ADD COLUMN IF NOT EXISTS folder_id BIGINT;
ALTER TABLE chat_sessions ADD CONSTRAINT IF NOT EXISTS fk_chat_session_folder
    FOREIGN KEY (folder_id) REFERENCES chat_folders(id) ON DELETE SET NULL;

-- Create indexes for efficient queries
CREATE INDEX IF NOT EXISTS idx_chat_folders_parent ON chat_folders(parent_folder_id);
CREATE INDEX IF NOT EXISTS idx_chat_folders_game ON chat_folders(game_id);
CREATE INDEX IF NOT EXISTS idx_chat_folder_files_folder ON chat_folder_files(folder_id);
CREATE INDEX IF NOT EXISTS idx_chat_folder_files_category ON chat_folder_files(category);
CREATE INDEX IF NOT EXISTS idx_chat_sessions_folder ON chat_sessions(folder_id);
