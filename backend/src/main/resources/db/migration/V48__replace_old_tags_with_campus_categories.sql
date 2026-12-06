
-- V37: Replace legacy post tags with Campus Connect categories

-- 1. Preserve IDs of posts that currently have at least one tag.
CREATE TEMP TABLE existing_tagged_posts AS
SELECT DISTINCT post_id
FROM post_tag_map;

-- 2. Remove existing mappings.
DELETE FROM post_tag_map;

-- 3. Remove old tags.
DELETE FROM post_tags;

-- 4. Insert the new categories.
INSERT INTO post_tags (name) VALUES
                                 ('Buy/Sell'),
                                 ('Food'),
                                 ('Nightlife'),
                                 ('Events'),
                                 ('Sports'),
                                 ('Academics'),
                                 ('Placements'),
                                 ('CS/Tech'),
                                 ('Non-CS'),
                                 ('Clubs'),
                                 ('Lost/Found'),
                                 ('Rent/Borrow'),
                                 ('Social'),
                                 ('Hangouts'),
                                 ('Travel'),
                                 ('Recommendations'),
                                 ('Projects'),
                                 ('BUG'),
                                 ('Others');

-- 5. Assign existing tagged posts to Others.
INSERT INTO post_tag_map (post_id, tag_id)
SELECT
    etp.post_id,
    t.id
FROM existing_tagged_posts etp
         CROSS JOIN post_tags t
WHERE t.name = 'Others';

-- 6. Validate category count.
DO $$
BEGIN
    IF (SELECT COUNT(*) FROM post_tags) <> 19 THEN
        RAISE EXCEPTION 'Expected 19 categories';
END IF;
END $$;

-- 7. Validate existing post mappings.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM existing_tagged_posts etp
        LEFT JOIN post_tag_map ptm
            ON ptm.post_id = etp.post_id
        WHERE ptm.post_id IS NULL
    ) THEN
        RAISE EXCEPTION 'Some previously tagged posts have no category';
END IF;
END $$;

DROP TABLE existing_tagged_posts;
