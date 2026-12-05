-- Allow a participant to have pending join requests with multiple teams.
-- Still prevent duplicate pending requests/invitations for the same team.
DROP INDEX IF EXISTS uq_event_team_requests_pending_registration;

CREATE UNIQUE INDEX uq_event_team_requests_pending_registration_team
    ON event_team_requests(registration_id, team_id)
    WHERE status = 'PENDING';
