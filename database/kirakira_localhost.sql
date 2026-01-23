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
-- Table structure for table `album`
--

DROP TABLE IF EXISTS `album`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `album` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '专辑ID',
  `title` varchar(255) NOT NULL COMMENT '专辑标题',
  `cover_url` varchar(512) DEFAULT NULL COMMENT '专辑封面URL',
  `description` varchar(1000) DEFAULT NULL COMMENT '专辑简介',
  `primary_artist_id` bigint unsigned DEFAULT NULL COMMENT '主艺人ID，关联person.id（可选）',
  `artist_name` varchar(255) DEFAULT NULL COMMENT '主艺人名称冗余（便于直接展示）',
  `release_date` date DEFAULT NULL COMMENT '发行日期',
  `total_tracks` int NOT NULL DEFAULT '0' COMMENT '曲目总数',
  `total_duration` int NOT NULL DEFAULT '0' COMMENT '总时长，单位秒',
  `region` varchar(64) DEFAULT NULL COMMENT '地区/语言，例如 JP, CN, EN',
  `label` varchar(255) DEFAULT NULL COMMENT '唱片公司/发行方',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '逻辑删除：0未删，1已删',
  PRIMARY KEY (`id`),
  KEY `idx_album_artist` (`primary_artist_id`),
  KEY `idx_album_title` (`title`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='专辑表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `album`
--

LOCK TABLES `album` WRITE;
/*!40000 ALTER TABLE `album` DISABLE KEYS */;
/*!40000 ALTER TABLE `album` ENABLE KEYS */;
UNLOCK TABLES;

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
INSERT INTO `anime` VALUES (1994798692373442562,'1231','123414','123124','2025-10-29','124',0,'1241',1,'2025-11-30 00:00:44','2025-11-30 00:00:44');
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
INSERT INTO `anime_detail` VALUES (1994798692373442562,'·13·12·2123123','12413','123124','124','124124','124u243','恋爱,奇幻,穿越');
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
INSERT INTO `comic` VALUES (1994057055615664130,0,1,1,'RIGHT_TO_LEFT','HORIZONTAL_FLIP','MANGA',1,'2025-11-27 22:53:45','2025-11-28 00:44:07',0);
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
INSERT INTO `comic_chapter` VALUES (1994084332512604161,1994057055615664130,1,'1',15,NULL,1,'2025-11-28 00:42:08','2025-11-28 00:44:07');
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
INSERT INTO `comic_page` VALUES (1994084830594592769,1994084332512604161,1,'/comics/1994057055615664130/1/葬送的芙莉莲_1_001.jpeg',836,1200,310060,'2025-11-28 00:44:07'),(1994084830594592770,1994084332512604161,2,'/comics/1994057055615664130/1/葬送的芙莉莲_1_002.jpeg',836,1200,302204,'2025-11-28 00:44:07'),(1994084830594592771,1994084332512604161,3,'/comics/1994057055615664130/1/葬送的芙莉莲_1_003.jpeg',919,1280,232132,'2025-11-28 00:44:07'),(1994084830594592772,1994084332512604161,4,'/comics/1994057055615664130/1/葬送的芙莉莲_1_004.jpeg',836,1200,277708,'2025-11-28 00:44:07'),(1994084830594592773,1994084332512604161,5,'/comics/1994057055615664130/1/葬送的芙莉莲_1_005.jpeg',836,1200,271640,'2025-11-28 00:44:07'),(1994084830594592774,1994084332512604161,6,'/comics/1994057055615664130/1/葬送的芙莉莲_1_006.jpeg',836,1200,283352,'2025-11-28 00:44:07'),(1994084830594592775,1994084332512604161,7,'/comics/1994057055615664130/1/葬送的芙莉莲_1_007.jpeg',836,1200,301372,'2025-11-28 00:44:07'),(1994084830594592776,1994084332512604161,8,'/comics/1994057055615664130/1/葬送的芙莉莲_1_008.jpeg',836,1200,276588,'2025-11-28 00:44:07'),(1994084830594592777,1994084332512604161,9,'/comics/1994057055615664130/1/葬送的芙莉莲_1_009.jpeg',836,1200,276520,'2025-11-28 00:44:07'),(1994084830594592778,1994084332512604161,10,'/comics/1994057055615664130/1/葬送的芙莉莲_1_010.jpeg',836,1200,291788,'2025-11-28 00:44:07'),(1994084830594592779,1994084332512604161,11,'/comics/1994057055615664130/1/葬送的芙莉莲_1_011.jpeg',836,1200,262240,'2025-11-28 00:44:07'),(1994084830594592780,1994084332512604161,12,'/comics/1994057055615664130/1/葬送的芙莉莲_1_012.jpeg',836,1200,253812,'2025-11-28 00:44:07'),(1994084830594592781,1994084332512604161,13,'/comics/1994057055615664130/1/葬送的芙莉莲_1_013.jpeg',836,1200,309408,'2025-11-28 00:44:07'),(1994084830594592782,1994084332512604161,14,'/comics/1994057055615664130/1/葬送的芙莉莲_1_014.jpeg',836,1200,316720,'2025-11-28 00:44:07'),(1994084830594592783,1994084332512604161,15,'/comics/1994057055615664130/1/葬送的芙莉莲_1_015.jpeg',836,1200,322592,'2025-11-28 00:44:07');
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
  `vip_only` tinyint(1) NOT NULL DEFAULT '0' COMMENT '会员专享',
  `price_points` int unsigned NOT NULL DEFAULT '0' COMMENT '点数价格',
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
INSERT INTO `content` VALUES (1994057055615664130,3,'葬送的芙莉莲','/covers/comic/20251127225344_葬送的芙莉莲.png',1,0,0,'2025-11-27 22:53:44','2025-11-27 22:53:44',0),(1994798692373442562,1,'123123','/covers/anime/20251130000044_123123.png',1,0,0,'2025-11-30 00:00:44','2025-11-30 00:00:44',0);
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
INSERT INTO `content_stats` VALUES (1994057055615664130,3,0,0,0,0,0,NULL),(1994798692373442562,1,0,0,0,0,0,NULL);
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
INSERT INTO `content_tag` VALUES (1994798692373442562,1986331984591712258,1),(1994798692373442562,1986332017269534722,1),(1994798692373442562,1986332127747502081,1);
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
-- Table structure for table `notify_event`
--

DROP TABLE IF EXISTS `notify_event`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notify_event` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '通知事件ID',
  `biz_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '业务类型：CONTENT_UPDATE/COMMENT_REPLY/COMMENT_LIKE/AT_ME/SYSTEM_ANNOUNCE/VIP_OPENED/VIP_EXPIRED 等',
  `actor_uid` bigint unsigned DEFAULT NULL COMMENT '触发者用户ID，系统通知为NULL',
  `target_type` tinyint unsigned NOT NULL COMMENT '目标类型：1内容 2评论 3用户 4系统',
  `target_id` bigint unsigned NOT NULL COMMENT '目标ID：content_id/comment_id/user_id等',
  `title` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '通知标题',
  `content` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '通知内容摘要',
  `payload` json DEFAULT NULL COMMENT '扩展信息：跳转参数、剧集号等',
  `level` tinyint unsigned DEFAULT '0' COMMENT '通知级别：0普通 1重要',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_biz_type_ctime` (`biz_type`,`create_time`),
  KEY `idx_target` (`target_type`,`target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知事件表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `notify_event`
--

LOCK TABLES `notify_event` WRITE;
/*!40000 ALTER TABLE `notify_event` DISABLE KEYS */;
/*!40000 ALTER TABLE `notify_event` ENABLE KEYS */;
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
  `tags` varchar(255) DEFAULT NULL,
  `description` text,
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
-- Table structure for table `pay_order`
--

DROP TABLE IF EXISTS `pay_order`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pay_order` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '内部订单ID',
  `order_no` varchar(64) NOT NULL COMMENT '业务订单号',
  `uid` bigint unsigned NOT NULL COMMENT '用户ID',
  `biz_type` varchar(32) NOT NULL COMMENT '业务类型：VIP/POINTS/CONTENT_UNLOCK',
  `biz_id` bigint unsigned DEFAULT NULL COMMENT '业务ID：vip_plan.id或content.id等',
  `amount_cent` int unsigned NOT NULL COMMENT '订单金额（分）',
  `currency` varchar(8) NOT NULL DEFAULT 'CNY' COMMENT '币种',
  `pay_channel` varchar(16) NOT NULL COMMENT '支付渠道：ALIPAY/WECHAT',
  `pay_status` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '0待支付 1已支付 2已关闭 3失败',
  `alipay_trade_no` varchar(64) DEFAULT NULL COMMENT '支付宝交易号',
  `notify_time` datetime DEFAULT NULL COMMENT '支付通知时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pay_order_no` (`order_no`),
  KEY `idx_pay_order_uid` (`uid`),
  KEY `idx_pay_order_biz` (`biz_type`,`biz_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='支付订单表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `pay_order`
--

LOCK TABLES `pay_order` WRITE;
/*!40000 ALTER TABLE `pay_order` DISABLE KEYS */;
/*!40000 ALTER TABLE `pay_order` ENABLE KEYS */;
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
-- Table structure for table `playlist`
--

DROP TABLE IF EXISTS `playlist`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `playlist` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '歌单ID',
  `title` varchar(255) NOT NULL COMMENT '歌单标题',
  `cover_url` varchar(512) DEFAULT NULL COMMENT '歌单封面图URL',
  `description` varchar(1000) DEFAULT NULL COMMENT '歌单简介',
  `owner_id` bigint unsigned DEFAULT NULL COMMENT '创建者用户ID，系统歌单可为NULL',
  `type` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '歌单类型：0系统歌单，1用户歌单，2专题榜单等',
  `is_public` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否公开：1公开，0私有',
  `tag_text` varchar(255) DEFAULT NULL COMMENT '标签文本（可存“日语ACG,摇滚”等）',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0正常，1下架/禁用',
  `play_count` bigint unsigned NOT NULL DEFAULT '0' COMMENT '歌单被播放次数聚合（可选）',
  `favorite_count` bigint unsigned NOT NULL DEFAULT '0' COMMENT '歌单被收藏次数（可选）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '逻辑删除标记：0未删除，1已删除',
  PRIMARY KEY (`id`),
  KEY `idx_playlist_owner` (`owner_id`),
  KEY `idx_playlist_type_public` (`type`,`is_public`),
  KEY `idx_playlist_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='音乐歌单表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `playlist`
--

LOCK TABLES `playlist` WRITE;
/*!40000 ALTER TABLE `playlist` DISABLE KEYS */;
/*!40000 ALTER TABLE `playlist` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `playlist_track`
--

DROP TABLE IF EXISTS `playlist_track`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `playlist_track` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `playlist_id` bigint unsigned NOT NULL COMMENT '歌单ID，关联playlist.id',
  `content_id` bigint unsigned NOT NULL COMMENT '内容ID，关联content.id（音乐类型）',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '在歌单中的排序序号，从0或1开始',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入歌单时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_playlist_content` (`playlist_id`,`content_id`),
  KEY `idx_playlist_sort` (`playlist_id`,`sort_order`),
  KEY `idx_playlisttrack_content` (`content_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='歌单-曲目关系表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `playlist_track`
--

LOCK TABLES `playlist_track` WRITE;
/*!40000 ALTER TABLE `playlist_track` DISABLE KEYS */;
/*!40000 ALTER TABLE `playlist_track` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `points_log`
--

DROP TABLE IF EXISTS `points_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `points_log` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `uid` bigint unsigned NOT NULL COMMENT '用户ID',
  `change_type` varchar(32) NOT NULL COMMENT '变化类型：RECHARGE/SPEND/BONUS等',
  `change_points` int NOT NULL COMMENT '变更点数，可正可负',
  `balance_after` int unsigned NOT NULL COMMENT '变更后的余额',
  `ref_order_no` varchar(64) DEFAULT NULL COMMENT '关联订单号',
  `ref_content_id` bigint unsigned DEFAULT NULL COMMENT '关联内容ID',
  `remark` varchar(128) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_points_log_uid` (`uid`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='点数变更流水';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `points_log`
--

LOCK TABLES `points_log` WRITE;
/*!40000 ALTER TABLE `points_log` DISABLE KEYS */;
/*!40000 ALTER TABLE `points_log` ENABLE KEYS */;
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
  `vip_expire_time` datetime DEFAULT NULL COMMENT '会员到期时间',
  `points_balance` int unsigned NOT NULL DEFAULT '0' COMMENT '点数余额',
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
INSERT INTO `user` VALUES (1,NULL,'baobao','$2a$10$NmRjCF8EeDpq3ooFMmn9qeBhKqQgZeUOl3l3YwdvNKxmF2yvqSCSu','bao','123321','1034452732@qq.com',2,'/avatars/0ade8d51-734a-46d5-85bc-cbd707baed54.png',NULL,1,NULL,0,1,0,NULL,'2025-09-25 00:03:22','2025-09-25 00:31:26',NULL,'2025-12-15 14:21:59'),(2,1,'root','$2a$10$KU/FD.E0KQLERGLIObHAqeWyBKQG5VpMVqtsJ58NWvPTr87dU0QCm','超级管理员',NULL,'1034452732@qq.com',2,'/avatars/6b8988ef-93cc-4b9a-9f03-a95b9f100a20.png',NULL,0,NULL,0,1,2,NULL,'2025-09-25 00:05:41','2025-09-25 00:08:43',NULL,'2025-10-23 23:56:15'),(3,NULL,'kirakira','$2a$10$vcTcUA3TVsq8em/KKHrUIeq5/mrUMsOOfurT62Anedp9P0MyYNaJG','kira','123123123','123@qq.com',1,'/avatars/c19245a2-5d25-4a9c-bb3d-16a7ddc4fa54.png',NULL,1,NULL,0,1,0,NULL,'2025-09-25 00:13:38','2025-09-25 00:24:40',NULL,'2025-10-23 23:41:14'),(27,NULL,'test_user2','$2a$10$BrbF7v2nbAL/BTV21bo6yePmOHxeAUxk3QhuCK/p4RmxocFhiTz9S','test_user12',NULL,'test_user@example.com',2,'/avatars/dca9bd96-2cf7-401e-8cd8-62c73fb0e845.png',NULL,0,NULL,0,1,0,NULL,'2025-09-28 10:25:46','2025-09-28 10:25:46',NULL,'2025-10-10 15:21:43');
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
-- Table structure for table `user_notify_inbox`
--

DROP TABLE IF EXISTS `user_notify_inbox`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_notify_inbox` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '收件箱记录ID',
  `notify_id` bigint unsigned NOT NULL COMMENT '通知事件ID',
  `uid` bigint unsigned NOT NULL COMMENT '接收通知的用户ID',
  `category` tinyint unsigned NOT NULL COMMENT '通知大类：1内容更新 2互动 3系统',
  `is_read` tinyint(1) DEFAULT '0' COMMENT '是否已读：0未读 1已读',
  `is_archived` tinyint(1) DEFAULT '0' COMMENT '是否归档：0否 1是',
  `is_deleted` tinyint(1) DEFAULT '0' COMMENT '是否逻辑删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '入箱时间',
  `read_time` datetime DEFAULT NULL COMMENT '阅读时间',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_uid_unread` (`uid`,`is_read`,`is_deleted`,`create_time`),
  KEY `idx_uid_category` (`uid`,`category`,`create_time`),
  KEY `idx_notify_id` (`notify_id`),
  CONSTRAINT `fk_user_notify_inbox_notify` FOREIGN KEY (`notify_id`) REFERENCES `notify_event` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户通知收件箱';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_notify_inbox`
--

LOCK TABLES `user_notify_inbox` WRITE;
/*!40000 ALTER TABLE `user_notify_inbox` DISABLE KEYS */;
/*!40000 ALTER TABLE `user_notify_inbox` ENABLE KEYS */;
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
/*!40000 ALTER TABLE `video_media` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `vip_plan`
--

DROP TABLE IF EXISTS `vip_plan`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `vip_plan` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '套餐ID',
  `code` varchar(32) NOT NULL COMMENT '业务编码',
  `name` varchar(64) NOT NULL COMMENT '套餐名称',
  `duration_days` int unsigned NOT NULL COMMENT '有效时长（天）',
  `price_cent` int unsigned NOT NULL COMMENT '价格（分）',
  `bonus_points` int unsigned NOT NULL DEFAULT '0' COMMENT '赠送点数',
  `status` tinyint unsigned NOT NULL DEFAULT '1' COMMENT '1启用 0停用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vip_plan_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员套餐配置';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `vip_plan`
--

LOCK TABLES `vip_plan` WRITE;
/*!40000 ALTER TABLE `vip_plan` DISABLE KEYS */;
/*!40000 ALTER TABLE `vip_plan` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2025-12-20 21:31:21

-- ----------------------------
-- Table structure for home_page_config
-- ----------------------------
DROP TABLE IF EXISTS `home_page_config`;
CREATE TABLE `home_page_config` (
  `id` bigint(20) NOT NULL,
  `version` bigint(20) DEFAULT NULL,
  `status` varchar(32) DEFAULT NULL,
  `payload_json` longtext,
  `created_at` datetime DEFAULT NULL,
  `updated_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
