-- Make act_id nullable in journal_entries so entries can be created with just game_id
ALTER TABLE journal_entries ALTER COLUMN act_id DROP NOT NULL;
