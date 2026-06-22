-- Remove placeholder stickers (empty image data from V42 seed)
DELETE FROM sticker WHERE image_data = X'' OR LENGTH(image_data) = 0;
