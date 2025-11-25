-- MySQL dump 10.13  Distrib 8.0.40, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: kirakira
-- ------------------------------------------------------
-- Server version	8.0.40

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `anime`
--

DROP TABLE IF EXISTS `anime`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `anime` (
  `id` bigint unsigned NOT NULL COMMENT '= content.id',
  `title_cn` varchar(255) NOT NULL,
  `title_jp` varchar(255) DEFAULT NULL,
  `title_en` varchar(255) DEFAULT NULL,
  `release_date` date DEFAULT NULL,
  `region` varchar(100) DEFAULT NULL,
  `total_episodes` int DEFAULT NULL,
  `type` varchar(50) DEFAULT NULL COMMENT 'TV/OVA等',
  `status` tinyint unsigned NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_release` (`release_date`),
  FULLTEXT KEY `ft_titles` (`title_cn`,`title_jp`,`title_en`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='番剧';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `anime`
--

LOCK TABLES `anime` WRITE;
/*!40000 ALTER TABLE `anime` DISABLE KEYS */;
INSERT INTO `anime` VALUES (1982998744111861761,'元祖！BanG Dream醬','元祖！BanG Dream醬','BanG Dream-chan','2025-10-02','日本',12,'TV',1,'2025-10-28 10:31:58','2025-11-06 15:18:03');
/*!40000 ALTER TABLE `anime` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `anime_detail`
--

DROP TABLE IF EXISTS `anime_detail`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `anime_detail` (
  `anime_id` bigint unsigned NOT NULL COMMENT 'anime.id',
  `summary` text,
  `director` varchar(255) DEFAULT NULL,
  `producer` varchar(255) DEFAULT NULL,
  `studio` varchar(255) DEFAULT NULL,
  `main_characters` varchar(500) DEFAULT NULL,
  `main_cv` varchar(500) DEFAULT NULL,
  `tags` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`anime_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='番剧扩展';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `anime_detail`
--

LOCK TABLES `anime_detail` WRITE;
/*!40000 ALTER TABLE `anime_detail` DISABLE KEYS */;
INSERT INTO `anime_detail` VALUES (1982998744111861761,'少女香澄一直寻找着幼年时在欣赏星空时所感受到的那股星之鼓动……直至高中入学后不久，香澄在古物商仓库中偶然看见了一把星型吉他、她心中那股封闭已久的情感就此流露而出。以此为契机、香澄与4位同样在寻找光辉之所的女孩们相遇，一同演奏出了单凭一人无法表现出的音乐，共同朝着梦想迈进！','宮嶋星矢、森井ケンシロウ','BanG Dream! Project','株式会社AtoriE','','','音乐,群像,校园');
/*!40000 ALTER TABLE `anime_detail` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `category`
--

DROP TABLE IF EXISTS `category`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `category` (
  `id` bigint unsigned NOT NULL,
  `parent_id` bigint unsigned DEFAULT NULL,
  `name` varchar(100) NOT NULL,
  `code` varchar(50) DEFAULT NULL,
  `sort_order` int NOT NULL DEFAULT '0',
  `status` tinyint NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_parent_name` (`parent_id`,`name`),
  KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='统一分类';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `category`
--

LOCK TABLES `category` WRITE;
/*!40000 ALTER TABLE `category` DISABLE KEYS */;
/*!40000 ALTER TABLE `category` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `comic`
--

DROP TABLE IF EXISTS `comic`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comic` (
  `id` bigint unsigned NOT NULL COMMENT '= content.id',
  `source_type` tinyint unsigned NOT NULL COMMENT '1原创 2改编 3同人 4其他',
  `series_type` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '0新作 1续作',
  `total_chapters` int unsigned DEFAULT NULL,
  `reading_direction` varchar(20) DEFAULT NULL COMMENT '阅读方向: LEFT_TO_RIGHT/RIGHT_TO_LEFT/UP_DOWN',
  `reading_mode` varchar(20) DEFAULT NULL COMMENT '阅读模式: HORIZONTAL_FLIP/VERTICAL_SCROLL',
  `page_turn_direction` varchar(20) DEFAULT NULL COMMENT '翻页方向: NORMAL/MANGA',
  `status` tinyint unsigned NOT NULL DEFAULT '0',
  `upload_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_comic_status_time` (`status`,`upload_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='漫画主表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `comic`
--

LOCK TABLES `comic` WRITE;
/*!40000 ALTER TABLE `comic` DISABLE KEYS */;
/*!40000 ALTER TABLE `comic` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `comic_chapter`
--

DROP TABLE IF EXISTS `comic_chapter`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comic_chapter` (
  `id` bigint unsigned NOT NULL,
  `content_id` bigint unsigned NOT NULL COMMENT 'comic.id / content.id',
  `chapter_no` int unsigned NOT NULL,
  `title` varchar(255) DEFAULT NULL,
  `page_count` int unsigned DEFAULT NULL,
  `publish_time` datetime DEFAULT NULL,
  `status` tinyint unsigned NOT NULL DEFAULT '1',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_comic_chap` (`content_id`,`chapter_no`),
  KEY `idx_chapter_content` (`content_id`,`publish_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='漫画章节';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `comic_chapter`
--

LOCK TABLES `comic_chapter` WRITE;
/*!40000 ALTER TABLE `comic_chapter` DISABLE KEYS */;
/*!40000 ALTER TABLE `comic_chapter` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `comic_page`
--

DROP TABLE IF EXISTS `comic_page`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comic_page` (
  `id` bigint unsigned NOT NULL,
  `chapter_id` bigint unsigned NOT NULL,
  `page_no` int unsigned NOT NULL,
  `image_url` varchar(512) NOT NULL,
  `width` int unsigned DEFAULT NULL,
  `height` int unsigned DEFAULT NULL,
  `size_bytes` bigint unsigned DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_page_seq` (`chapter_id`,`page_no`),
  KEY `idx_page_chapter` (`chapter_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='漫画页';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `comic_page`
--

LOCK TABLES `comic_page` WRITE;
/*!40000 ALTER TABLE `comic_page` DISABLE KEYS */;
/*!40000 ALTER TABLE `comic_page` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `comment`
--

DROP TABLE IF EXISTS `comment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comment` (
  `id` bigint unsigned NOT NULL COMMENT '评论ID',
  `target_type` tinyint unsigned NOT NULL COMMENT '目标类型',
  `target_id` bigint unsigned NOT NULL COMMENT '目标ID',
  `user_id` bigint unsigned NOT NULL COMMENT '评论者',
  `parent_id` bigint unsigned DEFAULT NULL COMMENT '父评论ID',
  `content` varchar(1000) NOT NULL COMMENT '内容',
  `like_count` bigint unsigned NOT NULL DEFAULT '0' COMMENT '点赞数（建议走分层计数）',
  `unlike_count` bigint unsigned NOT NULL DEFAULT '0' COMMENT '点踩数（建议走分层计数）',
  `is_pinned` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否置顶',
  `status` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '0正常 1隐藏 2删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_target_time` (`target_type`,`target_id`,`create_time`),
  KEY `idx_user_time` (`user_id`,`create_time`),
  KEY `idx_parent` (`parent_id`),
  KEY `idx_comment_status` (`status`,`is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评论（多态）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `comment`
--

LOCK TABLES `comment` WRITE;
/*!40000 ALTER TABLE `comment` DISABLE KEYS */;
/*!40000 ALTER TABLE `comment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `comment_report`
--

DROP TABLE IF EXISTS `comment_report`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comment_report` (
  `id` bigint unsigned NOT NULL,
  `comment_id` bigint unsigned NOT NULL,
  `reporter_id` bigint unsigned NOT NULL,
  `reason` varchar(500) DEFAULT NULL,
  `status` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '0待审 1处理',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_comment` (`comment_id`),
  KEY `idx_reporter` (`reporter_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评论举报';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `comment_report`
--

LOCK TABLES `comment_report` WRITE;
/*!40000 ALTER TABLE `comment_report` DISABLE KEYS */;
/*!40000 ALTER TABLE `comment_report` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `comment_stats`
--

DROP TABLE IF EXISTS `comment_stats`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comment_stats` (
  `comment_id` bigint unsigned NOT NULL COMMENT 'comment.id',
  `like_count` bigint unsigned NOT NULL DEFAULT '0',
  `unlike_count` bigint unsigned NOT NULL DEFAULT '0',
  `last_flush_time` datetime DEFAULT NULL,
  PRIMARY KEY (`comment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评论计数（Redis->MySQL汇总）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `comment_stats`
--

LOCK TABLES `comment_stats` WRITE;
/*!40000 ALTER TABLE `comment_stats` DISABLE KEYS */;
/*!40000 ALTER TABLE `comment_stats` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `content`
--

DROP TABLE IF EXISTS `content`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `content` (
  `id` bigint unsigned NOT NULL COMMENT '内容主键（建议雪花/ULID在应用侧生成）',
  `content_type` tinyint unsigned NOT NULL COMMENT '内容类型：1视频、2漫画、3小说、4游戏、5音乐、6番剧等',
  `title` varchar(255) NOT NULL COMMENT '标题',
  `cover_url` varchar(512) DEFAULT NULL COMMENT '封面图',
  `status` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '0草稿 1发布 2下架',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_content_type_status_time` (`content_type`,`status`,`create_time`),
  FULLTEXT KEY `ft_title` (`title`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='内容总表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `content`
--

LOCK TABLES `content` WRITE;
/*!40000 ALTER TABLE `content` DISABLE KEYS */;
INSERT INTO `content` VALUES (1982998744111861761,1,'元祖！BanG Dream醬','/covers/anime/20251028103157_元祖！BanG_Dream醬.png',1,'2025-10-28 10:31:57','2025-10-28 10:31:57',0);
/*!40000 ALTER TABLE `content` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `content_person`
--

DROP TABLE IF EXISTS `content_person`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `content_person` (
  `content_id` bigint unsigned NOT NULL,
  `content_type` tinyint unsigned NOT NULL,
  `person_id` bigint unsigned NOT NULL,
  `role_id` bigint unsigned DEFAULT NULL,
  `extra` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`content_id`,`content_type`,`person_id`),
  KEY `idx_person` (`person_id`),
  KEY `idx_role` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='内容-人物-角色';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `content_person`
--

LOCK TABLES `content_person` WRITE;
/*!40000 ALTER TABLE `content_person` DISABLE KEYS */;
/*!40000 ALTER TABLE `content_person` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `content_stats`
--

DROP TABLE IF EXISTS `content_stats`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `content_stats` (
  `content_id` bigint unsigned NOT NULL COMMENT '内容ID',
  `content_type` tinyint unsigned NOT NULL COMMENT '内容类型',
  `view_count` bigint unsigned NOT NULL DEFAULT '0' COMMENT '浏览/播放',
  `like_count` bigint unsigned NOT NULL DEFAULT '0' COMMENT '点赞',
  `collect_count` bigint unsigned NOT NULL DEFAULT '0' COMMENT '收藏',
  `share_count` bigint unsigned NOT NULL DEFAULT '0' COMMENT '分享',
  `comment_count` bigint unsigned NOT NULL DEFAULT '0' COMMENT '评论',
  `last_flush_time` datetime DEFAULT NULL COMMENT '最近一次增量落库',
  PRIMARY KEY (`content_id`,`content_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='内容统计（Redis分层计数回写）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `content_stats`
--

LOCK TABLES `content_stats` WRITE;
/*!40000 ALTER TABLE `content_stats` DISABLE KEYS */;
INSERT INTO `content_stats` VALUES (1982998744111861761,1,0,0,0,0,0,NULL);
/*!40000 ALTER TABLE `content_stats` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `content_tag`
--

DROP TABLE IF EXISTS `content_tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `content_tag` (
  `content_id` bigint unsigned NOT NULL,
  `tag_id` bigint unsigned NOT NULL,
  `content_type` tinyint unsigned NOT NULL,
  PRIMARY KEY (`content_id`,`tag_id`),
  KEY `idx_tag` (`tag_id`),
  KEY `idx_ct_type` (`content_type`,`content_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='内容-标签关联';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `content_tag`
--

LOCK TABLES `content_tag` WRITE;
/*!40000 ALTER TABLE `content_tag` DISABLE KEYS */;
INSERT INTO `content_tag` VALUES (1982998744111861761,1986331603606302722,1),(1982998744111861761,1986331782501756930,1),(1982998744111861761,1986331808305115137,1);
/*!40000 ALTER TABLE `content_tag` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `favorite_item`
--

DROP TABLE IF EXISTS `favorite_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `favorite_item` (
  `id` bigint unsigned NOT NULL COMMENT '主键',
  `favorite_id` bigint unsigned NOT NULL COMMENT '收藏夹ID',
  `target_type` tinyint unsigned NOT NULL COMMENT '目标类型=content_type',
  `target_id` bigint unsigned NOT NULL COMMENT '目标内容ID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `is_removed` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否移除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_fav_item` (`favorite_id`,`target_type`,`target_id`),
  KEY `idx_target` (`target_type`,`target_id`),
  KEY `idx_fav_created` (`favorite_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收藏内容项';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `favorite_item`
--

LOCK TABLES `favorite_item` WRITE;
/*!40000 ALTER TABLE `favorite_item` DISABLE KEYS */;
/*!40000 ALTER TABLE `favorite_item` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `game`
--

DROP TABLE IF EXISTS `game`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `game` (
  `id` bigint unsigned NOT NULL COMMENT '= content.id',
  `developer` varchar(100) DEFAULT NULL,
  `publisher` varchar(100) DEFAULT NULL,
  `release_date` date DEFAULT NULL,
  `cover_banner_url` varchar(512) DEFAULT NULL,
  `descr_brief` varchar(2000) DEFAULT NULL,
  `download_count` bigint unsigned NOT NULL DEFAULT '0',
  `status` tinyint unsigned NOT NULL DEFAULT '0',
  `upload_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_game_status_time` (`status`,`upload_time`),
  FULLTEXT KEY `ft_game_descr` (`descr_brief`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='游戏主表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `game`
--

LOCK TABLES `game` WRITE;
/*!40000 ALTER TABLE `game` DISABLE KEYS */;
/*!40000 ALTER TABLE `game` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `game_platform`
--

DROP TABLE IF EXISTS `game_platform`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `game_platform` (
  `id` bigint unsigned NOT NULL,
  `name` varchar(50) NOT NULL,
  `code` varchar(32) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_platform_name` (`name`),
  UNIQUE KEY `uq_platform_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='游戏平台字典';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `game_platform`
--

LOCK TABLES `game_platform` WRITE;
/*!40000 ALTER TABLE `game_platform` DISABLE KEYS */;
/*!40000 ALTER TABLE `game_platform` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `game_platform_map`
--

DROP TABLE IF EXISTS `game_platform_map`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `game_platform_map` (
  `game_id` bigint unsigned NOT NULL,
  `platform_id` bigint unsigned NOT NULL,
  `note` varchar(100) DEFAULT NULL,
  PRIMARY KEY (`game_id`,`platform_id`),
  KEY `idx_platform` (`platform_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='游戏-平台 关系';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `game_platform_map`
--

LOCK TABLES `game_platform_map` WRITE;
/*!40000 ALTER TABLE `game_platform_map` DISABLE KEYS */;
/*!40000 ALTER TABLE `game_platform_map` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `music`
--

DROP TABLE IF EXISTS `music`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `music` (
  `id` bigint unsigned NOT NULL COMMENT '= content.id',
  `artist` varchar(255) DEFAULT NULL,
  `composer` varchar(255) DEFAULT NULL,
  `lyricist` varchar(255) DEFAULT NULL,
  `album` varchar(100) DEFAULT NULL,
  `duration_seconds` int unsigned DEFAULT NULL,
  `audio_url` varchar(512) DEFAULT NULL,
  `status` tinyint unsigned NOT NULL DEFAULT '0',
  `upload_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_music_status_time` (`status`,`upload_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='音乐主表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `music`
--

LOCK TABLES `music` WRITE;
/*!40000 ALTER TABLE `music` DISABLE KEYS */;
/*!40000 ALTER TABLE `music` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `music_source`
--

DROP TABLE IF EXISTS `music_source`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `music_source` (
  `id` bigint unsigned NOT NULL,
  `content_id` bigint unsigned NOT NULL,
  `format` varchar(16) NOT NULL COMMENT 'MP3/AAC/FLAC/ALAC',
  `bitrate_kbps` int unsigned DEFAULT NULL,
  `url` varchar(512) NOT NULL,
  `size_bytes` bigint unsigned DEFAULT NULL,
  `status` tinyint unsigned NOT NULL DEFAULT '1',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_music_src` (`content_id`,`format`,`bitrate_kbps`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='音乐媒资';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `music_source`
--

LOCK TABLES `music_source` WRITE;
/*!40000 ALTER TABLE `music_source` DISABLE KEYS */;
/*!40000 ALTER TABLE `music_source` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `novel`
--

DROP TABLE IF EXISTS `novel`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `novel` (
  `id` bigint unsigned NOT NULL,
  `title` varchar(256) NOT NULL,
  `author` varchar(128) DEFAULT NULL,
  `status` tinyint DEFAULT NULL,
  `word_count` bigint DEFAULT '0',
  `total_chapters` int DEFAULT '0',
  `latest_chapter_id` bigint DEFAULT NULL,
  `latest_chapter_title` varchar(256) DEFAULT NULL,
  `latest_update_time` datetime DEFAULT NULL,
  `reading_direction` tinyint DEFAULT '0',
  `category` varchar(64) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='轻小说主体';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `novel`
--

LOCK TABLES `novel` WRITE;
/*!40000 ALTER TABLE `novel` DISABLE KEYS */;
/*!40000 ALTER TABLE `novel` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `novel_chapter`
--

DROP TABLE IF EXISTS `novel_chapter`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `novel_chapter` (
  `id` bigint unsigned NOT NULL,
  `novel_id` bigint unsigned NOT NULL,
  `chapter_index` int NOT NULL,
  `title` varchar(256) NOT NULL,
  `is_vip` tinyint DEFAULT '0',
  `word_count` bigint DEFAULT '0',
  `publish_time` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_novel_chapter_novel` (`novel_id`),
  KEY `idx_novel_chapter_index` (`novel_id`,`chapter_index`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='轻小说章节';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `novel_chapter`
--

LOCK TABLES `novel_chapter` WRITE;
/*!40000 ALTER TABLE `novel_chapter` DISABLE KEYS */;
/*!40000 ALTER TABLE `novel_chapter` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `novel_chapter_content`
--

DROP TABLE IF EXISTS `novel_chapter_content`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `novel_chapter_content` (
  `id` bigint unsigned NOT NULL,
  `chapter_id` bigint unsigned NOT NULL,
  `content_text` longtext,
  PRIMARY KEY (`id`),
  KEY `idx_novel_content_chapter` (`chapter_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='轻小说章节正文';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `novel_chapter_content`
--

LOCK TABLES `novel_chapter_content` WRITE;
/*!40000 ALTER TABLE `novel_chapter_content` DISABLE KEYS */;
/*!40000 ALTER TABLE `novel_chapter_content` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `outbox_event`
--

DROP TABLE IF EXISTS `outbox_event`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `outbox_event` (
  `id` bigint unsigned NOT NULL,
  `aggregate_type` varchar(64) NOT NULL,
  `aggregate_id` bigint unsigned NOT NULL,
  `event_type` varchar(64) NOT NULL,
  `payload` json NOT NULL,
  `status` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '0待投递 1成功 2失败',
  `retry_count` int unsigned NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_outbox_status_time` (`status`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='事务外发事件（Outbox）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `outbox_event`
--

LOCK TABLES `outbox_event` WRITE;
/*!40000 ALTER TABLE `outbox_event` DISABLE KEYS */;
/*!40000 ALTER TABLE `outbox_event` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `person`
--

DROP TABLE IF EXISTS `person`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `person` (
  `id` bigint unsigned NOT NULL,
  `name` varchar(255) NOT NULL,
  `type` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='人员';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `person`
--

LOCK TABLES `person` WRITE;
/*!40000 ALTER TABLE `person` DISABLE KEYS */;
/*!40000 ALTER TABLE `person` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `person_role`
--

DROP TABLE IF EXISTS `person_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `person_role` (
  `id` bigint unsigned NOT NULL,
  `name` varchar(100) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_role_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色类型';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `person_role`
--

LOCK TABLES `person_role` WRITE;
/*!40000 ALTER TABLE `person_role` DISABLE KEYS */;
/*!40000 ALTER TABLE `person_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `portal_config`
--

DROP TABLE IF EXISTS `portal_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `portal_config` (
  `config_key` varchar(64) NOT NULL COMMENT '配置键',
  `config_value` longtext COMMENT '配置内容（JSON）',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站点配置';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `portal_config`
--

LOCK TABLES `portal_config` WRITE;
/*!40000 ALTER TABLE `portal_config` DISABLE KEYS */;
INSERT INTO `portal_config` VALUES ('portal_new_anime',NULL,'2025-11-19 00:23:00');
/*!40000 ALTER TABLE `portal_config` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tag`
--

DROP TABLE IF EXISTS `tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tag` (
  `id` bigint unsigned NOT NULL,
  `name` varchar(100) NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_tag_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='标签';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tag`
--

LOCK TABLES `tag` WRITE;
/*!40000 ALTER TABLE `tag` DISABLE KEYS */;
INSERT INTO `tag` VALUES (1986331603606302722,'校园','2025-11-06 15:15:33'),(1986331782501756930,'音乐','2025-11-06 15:16:16'),(1986331808305115137,'群像','2025-11-06 15:16:22'),(1986331900747575298,'日常','2025-11-06 15:16:44'),(1986331941235191809,'都市','2025-11-06 15:16:54'),(1986331984591712258,'穿越','2025-11-06 15:17:04'),(1986332017269534722,'奇幻','2025-11-06 15:17:12'),(1986332036068405250,'原创','2025-11-06 15:17:16'),(1986332061540413441,'改编','2025-11-06 15:17:22'),(1986332096931950593,'运动','2025-11-06 15:17:31'),(1986332112866111490,'青春','2025-11-06 15:17:35'),(1986332127747502081,'恋爱','2025-11-06 15:17:38'),(1986332142222045186,'百合','2025-11-06 15:17:42');
/*!40000 ALTER TABLE `tag` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user`
--

DROP TABLE IF EXISTS `user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user` (
  `uid` int NOT NULL AUTO_INCREMENT COMMENT '用户ID（初始值1000）',
  `role_id` int DEFAULT NULL COMMENT '管理人员id',
  `username` varchar(255) NOT NULL COMMENT '用户账号',
  `password` varchar(255) NOT NULL COMMENT '用户密码',
  `nickname` varchar(64) DEFAULT NULL COMMENT '用户昵称',
  `phone` varchar(100) DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱号',
  `gender` tinyint DEFAULT '2' COMMENT '性别 0女 1男 2未知',
  `avatar` varchar(500) DEFAULT NULL COMMENT '用户头像url',
  `background` varchar(500) DEFAULT NULL COMMENT '主页背景图url',
  `vip` tinyint DEFAULT '0' COMMENT '会员类型 0普通用户 1会员用户',
  `status` tinyint DEFAULT '1' COMMENT '状态 (0:禁用,1:正常)',
  `role` tinyint DEFAULT '0' COMMENT '角色类型 0普通用户 1管理员 2超级管理员',
  `ip_address` varchar(50) DEFAULT NULL COMMENT '记录注册IP',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `delete_time` datetime DEFAULT NULL COMMENT '注销时间',
  `last_login_time` datetime DEFAULT NULL COMMENT '记录最近登录时间',
  PRIMARY KEY (`uid`)
) ENGINE=InnoDB AUTO_INCREMENT=28 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户信息表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user`
--

LOCK TABLES `user` WRITE;
/*!40000 ALTER TABLE `user` DISABLE KEYS */;
INSERT INTO `user` VALUES (1,NULL,'baobao','$2a$10$NmRjCF8EeDpq3ooFMmn9qeBhKqQgZeUOl3l3YwdvNKxmF2yvqSCSu','bao','123321','1034452732@qq.com',2,'/avatars/0ade8d51-734a-46d5-85bc-cbd707baed54.png',NULL,1,1,0,NULL,'2025-09-25 00:03:22','2025-09-25 00:31:26',NULL,'2025-11-19 16:06:51'),(2,1,'root','$2a$10$KU/FD.E0KQLERGLIObHAqeWyBKQG5VpMVqtsJ58NWvPTr87dU0QCm','超级管理员',NULL,'1034452732@qq.com',2,'/avatars/6b8988ef-93cc-4b9a-9f03-a95b9f100a20.png',NULL,0,1,2,NULL,'2025-09-25 00:05:41','2025-09-25 00:08:43',NULL,'2025-10-23 23:56:15'),(3,NULL,'kirakira','$2a$10$vcTcUA3TVsq8em/KKHrUIeq5/mrUMsOOfurT62Anedp9P0MyYNaJG','kira','123123123','123@qq.com',1,'/avatars/c19245a2-5d25-4a9c-bb3d-16a7ddc4fa54.png',NULL,1,1,0,NULL,'2025-09-25 00:13:38','2025-09-25 00:24:40',NULL,'2025-10-23 23:41:14'),(27,NULL,'test_user2','$2a$10$BrbF7v2nbAL/BTV21bo6yePmOHxeAUxk3QhuCK/p4RmxocFhiTz9S','test_user12',NULL,'test_user@example.com',2,'/avatars/dca9bd96-2cf7-401e-8cd8-62c73fb0e845.png',NULL,0,1,0,NULL,'2025-09-28 10:25:46','2025-09-28 10:25:46',NULL,'2025-10-10 15:21:43');
/*!40000 ALTER TABLE `user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_action`
--

DROP TABLE IF EXISTS `user_action`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_action` (
  `id` bigint unsigned NOT NULL COMMENT '主键',
  `uid` bigint unsigned NOT NULL COMMENT '用户ID',
  `content_id` bigint unsigned NOT NULL COMMENT '内容ID',
  `content_type` tinyint unsigned NOT NULL COMMENT '内容类型',
  `action` tinyint unsigned NOT NULL COMMENT '1浏览 2点赞 3收藏 4订阅 5点踩 6分享 7进度',
  `value` bigint DEFAULT '0' COMMENT '附加值：进度秒/页码/章节等',
  `extra` json DEFAULT NULL COMMENT '额外信息',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_user_once` (`uid`,`content_id`,`content_type`,`action`),
  KEY `idx_user_recent` (`uid`,`created_at`),
  KEY `idx_content_action` (`content_id`,`content_type`,`action`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户行为统一表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_action`
--

LOCK TABLES `user_action` WRITE;
/*!40000 ALTER TABLE `user_action` DISABLE KEYS */;
/*!40000 ALTER TABLE `user_action` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `video`
--

DROP TABLE IF EXISTS `video`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `video` (
  `id` bigint unsigned NOT NULL COMMENT '= content.id',
  `source_type` tinyint unsigned NOT NULL COMMENT '1原创 2漫改 3小说改 4游戏改 5PV动画 6音乐PV 7其他',
  `series_type` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '0新作 1续作',
  `duration_seconds` int unsigned DEFAULT NULL,
  `resolution` varchar(32) DEFAULT NULL,
  `video_url` varchar(512) DEFAULT NULL,
  `status` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '0审核中 1已过审 2未通过 3已删除',
  `upload_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_video_status_time` (`status`,`upload_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='视频主表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `video`
--

LOCK TABLES `video` WRITE;
/*!40000 ALTER TABLE `video` DISABLE KEYS */;
INSERT INTO `video` VALUES (1982998744111861761,0,1,0,'','',1,'2025-10-28 10:34:02','2025-10-28 11:01:26',0);
/*!40000 ALTER TABLE `video` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `video_episode`
--

DROP TABLE IF EXISTS `video_episode`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `video_episode` (
  `id` bigint unsigned NOT NULL,
  `content_id` bigint unsigned NOT NULL COMMENT 'video.id / content.id',
  `ep_no` int unsigned NOT NULL COMMENT '集数，从1开始',
  `title` varchar(255) DEFAULT NULL,
  `duration_seconds` int unsigned DEFAULT NULL,
  `publish_time` datetime DEFAULT NULL,
  `status` tinyint unsigned NOT NULL DEFAULT '1',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_video_ep` (`content_id`,`ep_no`),
  KEY `idx_episode_content` (`content_id`,`publish_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='视频分集';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `video_episode`
--

LOCK TABLES `video_episode` WRITE;
/*!40000 ALTER TABLE `video_episode` DISABLE KEYS */;
INSERT INTO `video_episode` VALUES (1982999419013124097,1982998744111861761,1,'123',0,NULL,1,'2025-10-28 10:34:39','2025-10-28 10:34:38'),(1983133089866723329,1982998744111861761,2,'元祖！BanG Dream醬 - 第2集',0,NULL,1,'2025-10-28 19:25:48','2025-11-06 16:31:48'),(1986332352075657217,1982998744111861761,3,'aaaaaa',3,NULL,1,'2025-11-06 15:18:32','2025-11-06 15:18:42');
/*!40000 ALTER TABLE `video_episode` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `video_media`
--

DROP TABLE IF EXISTS `video_media`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `video_media` (
  `id` bigint unsigned NOT NULL,
  `content_id` bigint unsigned NOT NULL,
  `episode_id` bigint unsigned DEFAULT NULL,
  `quality` varchar(32) NOT NULL COMMENT '360p/720p/1080p/4K',
  `codec` varchar(32) DEFAULT NULL COMMENT 'H264/H265/AV1',
  `bitrate_kbps` int unsigned DEFAULT NULL,
  `url` varchar(512) NOT NULL,
  `size_bytes` bigint unsigned DEFAULT NULL,
  `status` tinyint unsigned NOT NULL DEFAULT '1',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_media_qc` (`episode_id`,`quality`,`codec`),
  KEY `idx_media_content` (`content_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='视频媒资';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `video_media`
--

LOCK TABLES `video_media` WRITE;
/*!40000 ALTER TABLE `video_media` DISABLE KEYS */;
INSERT INTO `video_media` VALUES (1982999449820286978,1982998744111861761,1982999419013124097,'1080P',NULL,NULL,'/videos/1982998744111861761/ep1/20251028103445_测试视频1.mp4',8466757,1,'2025-10-28 10:34:46'),(1982999458070482946,1982998744111861761,1982999419013124097,'1080P','',0,'/videos/1982998744111861761/ep1/20251028103445_测试视频1.mp4',NULL,1,'2025-10-28 10:34:48'),(1983133214563381249,1982998744111861761,1983133089866723329,'1080P',NULL,NULL,'/videos/1982998744111861761/ep2/20251028192617_测试视频1.mp4',8466757,1,'2025-10-28 19:26:18'),(1983133220062113793,1982998744111861761,1983133089866723329,'1080P','',0,'/videos/1982998744111861761/ep2/20251028192617_测试视频1.mp4',NULL,1,'2025-10-28 19:26:19'),(1986332396736606209,1982998744111861761,1986332352075657217,'1080P',NULL,NULL,'/videos/1982998744111861761/ep3/20251106151842_2D6E47218BB5C669A54FAE161AD28FFB.mp4',162342,1,'2025-11-06 15:18:42'),(1986332405112631298,1982998744111861761,1986332352075657217,'1080P','',0,'/videos/1982998744111861761/ep3/20251106151842_2D6E47218BB5C669A54FAE161AD28FFB.mp4',NULL,1,'2025-11-06 15:18:44');
/*!40000 ALTER TABLE `video_media` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2025-11-25 14:33:15
