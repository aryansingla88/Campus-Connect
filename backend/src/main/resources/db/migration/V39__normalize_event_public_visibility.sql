ALTER TABLE events
    ALTER COLUMN visibility_type DROP NOT NULL;

UPDATE events
SET visibility_type = NULL,
    visibility_value = NULL
WHERE visibility_type = 'PUBLIC';
