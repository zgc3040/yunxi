ALTER TABLE user_quota
    DROP INDEX idx_user_quota_membership_expire,
    DROP COLUMN membership_expire_at;
