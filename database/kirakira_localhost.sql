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
INSERT INTO `anime` VALUES (1994798692373442562,'1231','123414','123124','2025-10-29','124',0,'1241',1,'2025-11-30 00:00:44','2025-11-30 00:00:44'),(2016203786226552833,'邦多利！','バンドリ！','BanG Dream!','2017-01-21','日本',0,'TV',2,'2026-01-28 01:36:57','2026-01-28 01:38:26');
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
INSERT INTO `anime_detail` VALUES (1994798692373442562,'·13·12·2123123','12413','123124','124','124124','124u243','恋爱,奇幻,穿越'),(2016203786226552833,'我曾經一直在追尋那種小時候的仰望星空之時聽到的，像「星之鼓動」那樣的，一閃一閃，扣動心弦的東西。剛上高中的某一天，在舊當鋪的倉庫裡，和「星型的吉他」相遇之時，那種心動的感覺，讓我一直封在心底的情感瞬間迸發。和同樣在尋找閃閃發光的地方的四名少女一起。一個人演奏不出來的聲音，五個人的話一定可以。我們絕對要在這裡，在這裡進行演出！','大槻敦史','ISSEN','BanG Dream! Project','','','校园,音乐,日常');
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
INSERT INTO `comic` VALUES (1994057055615664130,0,1,1,'RIGHT_TO_LEFT','HORIZONTAL_FLIP','MANGA',1,'2025-11-27 22:53:45','2025-12-22 09:04:26',0);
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
INSERT INTO `comic_chapter` VALUES (2002679951103696898,1994057055615664130,1,'第一章',131,NULL,1,'2025-12-21 17:58:03','2025-12-22 09:04:26');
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
INSERT INTO `comic_page` VALUES (2002908051456491522,2002679951103696898,1,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_001.jpeg',836,1200,310060,'2025-12-22 09:04:26'),(2002908051456491523,2002679951103696898,2,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_002.jpeg',836,1200,302204,'2025-12-22 09:04:26'),(2002908051456491524,2002679951103696898,3,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_003.jpeg',919,1280,232132,'2025-12-22 09:04:26'),(2002908051456491525,2002679951103696898,4,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_004.jpeg',836,1200,277708,'2025-12-22 09:04:26'),(2002908051456491526,2002679951103696898,5,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_005.jpeg',836,1200,271640,'2025-12-22 09:04:26'),(2002908051456491527,2002679951103696898,6,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_006.jpeg',836,1200,283352,'2025-12-22 09:04:26'),(2002908051456491528,2002679951103696898,7,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_007.jpeg',836,1200,301372,'2025-12-22 09:04:26'),(2002908051456491529,2002679951103696898,8,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_008.jpeg',836,1200,276588,'2025-12-22 09:04:26'),(2002908051456491530,2002679951103696898,9,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_009.jpeg',836,1200,276520,'2025-12-22 09:04:26'),(2002908051456491531,2002679951103696898,10,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_010.jpeg',836,1200,291788,'2025-12-22 09:04:26'),(2002908051456491532,2002679951103696898,11,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_011.jpeg',836,1200,262240,'2025-12-22 09:04:26'),(2002908051456491533,2002679951103696898,12,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_012.jpeg',836,1200,253812,'2025-12-22 09:04:26'),(2002908051456491534,2002679951103696898,13,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_013.jpeg',836,1200,309408,'2025-12-22 09:04:26'),(2002908051456491535,2002679951103696898,14,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_014.jpeg',836,1200,316720,'2025-12-22 09:04:26'),(2002908051456491536,2002679951103696898,15,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_015.jpeg',836,1200,322592,'2025-12-22 09:04:26'),(2002908051456491537,2002679951103696898,16,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_016.jpeg',836,1200,278180,'2025-12-22 09:04:26'),(2002908051456491538,2002679951103696898,17,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_017.jpeg',836,1200,223580,'2025-12-22 09:04:26'),(2002908051456491539,2002679951103696898,18,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_018.jpeg',836,1200,279452,'2025-12-22 09:04:26'),(2002908051456491540,2002679951103696898,19,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_019.jpeg',836,1200,256648,'2025-12-22 09:04:26'),(2002908051456491541,2002679951103696898,20,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_020.jpeg',836,1200,272428,'2025-12-22 09:04:26'),(2002908051456491542,2002679951103696898,21,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_021.jpeg',836,1200,254736,'2025-12-22 09:04:26'),(2002908051456491543,2002679951103696898,22,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_022.jpeg',836,1200,252624,'2025-12-22 09:04:26'),(2002908051456491544,2002679951103696898,23,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_023.jpeg',836,1200,332924,'2025-12-22 09:04:26'),(2002908051456491545,2002679951103696898,24,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_024.jpeg',836,1200,353788,'2025-12-22 09:04:26'),(2002908051456491546,2002679951103696898,25,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_025.jpeg',918,1280,314584,'2025-12-22 09:04:26'),(2002908051456491547,2002679951103696898,26,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_026.jpeg',836,1200,281268,'2025-12-22 09:04:26'),(2002908051456491548,2002679951103696898,27,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_027.jpeg',836,1200,310384,'2025-12-22 09:04:26'),(2002908051456491549,2002679951103696898,28,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_028.jpeg',836,1200,262752,'2025-12-22 09:04:26'),(2002908051456491550,2002679951103696898,29,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_029.jpeg',836,1200,220228,'2025-12-22 09:04:26'),(2002908051456491551,2002679951103696898,30,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_030.jpeg',836,1200,270832,'2025-12-22 09:04:26'),(2002908051456491552,2002679951103696898,31,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_031.jpeg',836,1200,237196,'2025-12-22 09:04:26'),(2002908051456491553,2002679951103696898,32,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_032.jpeg',836,1200,235960,'2025-12-22 09:04:26'),(2002908051456491554,2002679951103696898,33,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_033.jpeg',836,1200,262984,'2025-12-22 09:04:26'),(2002908051456491555,2002679951103696898,34,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_034.jpeg',832,1200,246576,'2025-12-22 09:04:26'),(2002908051456491556,2002679951103696898,35,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_035.jpeg',836,1200,249768,'2025-12-22 09:04:26'),(2002908051456491557,2002679951103696898,36,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_036.jpeg',836,1200,298328,'2025-12-22 09:04:26'),(2002908051456491558,2002679951103696898,37,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_037.jpeg',696,904,68236,'2025-12-22 09:04:26'),(2002908051456491559,2002679951103696898,38,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_038.jpeg',836,1200,261668,'2025-12-22 09:04:26'),(2002908051456491560,2002679951103696898,39,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_039.jpeg',836,1200,309704,'2025-12-22 09:04:26'),(2002908051456491561,2002679951103696898,40,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_040.jpeg',836,1200,255216,'2025-12-22 09:04:26'),(2002908051456491562,2002679951103696898,41,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_041.jpeg',836,1200,265868,'2025-12-22 09:04:26'),(2002908051456491563,2002679951103696898,42,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_042.jpeg',836,1200,241984,'2025-12-22 09:04:26'),(2002908051456491564,2002679951103696898,43,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_043.jpeg',836,1200,232172,'2025-12-22 09:04:26'),(2002908051456491565,2002679951103696898,44,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_044.jpeg',836,1200,226952,'2025-12-22 09:04:26'),(2002908051456491566,2002679951103696898,45,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_045.jpeg',836,1200,246376,'2025-12-22 09:04:26'),(2002908051456491567,2002679951103696898,46,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_046.jpeg',836,1200,222896,'2025-12-22 09:04:26'),(2002908051456491568,2002679951103696898,47,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_047.jpeg',836,1200,241980,'2025-12-22 09:04:26'),(2002908051456491569,2002679951103696898,48,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_048.jpeg',812,1200,180396,'2025-12-22 09:04:26'),(2002908051456491570,2002679951103696898,49,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_049.jpeg',836,1200,258992,'2025-12-22 09:04:26'),(2002908051456491571,2002679951103696898,50,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_050.jpeg',832,1200,214456,'2025-12-22 09:04:26'),(2002908051456491572,2002679951103696898,51,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_051.jpeg',836,1200,276720,'2025-12-22 09:04:26'),(2002908051456491573,2002679951103696898,52,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_052.jpeg',836,1200,371540,'2025-12-22 09:04:26'),(2002908051456491574,2002679951103696898,53,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_053.jpeg',836,1200,306684,'2025-12-22 09:04:26'),(2002908051456491575,2002679951103696898,54,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_054.jpeg',836,1200,273436,'2025-12-22 09:04:26'),(2002908051456491576,2002679951103696898,55,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_055.jpeg',836,1200,260536,'2025-12-22 09:04:26'),(2002908051456491577,2002679951103696898,56,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_056.jpeg',836,1200,337220,'2025-12-22 09:04:26'),(2002908051456491578,2002679951103696898,57,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_057.jpeg',835,1200,291912,'2025-12-22 09:04:26'),(2002908051456491579,2002679951103696898,58,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_058.jpeg',836,1200,250872,'2025-12-22 09:04:26'),(2002908051456491580,2002679951103696898,59,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_059.jpeg',836,1200,270956,'2025-12-22 09:04:26'),(2002908051456491581,2002679951103696898,60,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_060.jpeg',836,1200,331508,'2025-12-22 09:04:26'),(2002908051456491582,2002679951103696898,61,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_061.jpeg',836,1200,286224,'2025-12-22 09:04:26'),(2002908051456491583,2002679951103696898,62,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_062.jpeg',836,1200,267704,'2025-12-22 09:04:26'),(2002908051456491584,2002679951103696898,63,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_063.jpeg',836,1200,349680,'2025-12-22 09:04:26'),(2002908051456491585,2002679951103696898,64,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_064.jpeg',836,1200,260528,'2025-12-22 09:04:26'),(2002908051456491586,2002679951103696898,65,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_065.jpeg',836,1200,244784,'2025-12-22 09:04:26'),(2002908051456491587,2002679951103696898,66,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_066.jpeg',836,1200,217208,'2025-12-22 09:04:26'),(2002908051456491588,2002679951103696898,67,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_067.jpeg',836,1200,254984,'2025-12-22 09:04:26'),(2002908051456491589,2002679951103696898,68,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_068.jpeg',836,1200,280208,'2025-12-22 09:04:26'),(2002908051456491590,2002679951103696898,69,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_069.jpeg',836,1200,258696,'2025-12-22 09:04:26'),(2002908051456491591,2002679951103696898,70,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_070.jpeg',836,1200,266160,'2025-12-22 09:04:26'),(2002908051456491592,2002679951103696898,71,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_071.jpeg',836,1200,316280,'2025-12-22 09:04:26'),(2002908051456491593,2002679951103696898,72,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_072.jpeg',836,1200,237000,'2025-12-22 09:04:26'),(2002908051456491594,2002679951103696898,73,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_073.jpeg',836,1200,261668,'2025-12-22 09:04:26'),(2002908051456491595,2002679951103696898,74,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_074.jpeg',836,1200,307496,'2025-12-22 09:04:26'),(2002908051456491596,2002679951103696898,75,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_075.jpeg',836,1200,356868,'2025-12-22 09:04:26'),(2002908051456491597,2002679951103696898,76,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_076.jpeg',836,1200,294028,'2025-12-22 09:04:26'),(2002908051456491598,2002679951103696898,77,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_077.jpeg',836,1200,275080,'2025-12-22 09:04:26'),(2002908051456491599,2002679951103696898,78,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_078.jpeg',836,1200,295776,'2025-12-22 09:04:26'),(2002908051456491600,2002679951103696898,79,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_079.jpeg',836,1200,372168,'2025-12-22 09:04:26'),(2002908051456491601,2002679951103696898,80,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_080.jpeg',836,1200,275896,'2025-12-22 09:04:26'),(2002908051456491602,2002679951103696898,81,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_081.jpeg',836,1200,315652,'2025-12-22 09:04:26'),(2002908051456491603,2002679951103696898,82,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_082.jpeg',836,1200,306468,'2025-12-22 09:04:26'),(2002908051456491604,2002679951103696898,83,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_083.jpeg',836,1200,336748,'2025-12-22 09:04:26'),(2002908051456491605,2002679951103696898,84,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_084.jpeg',836,1200,302532,'2025-12-22 09:04:26'),(2002908051456491606,2002679951103696898,85,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_085.jpeg',836,1200,293060,'2025-12-22 09:04:26'),(2002908051456491607,2002679951103696898,86,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_086.jpeg',834,1200,227224,'2025-12-22 09:04:26'),(2002908051456491608,2002679951103696898,87,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_087.jpeg',836,1200,218320,'2025-12-22 09:04:26'),(2002908051456491609,2002679951103696898,88,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_088.jpeg',836,1200,302040,'2025-12-22 09:04:26'),(2002908051456491610,2002679951103696898,89,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_089.jpeg',836,1200,311908,'2025-12-22 09:04:26'),(2002908051456491611,2002679951103696898,90,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_090.jpeg',836,1200,337500,'2025-12-22 09:04:26'),(2002908051456491612,2002679951103696898,91,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_091.jpeg',836,1200,294864,'2025-12-22 09:04:26'),(2002908051456491613,2002679951103696898,92,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_092.jpeg',836,1200,194176,'2025-12-22 09:04:26'),(2002908051456491614,2002679951103696898,93,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_093.jpeg',836,1200,217324,'2025-12-22 09:04:26'),(2002908051456491615,2002679951103696898,94,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_094.jpeg',836,1200,325096,'2025-12-22 09:04:26'),(2002908051456491616,2002679951103696898,95,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_095.jpeg',836,1200,298516,'2025-12-22 09:04:26'),(2002908051456491617,2002679951103696898,96,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_096.jpeg',836,1200,346128,'2025-12-22 09:04:26'),(2002908051456491618,2002679951103696898,97,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_097.jpeg',836,1200,283060,'2025-12-22 09:04:26'),(2002908051456491619,2002679951103696898,98,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_098.jpeg',836,1200,315128,'2025-12-22 09:04:26'),(2002908051456491620,2002679951103696898,99,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_099.jpeg',836,1200,343064,'2025-12-22 09:04:26'),(2002908051456491621,2002679951103696898,100,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_100.jpeg',836,1200,337180,'2025-12-22 09:04:26'),(2002908051456491622,2002679951103696898,101,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_101.jpeg',836,1200,255544,'2025-12-22 09:04:26'),(2002908051456491623,2002679951103696898,102,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_102.jpeg',836,1200,250500,'2025-12-22 09:04:26'),(2002908051456491624,2002679951103696898,103,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_103.jpeg',836,1200,316732,'2025-12-22 09:04:26'),(2002908051456491625,2002679951103696898,104,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_104.jpeg',836,1200,255504,'2025-12-22 09:04:26'),(2002908051456491626,2002679951103696898,105,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_105.jpeg',836,1200,279332,'2025-12-22 09:04:26'),(2002908051456491627,2002679951103696898,106,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_106.jpeg',836,1200,381752,'2025-12-22 09:04:26'),(2002908051456491628,2002679951103696898,107,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_107.jpeg',836,1200,329400,'2025-12-22 09:04:26'),(2002908051456491629,2002679951103696898,108,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_108.jpeg',836,1200,261668,'2025-12-22 09:04:26'),(2002908051456491630,2002679951103696898,109,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_109.jpeg',836,1200,313828,'2025-12-22 09:04:26'),(2002908051456491631,2002679951103696898,110,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_110.jpeg',836,1200,289000,'2025-12-22 09:04:26'),(2002908051456491632,2002679951103696898,111,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_111.jpeg',836,1200,291096,'2025-12-22 09:04:26'),(2002908051456491633,2002679951103696898,112,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_112.jpeg',836,1200,269380,'2025-12-22 09:04:26'),(2002908051456491634,2002679951103696898,113,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_113.jpeg',836,1200,269100,'2025-12-22 09:04:26'),(2002908051456491635,2002679951103696898,114,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_114.jpeg',836,1200,268276,'2025-12-22 09:04:26'),(2002908051456491636,2002679951103696898,115,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_115.jpeg',836,1200,318024,'2025-12-22 09:04:26'),(2002908051456491637,2002679951103696898,116,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_116.jpeg',960,1280,55244,'2025-12-22 09:04:26'),(2002908051456491638,2002679951103696898,117,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_117.jpeg',836,1200,284704,'2025-12-22 09:04:26'),(2002908051456491639,2002679951103696898,118,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_118.jpeg',836,1200,283172,'2025-12-22 09:04:26'),(2002908051456491640,2002679951103696898,119,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_119.jpeg',836,1200,282676,'2025-12-22 09:04:26'),(2002908051456491641,2002679951103696898,120,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_120.jpeg',836,1200,284288,'2025-12-22 09:04:26'),(2002908051456491642,2002679951103696898,121,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_121.jpeg',836,1200,262084,'2025-12-22 09:04:26'),(2002908051456491643,2002679951103696898,122,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_122.jpeg',836,1200,283136,'2025-12-22 09:04:26'),(2002908051456491644,2002679951103696898,123,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_123.jpeg',836,1200,284752,'2025-12-22 09:04:26'),(2002908051456491645,2002679951103696898,124,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_124.jpeg',836,1200,263168,'2025-12-22 09:04:26'),(2002908051456491646,2002679951103696898,125,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_125.jpeg',836,1200,293308,'2025-12-22 09:04:26'),(2002908051456491647,2002679951103696898,126,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_126.jpeg',836,1200,237304,'2025-12-22 09:04:26'),(2002908051456491648,2002679951103696898,127,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_127.jpeg',836,1200,301272,'2025-12-22 09:04:26'),(2002908051456491649,2002679951103696898,128,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_128.jpeg',836,1200,261668,'2025-12-22 09:04:26'),(2002908051456491650,2002679951103696898,129,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_129.jpeg',850,1200,194104,'2025-12-22 09:04:26'),(2002908051456491651,2002679951103696898,130,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_130.jpeg',777,1200,216236,'2025-12-22 09:04:26'),(2002908051456491652,2002679951103696898,131,'/comics/1994057055615664130/1/葬送的芙莉莲_第一章_131.jpeg',832,1136,240000,'2025-12-22 09:04:26');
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
INSERT INTO `comment` VALUES (2015063517464694785,1,2002676140196831233,1,NULL,'123',0,0,0,0,'2026-01-24 22:05:55','2026-01-24 22:06:07',0);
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
INSERT INTO `comment_stats` VALUES (2015063517464694785,0,0,NULL);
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
INSERT INTO `content` VALUES (1994057055615664130,3,'葬送的芙莉莲','/covers/comic/20251127225344_葬送的芙莉莲.png',1,0,0,'2025-11-27 22:53:44','2025-11-27 22:53:44',0),(1994798692373442562,1,'123123','/covers/anime/20251130000044_123123.png',1,0,0,'2025-11-30 00:00:44','2025-11-30 00:00:44',0),(2016203786226552833,1,'BanG Dream!第一季','/media/cover/anime/20260128/20260128013656_BanG_Dream!第一季.png',1,0,0,'2026-01-28 01:36:56','2026-01-28 01:38:55',0);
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
INSERT INTO `content_stats` VALUES (1994057055615664130,3,0,0,0,0,0,NULL),(1994798692373442562,1,0,1,1,0,1,NULL),(1994798692373442600,1,0,1,0,0,0,NULL),(2016203786226552833,1,0,0,0,0,0,NULL);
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
INSERT INTO `content_tag` VALUES (1994798692373442562,1986331984591712258,1),(1994798692373442562,1986332017269534722,1),(1994798692373442562,1986332127747502081,1),(2016203786226552833,1986331603606302722,1),(2016203786226552833,1986331782501756930,1),(2016203786226552833,1986331900747575298,1);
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
-- Table structure for table `home_page_config`
--

