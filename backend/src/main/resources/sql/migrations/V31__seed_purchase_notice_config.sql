-- 购买须知配置
INSERT INTO platform_config (group_key, config_key, config_value, updated_at)
VALUES ('content', 'purchaseNotice', '服务开通后即时生效，有效期自开通之日起计算
会员权益为虚拟服务，购买后不支持退款，请谨慎购买
开通会员后可支持按需升级，如购买低配套餐后升级高级套餐
VIP权益仅限当前账号使用，不可转让
在法律允许范围内，本公司对本产品享有最终解释权
扣款成功权益未生效，请等待10分钟或联系客服
请不要触碰平台红线，否则可能会导致账号封禁
如有疑问请联系客服', NOW())
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = NOW();
