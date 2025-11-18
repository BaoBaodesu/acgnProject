-- ----------------------------
-- Table structure for portal_config
-- ----------------------------
DROP TABLE IF EXISTS `portal_config`;
CREATE TABLE `portal_config` (
  `config_key` varchar(64) NOT NULL COMMENT '配置键',
  `config_value` longtext COMMENT '配置内容（JSON）',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站点配置';

-- ----------------------------
-- Records of portal_config
-- ----------------------------
INSERT INTO `portal_config` (`config_key`, `config_value`) VALUES ('portal_new_anime', NULL);
