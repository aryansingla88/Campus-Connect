-- CLUB_ADMIN is no longer an account-wide role. Club leadership remains
-- represented by the existing club membership role model. Reclassify legacy
-- CLUB_ADMIN accounts as STUDENT without changing their club memberships.
UPDATE users
SET role = 'STUDENT'
WHERE role = 'CLUB_ADMIN';

ALTER TABLE users
    ALTER COLUMN role SET DEFAULT 'STUDENT';

COMMENT ON COLUMN users.role IS
    'Account role: STUDENT, TEACHER, AUTHORITY, TESTER, DEV, or CAMPUS_CONNECT. Legacy ADMIN/MODERATOR values remain unprivileged pending manual review.';
