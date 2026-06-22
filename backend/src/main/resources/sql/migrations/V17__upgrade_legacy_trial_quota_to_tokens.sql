UPDATE user_quota
SET total_quota = 100000,
    remaining_quota = GREATEST(0, 100000 - used_quota)
WHERE total_quota <= 20;
