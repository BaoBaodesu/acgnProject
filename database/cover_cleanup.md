# 封面目录清理与重建指引

> 目标：停服后清理历史封面文件目录与旧的封面链接数据，重启后全部按新规则上传。

## 步骤

1. **停服**（确保不会继续写入旧路径）。
2. **删除封面目录**（含所有日期目录）。

   根据当前配置与兼容逻辑，建议清理以下目录：

   - `FileData/cover/`
   - `FileData/covers/`（历史复数路径）
   - `FileData/images/covers/`（历史 images/covers 路径）

   > 可按实际部署路径调整（如 `storage.localRoot` 可能为外部挂载目录）。

3. **清理数据库中的旧封面链接**。

   在数据库中执行 `database/cleanup_cover_urls.sql`：

   ```sql
   SOURCE database/cleanup_cover_urls.sql;
   ```

4. **重启服务并重新上传封面**。

   新上传的封面将直接落在新的单数 `/cover` 目录下，并且不再创建日期子目录。
