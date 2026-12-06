-- 1. Add Hobbies as the 20th post category.
INSERT INTO post_tags (name)
SELECT 'Hobbies'
    WHERE NOT EXISTS (
    SELECT 1
    FROM post_tags
    WHERE name = 'Hobbies'
);

-- 2. Rename event category ID 23.
UPDATE event_categories
SET name = '.Other'
WHERE id = 23
  AND name = 'Other';
