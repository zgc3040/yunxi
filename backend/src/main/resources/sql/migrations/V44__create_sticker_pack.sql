CREATE TABLE IF NOT EXISTS sticker_pack (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL COMMENT '集合名称',
    description VARCHAR(500) DEFAULT '' COMMENT '集合描述',
    cover_image_data LONGBLOB COMMENT '封面图片',
    cover_content_type VARCHAR(50) DEFAULT 'image/png' COMMENT '封面MIME类型',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
    created_at DATETIME(3) NOT NULL DEFAULT NOW(3),
    updated_at DATETIME(3) NOT NULL DEFAULT NOW(3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='表情包集合表';

ALTER TABLE sticker ADD COLUMN pack_id BIGINT NULL COMMENT '所属集合ID' AFTER display_name;
ALTER TABLE sticker ADD CONSTRAINT fk_sticker_pack FOREIGN KEY (pack_id) REFERENCES sticker_pack(id) ON DELETE SET NULL;

-- Create a default pack and assign existing stickers to it
INSERT INTO sticker_pack (name, description, sort_order) VALUES ('默认表情', '系统默认表情包集合', 1);
UPDATE sticker SET pack_id = 1;
