# KiraKira ACGN 综合内容平台

KiraKira 是一个前后端分离的 ACGN（动画、漫画、游戏、小说与音乐）内容平台。项目同时提供面向普通用户的内容浏览、播放、阅读与互动能力，以及面向运营人员的内容、用户、会员、评论和首页配置管理能力。

## 功能概览

### 用户端

- 动画、漫画、游戏、小说、音乐等内容的浏览、检索、排行与详情展示
- 视频播放、漫画阅读、小说阅读和音乐播放
- 收藏、追番、历史记录、评论、通知及个人资料管理
- 会员套餐、积分记录与订单管理
- 首页推荐、最新更新、每周放送和游戏资讯

### 管理端

- 首页轮播、推荐位、最新内容、榜单和专题配置
- 动画、漫画、游戏、游戏资讯、小说、视频和音乐内容管理
- 用户、管理员、会员套餐、支付订单、评论及通知管理
- 标签、数据统计和内容上下架管理

## 技术栈

| 模块 | 技术 |
| --- | --- |
| 后端 | JDK 1.8、Spring Boot 2.1.3.RELEASE、Apache Maven 3.5.2 |
| 数据访问 | MyBatis-Plus 3.4.0、MySQL 8 |
| 鉴权与基础设施 | Spring Security、JWT、Redis、SSE |
| 前端 | Vue 3、Vite 6、Vue Router、Pinia、Axios |
| 用户端 UI | Tailwind CSS |
| 管理端 UI | Element Plus |
| 媒体能力 | ArtPlayer、HLS.js、FFmpeg/FFprobe、SevenZipJBinding |

## 项目结构

```text
acgnProject/
├── acgnBackend/                 # Spring Boot 后端
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/acgn/
│       │   ├── controller/      # REST 接口
│       │   ├── service/         # 业务逻辑
│       │   ├── mapper/          # MyBatis Mapper
│       │   ├── entity/          # 数据实体
│       │   ├── dto/             # 请求及响应对象
│       │   └── config/          # 安全、Redis、跨域等配置
│       ├── main/resources/
│       │   ├── application.yml  # 后端配置
│       │   └── mapper/          # MyBatis XML
│       └── test/                # 后端测试
├── acgnFrontend/                # Vue 3 前端（用户端与管理端）
│   ├── src/
│   │   ├── api/                 # 接口封装
│   │   ├── components/          # 通用及业务组件
│   │   ├── views/               # 页面
│   │   ├── router/              # 路由与访问控制
│   │   ├── stores/              # Pinia 状态管理
│   │   └── assets/              # 样式、图片和图标
│   └── package.json
└── database/
    └── kirakira_localhost.sql   # MySQL 初始化脚本
```

## 环境要求

请确保本地已经安装并可使用以下软件：

- **JDK 1.8**
- **Apache Maven 3.5.2**
- **Node.js**（建议使用与 Vite 6 兼容的 Node.js 18+）及 npm
- **MySQL 8.x**
- **Redis**
- **FFmpeg / FFprobe**（使用视频转码、媒体探测功能时需要）

可以通过以下命令确认核心环境：

```bash
java -version
mvn -version
node -v
npm -v
mysql --version
redis-server --version
ffmpeg -version
```

> 后端必须使用 JDK 1.8 和 Apache Maven 3.5.2 构建，避免因 Java 字节码版本或 Maven 插件行为差异造成构建问题。

## 快速开始

### 1. 获取项目

```bash
git clone <repository-url>
cd acgnProject
```

### 2. 初始化数据库

先创建 `kirakira` 数据库，再导入仓库提供的 SQL：

```bash
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS kirakira CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -u root -p kirakira < database/kirakira_localhost.sql
```

### 3. 配置后端

编辑 `acgnBackend/src/main/resources/application.yml`，至少确认以下配置符合本地环境：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/kirakira?serverTimezone=Asia/Shanghai&useUnicode=true&characterEncoding=UTF-8&useSSL=false
    username: <数据库用户名>
    password: <数据库密码>
  redis:
    host: localhost
    port: 6379

