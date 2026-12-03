-- Teachers do not have student course or admission-year details.
-- Student registration continues to require both values in backend validation.
ALTER TABLE user_profile
    ALTER COLUMN course_id DROP NOT NULL,
    ALTER COLUMN admission_year DROP NOT NULL;
