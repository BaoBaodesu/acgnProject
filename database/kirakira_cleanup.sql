-- ============================================
-- playlist 数据清理脚本
-- 执行前请备份数据库
-- ============================================

-- 场景：owner_id=2 的用户喜爱歌单清理
-- 1. 合并 type=1 的歌曲到 type=2 的喜爱歌单
-- 2. 删除 type=1 的喜爱歌单
-- 3. 为 type=2 的喜爱歌单补齐 short_name='favorite'

-- Step 1: 查看当前 owner_id=2 的歌单情况
SELECT id, title, type, short_name, is_deleted FROM playlist WHERE owner_id = 2;

-- Step 2: 如果存在 type=1 的喜爱歌曲歌单，先迁移歌曲到 type=2 的歌单
-- 假设 id=999 是 type=1 的喜爱歌曲歌单，id=2 是 type=2 的喜爱歌曲歌单
-- INSERT IGNORE INTO playlist_track (playlist_id, content_id, sort_order, create_time, update_time)
-- SELECT 2, content_id, sort_order, NOW(), NOW()
-- FROM playlist_track
-- WHERE playlist_id = 999;

-- Step 3: 删除 type=1 的喜爱歌曲歌单（如果存在）
-- DELETE FROM playlist WHERE owner_id = 2 AND type = 1;

-- Step 4: 为所有 type=2 且 title='喜爱歌曲' 的歌单补齐 short_name='favorite'
UPDATE playlist
SET short_name = 'favorite'
WHERE type = 2 AND title = '喜爱歌曲' AND short_name IS NULL;

-- Step 5: 验证结果
SELECT id, title, type, short_name, is_deleted FROM playlist WHERE owner_id = 2;

-- ============================================
-- 全局：为所有用户的喜爱歌单补齐 short_name
-- ============================================
UPDATE playlist
SET short_name = 'favorite'
WHERE type = 2 AND title = '喜爱歌曲' AND short_name IS NULL;

-- ============================================
-- 验证唯一键约束
-- ============================================
-- 执行后应能正常插入多个用户同名的喜爱歌曲歌单（因为 short_name 相同但 owner_id 不同）
-- SELECT * FROM playlist WHERE short_name = 'favorite';
