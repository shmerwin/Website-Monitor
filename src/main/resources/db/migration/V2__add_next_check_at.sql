-- Scheduling: each subscription stores when it should be checked next.
ALTER TABLE subscription ADD COLUMN next_check_at TIMESTAMP WITH TIME ZONE;
-- Existing subscriptions become due immediately.
UPDATE subscription SET next_check_at = created_at;
ALTER TABLE subscription ALTER COLUMN next_check_at SET NOT NULL;
CREATE INDEX idx_subscription_next_check_at ON subscription (next_check_at);
