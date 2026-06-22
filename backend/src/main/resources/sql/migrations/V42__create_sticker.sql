CREATE TABLE IF NOT EXISTS sticker (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL COMMENT '表情包名称标识，如 happy, love',
    display_name VARCHAR(100) NOT NULL COMMENT '显示名称',
    image_data LONGBLOB NOT NULL COMMENT '图片二进制数据',
    content_type VARCHAR(50) NOT NULL DEFAULT 'image/png' COMMENT '图片MIME类型',
    file_size BIGINT NOT NULL DEFAULT 0 COMMENT '图片大小（字节）',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
    created_at DATETIME(3) NOT NULL DEFAULT NOW(3),
    updated_at DATETIME(3) NOT NULL DEFAULT NOW(3),
    UNIQUE KEY uk_sticker_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='表情包管理表';

-- Seed default stickers
INSERT INTO sticker (name, display_name, image_data, content_type, file_size, enabled, sort_order)
VALUES
    ('happy', '开心', X'', 'image/png', 0, 1, 1),
    ('love', '爱心', X'', 'image/png', 0, 1, 2),
    ('sad', '难过', X'', 'image/png', 0, 1, 3),
    ('angry', '生气', X'', 'image/png', 0, 1, 4),
    ('surprised', '惊讶', X'', 'image/png', 0, 1, 5),
    ('thinking', '思考', X'', 'image/png', 0, 1, 6),
    ('laugh', '大笑', X'', 'image/png', 0, 1, 7),
    ('wink', '眨眼', X'', 'image/png', 0, 1, 8),
    ('cry', '哭泣', X'', 'image/png', 0, 1, 9),
    ('blush', '害羞', X'', 'image/png', 0, 1, 10),
    ('cool', '酷', X'', 'image/png', 0, 1, 11),
    ('sleep', '睡觉', X'', 'image/png', 0, 1, 12),
    ('fire', '火', X'', 'image/png', 0, 1, 13),
    ('thumbsup', '点赞', X'', 'image/png', 0, 1, 14),
    ('clap', '鼓掌', X'', 'image/png', 0, 1, 15),
    ('hug', '拥抱', X'', 'image/png', 0, 1, 16),
    ('star', '星星', X'', 'image/png', 0, 1, 17),
    ('sparkle', '闪光', X'', 'image/png', 0, 1, 18),
    ('wave', '挥手', X'', 'image/png', 0, 1, 19),
    ('ok', '好的', X'', 'image/png', 0, 1, 20);
