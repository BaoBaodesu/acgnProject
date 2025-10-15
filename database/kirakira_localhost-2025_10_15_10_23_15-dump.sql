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
INSERT INTO `user` VALUES (1,NULL,'baobao','$2a$10$NmRjCF8EeDpq3ooFMmn9qeBhKqQgZeUOl3l3YwdvNKxmF2yvqSCSu','bao','123321','1034452732@qq.com',2,'/avatars/0ade8d51-734a-46d5-85bc-cbd707baed54.png',NULL,1,1,0,NULL,'2025-09-25 00:03:22','2025-09-25 00:31:26',NULL,'2025-10-14 09:38:24'),(2,1,'root','$2a$10$KU/FD.E0KQLERGLIObHAqeWyBKQG5VpMVqtsJ58NWvPTr87dU0QCm','超级管理员',NULL,'1034452732@qq.com',2,'/avatars/6b8988ef-93cc-4b9a-9f03-a95b9f100a20.png',NULL,0,1,2,NULL,'2025-09-25 00:05:41','2025-09-25 00:08:43',NULL,NULL),(3,NULL,'kirakira','$2a$10$vcTcUA3TVsq8em/KKHrUIeq5/mrUMsOOfurT62Anedp9P0MyYNaJG','kira','123123123','123@qq.com',1,'/avatars/c19245a2-5d25-4a9c-bb3d-16a7ddc4fa54.png',NULL,1,1,0,NULL,'2025-09-25 00:13:38','2025-09-25 00:24:40',NULL,'2025-10-14 08:46:24'),(27,NULL,'test_user2','$2a$10$BrbF7v2nbAL/BTV21bo6yePmOHxeAUxk3QhuCK/p4RmxocFhiTz9S','test_user2',NULL,'test_user@example.com',2,'/avatars/dca9bd96-2cf7-401e-8cd8-62c73fb0e845.png',NULL,0,1,0,NULL,'2025-09-28 10:25:46','2025-09-28 10:25:46',NULL,'2025-10-10 15:21:43');
/*!40000 ALTER TABLE `user` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2025-10-15 10:23:16
