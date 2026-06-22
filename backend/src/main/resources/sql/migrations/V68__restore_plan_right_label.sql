-- Restore right_label values that may have been wiped by admin edits
-- User-facing SubscribePage groups plans by right_label (月付/年付), so it must not be empty

-- Monthly plans: right_label = '月付'
UPDATE membership_plan SET right_label = '月付'
WHERE is_deleted = 0 AND enabled = 1 AND plan_type = 'MEMBER'
  AND right_label = '' AND validity_days > 0 AND validity_days <= 31;

-- Yearly plans: right_label = '年付'
UPDATE membership_plan SET right_label = '年付'
WHERE is_deleted = 0 AND enabled = 1 AND plan_type = 'MEMBER'
  AND right_label = '' AND validity_days > 31;

-- Restore left_label for known tiers (only if empty)
UPDATE membership_plan SET left_label = '轻聊'
WHERE is_deleted = 0 AND plan_type = 'MEMBER' AND right_label = '月付'
  AND left_label = '' AND sort_order = 1;

UPDATE membership_plan SET left_label = '推荐'
WHERE is_deleted = 0 AND plan_type = 'MEMBER' AND right_label = '月付'
  AND left_label = '' AND sort_order = 2;

UPDATE membership_plan SET left_label = '深度'
WHERE is_deleted = 0 AND plan_type = 'MEMBER' AND right_label = '月付'
  AND left_label = '' AND sort_order = 3;
