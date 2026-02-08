-- 清理历史封面URL与首页轮播自定义图片链接
-- 建议停服后执行，避免缓存/引用冲突

UPDATE `content` SET `cover_url` = NULL;
UPDATE `album` SET `cover_url` = NULL;
UPDATE `playlist` SET `cover_url` = NULL;
UPDATE `game` SET `cover_banner_url` = NULL;
UPDATE `home_carousel_item` SET `custom_image_url` = NULL;
UPDATE `home_display_item` SET `cover_url` = NULL;
UPDATE `home_recommendation_item` SET `custom_cover_url` = NULL;
