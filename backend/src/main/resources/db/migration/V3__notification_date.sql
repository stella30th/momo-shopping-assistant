-- App date (may be simulated by time travel) the notification belongs to.
-- created_at is wall-clock time, so a +30 day jump would stamp every notice with the same instant.
ALTER TABLE notifications ADD COLUMN notify_on DATE;
UPDATE notifications SET notify_on = created_at::date WHERE notify_on IS NULL;
ALTER TABLE notifications ALTER COLUMN notify_on SET NOT NULL;
CREATE INDEX idx_notifications_user_date ON notifications (user_id, notify_on DESC);
