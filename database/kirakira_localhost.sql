-- Table structure for table `novel`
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
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='轻小说主体';
/*!40101 SET character_set_client = @saved_cs_client */;

-- Dumping data for table `novel`
LOCK TABLES `novel` WRITE;
/*!40000 ALTER TABLE `novel` DISABLE KEYS */;
/*!40000 ALTER TABLE `novel` ENABLE KEYS */;
UNLOCK TABLES;

-- Table structure for table `novel_chapter`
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
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_novel_chapter_novel` (`novel_id`),
  KEY `idx_novel_chapter_index` (`novel_id`,`chapter_index`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='轻小说章节';
/*!40101 SET character_set_client = @saved_cs_client */;

-- Dumping data for table `novel_chapter`
LOCK TABLES `novel_chapter` WRITE;
/*!40000 ALTER TABLE `novel_chapter` DISABLE KEYS */;
/*!40000 ALTER TABLE `novel_chapter` ENABLE KEYS */;
UNLOCK TABLES;

-- Table structure for table `novel_chapter_content`
DROP TABLE IF EXISTS `novel_chapter_content`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `novel_chapter_content` (
  `id` bigint unsigned NOT NULL,
  `chapter_id` bigint unsigned NOT NULL,
  `content_text` longtext,
  KEY `idx_novel_content_chapter` (`chapter_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='轻小说章节正文';
/*!40101 SET character_set_client = @saved_cs_client */;

-- Dumping data for table `novel_chapter_content`
LOCK TABLES `novel_chapter_content` WRITE;
/*!40000 ALTER TABLE `novel_chapter_content` DISABLE KEYS */;
/*!40000 ALTER TABLE `novel_chapter_content` ENABLE KEYS */;
UNLOCK TABLES;
