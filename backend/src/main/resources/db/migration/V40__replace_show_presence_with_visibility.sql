-- V40__replace_show_presence_with_visibility.sql

-- Add centralized visibility fields for user presence
ALTER TABLE user_preferences
    ADD COLUMN visibility_type VARCHAR(50) DEFAULT 'CONNECTIONS',
    ADD COLUMN visibility_value VARCHAR(255);

-- Preserve existing user preferences
UPDATE user_preferences
SET visibility_type = 'CONNECTIONS';

-- Remove legacy presence preference
ALTER TABLE user_preferences
DROP COLUMN show_presence;

-- Reintroduce show_presence as a master switch
ALTER TABLE user_preferences
    ADD COLUMN show_presence BOOLEAN NOT NULL DEFAULT TRUE;