jwt:
  secret: <请替换为足够长的随机密钥>

file:
  upload:
    ffmpeg-path: ffmpeg
    ffprobe-path: ffprobe
```

如需使用邮件、支付宝沙箱、文件上传或转码功能，请同时配置对应的邮件账户、支付密钥、回调地址和存储路径。**不要将真实密码、JWT 密钥或支付私钥提交到版本库。**

### 4. 启动依赖服务

确保 MySQL 和 Redis 已启动，并且 `kirakira` 数据库可以正常连接。

### 5. 构建并启动后端

```bash
cd acgnBackend
mvn clean package
java -jar target/acgn-backend-1.0.0.jar
```

开发时也可以直接运行：

```bash
mvn spring-boot:run
```

后端默认监听 `http://localhost:8080`。

### 6. 安装并启动前端

另开一个终端执行：

```bash
cd acgnFrontend
npm install
npm run dev
```

前端开发服务器默认监听 `http://localhost:5173`。开发环境中的 `/backend` 仅是 Vite 代理入口，它会在转发时被移除；后端真实接口**不使用 `/api` 前缀**。

## 前端构建

```bash
cd acgnFrontend
npm run build
```

构建结果位于 `acgnFrontend/dist/`。如需在本地预览生产构建：

```bash
npm run preview
```

生产环境可通过 `VITE_API_BASE_URL` 指定后端服务地址；同域部署时可保持为空。

## 后端构建与测试

```bash
cd acgnBackend

# 运行测试
mvn test

# 生成可执行 JAR
mvn clean package
```

后端启动类为 `com.acgn.Application`，Mapper 扫描范围固定为：

```java
@MapperScan("com.acgn.mapper")
```

新增 Mapper 时请放在 `com.acgn.mapper` 包或其子包中，不要在启动类增加其他 `@MapperScan`。

## 开发约定

- 所有后端接口直接使用业务路径，例如 `/anime`、`/comic`、`/member`，**不得添加 `/api` 前缀**。
- 用户端界面以 **Tailwind CSS** 为主；管理端界面使用 **Element Plus**。
- 后端以 **JDK 1.8 + Maven 3.5.2** 为基准，不要使用高版本 Java 才支持的语法或 API。
- 上传文件相关目录、配置项和接口命名中的后缀使用单数形式，例如 `image`、`video`、`file`，不要使用 `images`、`videos`、`files`。
- 前端请求统一通过 `src/api` 中的模块封装，避免在页面组件内散落请求逻辑。
- 敏感配置应通过部署环境注入或使用本地忽略文件管理，提交前务必检查配置与 Git 差异。

## 常见问题

### 前端请求返回 404

开发环境应通过 `/backend` 发起请求，由 Vite 代理到 `http://localhost:8080`。请不要把 `/api` 拼接到接口路径中，并确认前后端服务均已启动。

### 数据库连接失败

检查 MySQL 是否启动、`kirakira` 数据库是否已导入，以及 `application.yml` 中的地址、用户名和密码是否正确。若 MySQL 开启了特殊认证策略，还需确认当前用户允许本机连接。

### Redis 连接失败

确认 Redis 正在监听 `localhost:6379`；如果设置了密码，需要同步更新后端配置。

### 上传或播放失败

确认文件存储目录可写，FFmpeg 与 FFprobe 已加入 `PATH`，并检查后端配置的上传大小、媒体访问路径及前端请求地址。

### 修改后端代码后未自动生效

当前配置关闭了 Spring DevTools 自动重启。修改 Java 代码后，请手动停止并重新启动后端服务。

## 安全提示

仓库配置只应作为本地开发示例。部署前请务必轮换数据库密码、邮件授权码、JWT 密钥与支付密钥，使用 HTTPS，并根据实际域名设置跨域、支付通知地址和回跳地址。

