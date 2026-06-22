ALTER TABLE user_quota
    ADD COLUMN membership_remaining_quota INT NOT NULL DEFAULT 0 AFTER remaining_quota,
    ADD COLUMN membership_expire_at DATETIME(3) NULL AFTER membership_remaining_quota,
    ADD KEY idx_user_quota_membership_expire (membership_expire_at);

UPDATE user_quota uq
JOIN (
    SELECT o.user_id,
           MAX(o.expire_time) AS expire_at,
           LEAST(SUM(o.remaining_quota), 2147483647) AS granted_quota
    FROM user_order o
    JOIN membership_plan mp ON mp.is_deleted = 0 AND mp.plan_type = 'MEMBER' AND (
        (o.package_type REGEXP '^[0-9]+$' AND mp.id = CAST(o.package_type AS UNSIGNED))
        OR mp.plan_name = o.package_type
    )
    WHERE o.pay_status = 'PAID' AND o.is_deleted = 0
      AND (o.expire_time IS NULL OR o.expire_time > NOW(3))
    GROUP BY o.user_id
) active_membership ON active_membership.user_id = uq.user_id
SET uq.membership_remaining_quota = LEAST(uq.remaining_quota, active_membership.granted_quota),
    uq.membership_expire_at = active_membership.expire_at;
