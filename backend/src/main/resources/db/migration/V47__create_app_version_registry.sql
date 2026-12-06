-- Public app-version metadata used by the Android startup update check.
-- Keep the seeded BETA version aligned with app/build.gradle.kts before the first APK export.
CREATE TABLE app_versions (
    id BIGSERIAL PRIMARY KEY,
    channel VARCHAR(20) NOT NULL UNIQUE,
    latest_version_code INTEGER NOT NULL CHECK (latest_version_code > 0),
    latest_version_name VARCHAR(40) NOT NULL,
    minimum_supported_version_code INTEGER NOT NULL CHECK (minimum_supported_version_code > 0),
    download_url TEXT,
    release_notes TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_app_version_minimum_not_above_latest
        CHECK (minimum_supported_version_code <= latest_version_code)
);

INSERT INTO app_versions (
    channel,
    latest_version_code,
    latest_version_name,
    minimum_supported_version_code,
    download_url,
    release_notes,
    active
) VALUES (
    'BETA',
    1,
    '1.0',
    1,
    NULL,
    'Initial CampusConnect beta release.',
    TRUE
);
