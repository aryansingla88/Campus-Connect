-- 1. Remove all existing BADGE ownership mappings.
-- GOLD, SILVER and BRONZE mappings remain untouched.
DELETE FROM user_honor
WHERE honor_id IN (
    SELECT id
    FROM honor_items
    WHERE type = 'BADGE'
);

-- 2. Remove old BADGE definitions.
DELETE FROM honor_items
WHERE type = 'BADGE';

-- 3. Insert the new badge collection.
INSERT INTO honor_items (
    type,
    title,
    subtitle,
    icon_url,
    event_id,
    statistic_type,
    threshold
)
VALUES
    (
        'BADGE',
        'Social Spark',
        'Built a strong campus network',
        '/uploads/badges/badge_connections.png',
        NULL,
        'CONNECTIONS',
        10
    ),
    (
        'BADGE',
        'Community Builder',
        'Actively participates in campus clubs',
        '/uploads/badges/badge_clubs.png',
        NULL,
        'CLUBS',
        2
    ),
    (
        'BADGE',
        'Podium Bound',
        'Won an event medal',
        '/uploads/badges/badge_medals.png',
        NULL,
        'MEDALS_WON',
        1
    ),
    (
        'BADGE',
        'Initiator',
        'Created and hosted campus events',
        '/uploads/badges/badge_events_posted.png',
        NULL,
        'HOSTED_EVENTS',
        2
    ),
    (
        'BADGE',
        'Attendee',
        'Participated in campus events',
        '/uploads/badges/badge_events_registered.png',
        NULL,
        'EVENTS_REGISTERED',
        3
    ),
    (
        'BADGE',
        'Icebreaker',
        'Actively engages in discussions',
        '/uploads/badges/badge_comments.png',
        NULL,
        'COMMENTS_POSTED',
        5
    ),
    (
        'BADGE',
        'First Words',
        'Creates campus posts',
        '/uploads/badges/badge_posts_created.png',
        NULL,
        'POSTS_CREATED',
        3
    ),
    (
        'BADGE',
        'Opinionated',
        'Drives community engagement through votes',
        '/uploads/badges/badge_votes.png',
        NULL,
        'VOTES_CAST',
        15
    );
