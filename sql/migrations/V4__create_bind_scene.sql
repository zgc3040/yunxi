CREATE TABLE bind_scene (
  scene_id VARCHAR(128) NOT NULL,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  status VARCHAR(30) NOT NULL,
  wechat_openid VARCHAR(128) NULL,
  message VARCHAR(500) NULL,
  created_at DATETIME(3) NOT NULL,
  expires_at DATETIME(3) NOT NULL,
  bound_at DATETIME(3) NULL,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (scene_id),
  KEY idx_bind_scene_user_id_created_at (user_id, created_at),
  KEY idx_bind_scene_status_expires_at (status, expires_at),
  KEY idx_bind_scene_wechat_openid (wechat_openid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
