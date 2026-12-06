-- Update defaults for newly created user preference records.
-- Existing users' explicitly saved visibility choices are preserved.
ALTER TABLE user_preferences
    ALTER COLUMN show_phone SET DEFAULT FALSE,
    ALTER COLUMN show_socials SET DEFAULT TRUE,
    ALTER COLUMN show_hometown SET DEFAULT TRUE,
    ALTER COLUMN show_gender SET DEFAULT TRUE,
    ALTER COLUMN show_age SET DEFAULT FALSE,
    ALTER COLUMN show_honor SET DEFAULT TRUE,
    ALTER COLUMN visibility_type SET DEFAULT 'CONNECTIONS';
