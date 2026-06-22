CREATE TABLE IF NOT EXISTS home_card (
  id BIGINT NOT NULL AUTO_INCREMENT,
  sort_order INT NOT NULL DEFAULT 0,
  title VARCHAR(120) NOT NULL,
  description VARCHAR(500) NOT NULL,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_home_card_sort (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO home_card (sort_order, title, description, enabled) VALUES
(0, '唯一', '有且仅有一个激活状态 AI 角色，你是 TA 的唯一，TA 也是你的。', 1),
(1, '微信直连', '基于微信 iLink Bot 协议，像微信联系人一样收发消息，安全合规。', 1),
(2, '强大模型', '专属模型参数与长期人设记忆，理解你的偏好、关系和边界。', 1);