DROP TABLE IF EXISTS `home_page_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `home_page_config` (
  `id` bigint unsigned NOT NULL COMMENT '主键（雪花ID/业务生成）',
  `version` int NOT NULL DEFAULT '1' COMMENT '配置版本号',
  `status` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '状态：0草稿 1发布',
  `payload_json` json DEFAULT NULL COMMENT '首页配置JSON',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status_updated` (`status`,`updated_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='首页配置表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `home_page_config`
--

LOCK TABLES `home_page_config` WRITE;
/*!40000 ALTER TABLE `home_page_config` DISABLE KEYS */;
INSERT INTO `home_page_config` VALUES (1,1,0,'{}','2026-01-28 02:15:51','2026-01-28 02:15:51');
/*!40000 ALTER TABLE `home_page_config` ENABLE KEYS */;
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
INSERT INTO `user` VALUES (1,NULL,'baobao','$2a$10$NmRjCF8EeDpq3ooFMmn9qeBhKqQgZeUOl3l3YwdvNKxmF2yvqSCSu','bao','123321','1034452732@qq.com',2,'/avatars/0ade8d51-734a-46d5-85bc-cbd707baed54.png',NULL,1,NULL,0,1,0,NULL,'2025-09-25 00:03:22','2025-09-25 00:31:26',NULL,'2026-01-28 01:15:17'),(2,1,'root','$2a$10$KU/FD.E0KQLERGLIObHAqeWyBKQG5VpMVqtsJ58NWvPTr87dU0QCm','超级管理员',NULL,'1034452732@qq.com',2,'/avatars/6b8988ef-93cc-4b9a-9f03-a95b9f100a20.png',NULL,0,NULL,0,1,2,NULL,'2025-09-25 00:05:41','2025-09-25 00:08:43',NULL,'2025-10-23 23:56:15'),(3,NULL,'kirakira','$2a$10$vcTcUA3TVsq8em/KKHrUIeq5/mrUMsOOfurT62Anedp9P0MyYNaJG','kira','123123123','123@qq.com',1,'/avatars/c19245a2-5d25-4a9c-bb3d-16a7ddc4fa54.png',NULL,1,NULL,0,1,0,NULL,'2025-09-25 00:13:38','2025-09-25 00:24:40',NULL,'2025-10-23 23:41:14'),(27,NULL,'test_user2','$2a$10$BrbF7v2nbAL/BTV21bo6yePmOHxeAUxk3QhuCK/p4RmxocFhiTz9S','test_user12',NULL,'test_user@example.com',2,'/avatars/dca9bd96-2cf7-401e-8cd8-62c73fb0e845.png',NULL,0,NULL,0,1,0,NULL,'2025-09-28 10:25:46','2025-09-28 10:25:46',NULL,'2025-10-10 15:21:43');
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
INSERT INTO `user_action` VALUES (2014661712574492674,1,1994798692373442600,1,2,0,NULL,'2026-01-23 19:29:18'),(2015063590374281218,1,1994798692373442562,1,2,0,NULL,'2026-01-24 22:06:13'),(2015114837332713474,1,1994798692373442562,1,4,0,NULL,'2026-01-25 01:29:51'),(2015323490954338306,1,1994798692373442562,1,3,0,NULL,'2026-01-25 15:18:58');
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
-- Table structure for table `user_watch_event`
--

DROP TABLE IF EXISTS `user_watch_event`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_watch_event` (
  `id` bigint unsigned NOT NULL COMMENT '主键（应用侧生成：雪花/ULID）',
  `uid` bigint unsigned NOT NULL COMMENT '用户ID',
  `content_id` bigint unsigned NOT NULL COMMENT '内容ID（对应content.id）',
  `content_type` tinyint unsigned NOT NULL COMMENT '内容类型：1视频 2漫画 3小说 4游戏 5音乐 6番剧',
  `unit_type` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '子单元类型：0无 1剧集/分P 2漫画话/章 3小说章 4音轨等',
  `unit_id` bigint unsigned NOT NULL DEFAULT '0' COMMENT '子单元ID（如episodeId/chapterId/trackId；无则0）',
  `view_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '观看时间点（用于历史时间线）',
  `progress` int unsigned NOT NULL DEFAULT '0' COMMENT '观看/阅读进度（秒/页码/字节偏移等，按unit_type约定）',
  `played` int unsigned NOT NULL DEFAULT '0' COMMENT '本次播放/停留时长（秒，可选但对推荐/风控有价值）',
  `source` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '来源：0未知 1Web 2App 3小程序等',
  `extra` json DEFAULT NULL COMMENT '扩展信息：清晰度、倍速、referer、UA、IP等',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '用户侧删除/隐藏历史（软删）',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_uid_viewat` (`uid`,`view_at`),
  KEY `idx_uid_content_last` (`uid`,`content_type`,`content_id`,`view_at`),
  KEY `idx_unit_last` (`unit_type`,`unit_id`,`view_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户观看历史事件（时间线）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_watch_event`
--

LOCK TABLES `user_watch_event` WRITE;
/*!40000 ALTER TABLE `user_watch_event` DISABLE KEYS */;
INSERT INTO `user_watch_event` VALUES (2015698751772221442,1,1994798692373442562,1,0,0,'2026-01-26 16:10:07',0,0,1,'{\"episodeId\": \"2002676140196831233\", \"episodeNo\": 1, \"episodeTitle\": \"第一集\"}',0,'2026-01-26 16:10:07'),(2015698792607965186,1,1994798692373442562,1,0,0,'2026-01-26 16:10:17',0,0,1,'{\"episodeId\": \"2002676140196831233\", \"episodeNo\": 1, \"episodeTitle\": \"第一集\"}',0,'2026-01-26 16:10:17'),(2015699417030778882,1,1994798692373442562,1,0,0,'2026-01-26 16:12:46',0,0,1,'{\"episodeId\": \"2002676140196831233\", \"episodeNo\": 1, \"episodeTitle\": \"第一集\"}',0,'2026-01-26 16:12:46'),(2015810943838359553,1,1994798692373442562,1,0,0,'2026-01-26 23:35:56',0,0,1,'{\"episodeId\": \"2002676140196831233\", \"episodeNo\": 1, \"episodeTitle\": \"第一集\"}',0,'2026-01-26 23:35:56'),(2015810996145524737,1,1994798692373442562,1,0,0,'2026-01-26 23:36:08',0,0,1,'{\"episodeId\": \"2002676140196831233\", \"episodeNo\": 1, \"episodeTitle\": \"第一集\"}',0,'2026-01-26 23:36:08'),(2015811039057448962,1,1994798692373442562,1,0,0,'2026-01-26 23:36:18',0,0,1,'{\"episodeId\": \"2002676140196831233\", \"episodeNo\": 1, \"episodeTitle\": \"第一集\"}',0,'2026-01-26 23:36:18'),(2015811794984275970,1,1994798692373442562,1,0,0,'2026-01-26 23:39:19',0,0,1,'{\"episodeId\": \"2002676140196831233\", \"episodeNo\": 1, \"episodeTitle\": \"第一集\"}',0,'2026-01-26 23:39:19'),(2015811859115184129,1,1994798692373442562,1,0,0,'2026-01-26 23:39:34',0,0,1,'{\"episodeId\": \"2002676140196831233\", \"episodeNo\": 1, \"episodeTitle\": \"第一集\"}',0,'2026-01-26 23:39:34'),(2015811892132745218,1,1994057055615664130,3,0,0,'2026-01-26 23:39:42',1,0,1,'{\"chapterId\": \"2002679951103696898\", \"chapterIndex\": 1, \"chapterTitle\": \"第一章\"}',0,'2026-01-26 23:39:42'),(2016198409980268546,1,1994798692373442562,1,0,0,'2026-01-28 01:15:35',0,0,1,'{\"episodeId\": \"2002676140196831233\", \"episodeNo\": 1, \"episodeTitle\": \"第一集\"}',0,'2026-01-28 01:15:35'),(2016208165876846593,2,2016203786226552833,1,0,0,'2026-01-28 01:54:21',0,0,1,'{\"episodeId\": \"2016204346526846977\", \"episodeNo\": 1, \"episodeTitle\": \"第一集\"}',0,'2026-01-28 01:54:21');
/*!40000 ALTER TABLE `user_watch_event` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_watch_state`
--

DROP TABLE IF EXISTS `user_watch_state`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_watch_state` (
  `uid` bigint unsigned NOT NULL COMMENT '用户ID',
  `content_id` bigint unsigned NOT NULL COMMENT '内容ID',
  `content_type` tinyint unsigned NOT NULL COMMENT '内容类型',
  `unit_type` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '子单元类型',
  `unit_id` bigint unsigned NOT NULL DEFAULT '0' COMMENT '子单元ID',
  `last_view_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最后观看时间',
  `last_progress` int unsigned NOT NULL DEFAULT '0' COMMENT '最后进度（秒/页码等）',
  `total_played` int unsigned NOT NULL DEFAULT '0' COMMENT '累计时长（秒，可选）',
  `watch_count` int unsigned NOT NULL DEFAULT '0' COMMENT '观看次数（可选）',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`uid`,`content_type`,`content_id`,`unit_type`,`unit_id`),
  KEY `idx_uid_last` (`uid`,`last_view_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户观看状态（继续观看/最近观看）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_watch_state`
--

LOCK TABLES `user_watch_state` WRITE;
/*!40000 ALTER TABLE `user_watch_state` DISABLE KEYS */;
INSERT INTO `user_watch_state` VALUES (1,1994798692373442562,1,0,0,'2026-01-28 01:15:35',0,0,9,'2026-01-28 01:15:34'),(1,1994057055615664130,3,0,0,'2026-01-26 23:39:42',1,0,1,'2026-01-26 23:39:41'),(2,2016203786226552833,1,0,0,'2026-01-28 01:54:21',0,0,1,'2026-01-28 01:54:20');
/*!40000 ALTER TABLE `user_watch_state` ENABLE KEYS */;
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
INSERT INTO `video` VALUES (1994798692373442562,0,1,0,'','',1,'2025-12-21 17:42:36','2025-12-21 17:42:36',0),(2016203786226552833,0,1,0,'','',1,'2026-01-28 01:38:55','2026-01-28 01:38:55',0);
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
INSERT INTO `video_episode` VALUES (2002676140196831233,1994798692373442562,1,'第一集',90,NULL,1,'2025-12-21 17:42:54','2025-12-21 17:43:16'),(2002676976301973506,1994798692373442562,2,'第二集',7,NULL,1,'2025-12-21 17:46:14','2025-12-21 17:47:02'),(2016204346526846977,2016203786226552833,1,'第一集',1440,NULL,1,'2026-01-28 01:39:10','2026-01-28 01:40:16');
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
INSERT INTO `video_media` VALUES (2002676232534433793,1994798692373442562,2002676140196831233,'1080P','h264',2461281,'/videos/1994798692373442562/ep1/1994798692373442562_123123_EP01_1080P.mp4',29183775,1,'2025-12-21 17:43:16'),(2002676282983522305,1994798692373442562,2002676140196831233,'480P','h264',840619,'/videos/1994798692373442562/ep1/1994798692373442562_123123_EP01_1080P_480P.mp4',10958165,1,'2025-12-21 17:43:28'),(2002676293683191809,1994798692373442562,2002676140196831233,'720P','h264',1460479,'/videos/1994798692373442562/ep1/1994798692373442562_123123_EP01_1080P_720P.mp4',17934971,1,'2025-12-21 17:43:31'),(2002676325744451585,1994798692373442562,2002676140196831233,'1080P','H.264',0,'/videos/1994798692373442562/ep1/1994798692373442562_123123_EP01_1080P.mp4',NULL,1,'2025-12-21 17:43:39'),(2002677179666997250,1994798692373442562,2002676976301973506,'4K','h264',10053928,'/videos/1994798692373442562/ep2/1994798692373442562_123123_EP02_4K.mp4',8466757,1,'2025-12-21 17:47:02'),(2002677188496007170,1994798692373442562,2002676976301973506,'480P','h264',694205,'/videos/1994798692373442562/ep2/1994798692373442562_123123_EP02_4K_480P.mp4',829841,1,'2025-12-21 17:47:04'),(2002677189401976834,1994798692373442562,2002676976301973506,'720P','h264',1079764,'/videos/1994798692373442562/ep2/1994798692373442562_123123_EP02_4K_720P.mp4',1142994,1,'2025-12-21 17:47:05'),(2002677203964600321,1994798692373442562,2002676976301973506,'4K','H.264',0,'/videos/1994798692373442562/ep2/1994798692373442562_123123_EP02_4K.mp4',NULL,1,'2025-12-21 17:47:08'),(2016204621895487489,2016203786226552833,2016204346526846977,'720P','h264',1242720,'/media/video/2016203786226552833/ep1/20260128/2016203786226552833_BanG_Dream!第一季_EP01_720P.mp4',260597289,0,'2026-01-28 01:40:16'),(2016204909435998210,2016203786226552833,2016204346526846977,'480P','h264',469162,'/media/video/2016203786226552833/ep1/20260128/2016203786226552833_BanG_Dream!第一季_EP01_720P_480P.mp4',121594421,1,'2026-01-28 01:41:24'),(2016205106383736834,2016203786226552833,2016204346526846977,'720P','H.264',0,'/media/video/2016203786226552833/ep1/20260128/2016203786226552833_BanG_Dream!第一季_EP01_720P.mp4',NULL,1,'2026-01-28 01:42:11');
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

-- Dump completed on 2026-01-28  2:18:03
