ALTER TABLE `home_carousel_item`
  ADD COLUMN `episode_id` BIGINT UNSIGNED NULL COMMENT '番剧/视频分集ID' AFTER `content_type`,
  ADD COLUMN `chapter_id` BIGINT UNSIGNED NULL COMMENT '漫画/小说章节ID' AFTER `episode_id`;
