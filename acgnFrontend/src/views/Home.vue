<template>
  <div class="home-page page-wrapper">
    <!-- 核心区域 -->
    <main class="main-content page-container">
      <!-- 第一层：轮播图 + 今日推荐专辑 + 天气 -->
      <section class="top-section section-spacing">
        <!-- 左侧轮播图 -->
        <div class="carousel-wrapper section-card">
          <el-carousel height="400px">
            <el-carousel-item
              v-for="item in carouselItems"
              :key="item.id"
              class="carousel-item"
            >
              <img :src="item.image" class="carousel-img" />
              <!-- 渐变遮罩 + 文本 -->
              <div class="carousel-overlay" @click="goToDetail(item.link)">
                <p class="carousel-text">{{ item.summary }}</p>
              </div>
            </el-carousel-item>
          </el-carousel>
        </div>

        <!-- 今日推荐专辑 -->
        <section class="today-album section-card">
          <h2>今日推荐专辑</h2>
          <div class="album-card" @click="goToAlbum(todayAlbum)">
            <div class="album-cover-wrapper">
              <img :src="todayAlbum.cover" class="album-cover" />
              <div class="play-overlay">
                <i class="el-icon-video-play"></i>
              </div>
            </div>
            <div class="album-info">
              <h3 class="album-title">{{ todayAlbum.title }}</h3>
              <p class="album-type">{{ todayAlbum.type }}</p>
            </div>
          </div>
        </section>

        <!-- 右侧 widgets -->
        <div class="right-widgets section-card">
          <div class="widget fortune">
            <h3>每日一卦</h3>
            <p>{{ fortune }}</p>
            <div class="button-wrap">
              <el-button class="widget-button" type="default" size="small" @click="getFortune">抽签</el-button>
            </div>
          </div>
          <div class="widget weather">
            <h3>天气与日期</h3>
            <p>{{ date }}</p>
            <p>☀️ 25°C 晴天</p>
          </div>
        </div>
      </section>

        <!-- 推荐区 -->
        <section class="recommend-section section-card section-spacing">
          <h2>今日推荐</h2>
          <div class="recommend-grid">
            <div v-for="item in recommendList.slice(0, 8)" :key="item.id" class="card">
              <img :src="item.cover" class="cover" />
              <div class="info">
                <span class="type">{{ item.type }}</span>
                <span class="title">{{ item.title }}</span>
              </div>
            </div>
          </div>
        </section>

        <!-- 通用模块 -->
        <section class="content-section section-card" v-for="section in sections" :key="section.title">
          <div class="section-header">
            <h2>{{ section.title }}</h2>
            <button class="more-btn" @click="section.onMore">▷ 更多</button>
          </div>
          <div
            class="card-grid"
            :class="{ 'grid-6': section.type === 'grid6', 'grid-3-4': ['comics','novels'].includes(section.type) }"
          >
            <div v-for="item in section.list.slice(0, 6)" :key="item.id" class="card">
              <img :src="item.cover" class="card-cover" />
              <div class="card-info">
                <span class="card-type">{{ item.type }}</span>
                <span class="card-title">{{ item.title }}</span>
              </div>
            </div>
          </div>
        </section>

        <!-- 漫画 + 小说 -->
        <section class="comics-novels section-spacing">
          <!-- 漫画 -->
          <div class="module">
            <div class="module-header">
              <h2>热门漫画</h2>
              <button class="more-btn" @click="goToComics">▷ 更多</button>
            </div>
            <div class="card-grid grid-3-4 small">
              <div v-for="item in comicsList.slice(0, 4)" :key="item.id" class="card">
                <img :src="item.cover" class="card-cover" />
                <div class="card-info">
                  <span class="card-type">{{ item.type }}</span>
                  <span class="card-title">{{ item.title }}</span>
                </div>
              </div>
            </div>
          </div>

          <!-- 小说 -->
          <div class="module section-card">
            <div class="module-header">
              <h2>热门小说</h2>
              <button class="more-btn" @click="goToNovels">▷ 更多</button>
            </div>
            <div class="card-grid grid-3-4 small">
              <div v-for="item in novelsList.slice(0, 4)" :key="item.id" class="card">
                <img :src="item.cover" class="card-cover" />
                <div class="card-info">
                  <span class="card-type">{{ item.type }}</span>
                  <span class="card-title">{{ item.title }}</span>
                </div>
              </div>
            </div>
          </div>
        </section>

<section class="game-section section-spacing">
  <!-- 左边：热门/即将发售 -->
  <div class="game-left content-section section-card">
    <div class="tabs">
      <button
        :class="{ active: activeTab === 'hot' }"
        @click="activeTab = 'hot'"
      >
        热门发售
      </button>
      <button
        :class="{ active: activeTab === 'upcoming' }"
        @click="activeTab = 'upcoming'"
      >
        即将发售
      </button>
      <button class="more-btn" @click="goToGames">▷ 更多</button>
    </div>

    <!-- 游戏列表 -->
    <div class="game-grid">
  <div
    v-for="game in showGames.slice(0, 6)"
    :key="game.id"
    class="game-card"
    @click="goToGame(game)"
  >
    <img :src="game.cover" alt="cover" class="game-cover" />
    <div class="game-info">
      <div class="game-title">{{ game.title }}</div>
      <div class="game-type">{{ game.type }}</div>
      <div class="game-date">{{ game.releaseDate }}</div>
    </div>
  </div>
</div>

  </div>
<!-- 右边：游戏资讯 -->
<div class="game-right content-section section-card">
  <div class="news-header">
    <h3>游戏资讯</h3>
    <button class="more-btn" @click="goToNews">▷ 更多</button>
  </div>

  <ul class="news-list">
    <li
      v-for="news in gameNews.slice(0, 8)"
      :key="news.id"
      @click="goToNews(news)"
    >
      <span class="news-title">{{ news.title }}</span>
      <span class="news-date">{{ news.date }}</span>
    </li>
  </ul>
</div>
</section>


      <!-- 热门排行榜 -->
      <section class="ranking">
        <h2>热门排行榜</h2>
        <ol>
          <li v-for="item in rankingList" :key="item.id">{{ item.title }}</li>
        </ol>
      </section>
    </main>

    <!-- 返回顶部按钮 -->
    <el-button class="back-to-top" circle @click="scrollToTop">↑</el-button>
  </div>
</template>

<script setup>
import { ref, computed } from "vue";
import { useRouter } from "vue-router";
import logo from "@/assets/logo.png";
import avatar from "@/assets/avatar.png";
import { id } from "element-plus/es/locales.mjs";

const router = useRouter();

const activeTab = ref("hot");

// 搜索
const searchQuery = ref("");

// 导航菜单
const menuItems = ["漫画", "动画", "游戏", "小说", "音乐", "商城"];

// 轮播图示例
const carouselItems = [
  {id: 1, image: "src/assets/images/ave mujica2233.png", link: '/detail/1',summary: 'Ave Mujica 2233 - 精彩演出'},
  {id: 2, image: "src/assets/images/mygo!!!!.png", link: '/detail/2',summary: 'Mygo!!!!!'},
  {id: 2, image: "src/assets/images/Ave Mujica123.png", link: '/detail/3',summary: 'Ave Mujica 123 - 演唱会预告'},
];

const goToDetail = (link) => {
  router.push(link);
};



// 今日推荐专辑
const todayAlbum = {
  title: "孤独摇滚！专辑 - Kessoku Band",
  type: "音乐专辑",
  cover: "src/assets/images/guduyaogun.jpg",
};

// 推荐内容
const recommendList = [
  { id: 1, title: "初音未来演唱会", type: "音乐", cover: "https://placehold.co/400x225" },
  { id: 2, title: "Re:从零开始的异世界生活 第二季", type: "动画", cover: "https://placehold.co/400x225" },
  { id: 3, title: "鬼灭之刃 无限列车篇", type: "漫画", cover: "https://placehold.co/400x225" },
  { id: 4, title: "原神 须弥新版本", type: "游戏", cover: "https://placehold.co/400x225" },
  { id: 5, title: "刀剑神域 Alicization", type: "小说", cover: "https://placehold.co/400x225" },
  { id: 6, title: "JOJO的奇妙冒险 石之海", type: "漫画", cover: "https://placehold.co/400x225" },
  { id: 7, title: "孤独摇滚！全新专辑", type: "音乐", cover: "https://placehold.co/400x225" },
  { id: 8, title: "最终幻想16", type: "游戏", cover: "https://placehold.co/400x225" },
];

// 最新
const latestList = [
  { id: 1, title: "咒术回战 - 第 25 话", type: "漫画", cover: "https://placehold.co/300x180" },
  { id: 2, title: "链锯人 - 第 102 话", type: "漫画", cover: "https://placehold.co/300x180" },
  { id: 3, title: "孤独摇滚 - 最新专辑", type: "音乐", cover: "https://placehold.co/300x180" },
  { id: 4, title: "鬼灭之刃 特别篇", type: "动画", cover: "https://placehold.co/300x180" },
  { id: 5, title: "原神 须弥新剧情", type: "游戏", cover: "https://placehold.co/300x180" },
  { id: 6, title: "JOJO的奇妙冒险 石之海", type: "漫画", cover: "https://placehold.co/300x180" },
];

// 动画数据
const animeList = [
  { id: 1, title: "鬼灭之刃 锻刀村篇", type: "动画", cover: "https://placehold.co/300x180" },
  { id: 2, title: "咒术回战 第二季", type: "动画", cover: "https://placehold.co/300x180" },
  { id: 3, title: "孤独摇滚 特典", type: "动画", cover: "https://placehold.co/300x180" },
  { id: 4, title: "我的英雄学院 第六季", type: "动画", cover: "https://placehold.co/300x180" },
  { id: 5, title: "新世纪福音战士", type: "动画", cover: "https://placehold.co/300x180" },
  { id: 6, title: "进击的巨人 完结篇", type: "动画", cover: "https://placehold.co/300x180" },
];

// 漫画数据
const comicsList = [
  { id: 1, title: "鬼灭之刃", type: "漫画", cover: "https://placehold.co/180x300" },
  { id: 2, title: "咒术回战", type: "漫画", cover: "https://placehold.co/180x300" },
  { id: 3, title: "孤独摇滚", type: "漫画", cover: "https://placehold.co/180x300" },
  { id: 4, title: "我的英雄学", type: "漫画", cover: "https://placehold.co/180x300" },
];

// 小说数据
const novelsList = [
  { id: 1, title: "魔法禁书目录", type: "小说", cover: "https://placehold.co/180x300" },
  { id: 2, title: "刀剑神域", type: "小说", cover: "https://placehold.co/180x300" },
];

// 游戏数据
const hotGames = ref([
  { id: 1, title: "黑神话：悟空", type : "ARPG", cover: "src/images/Black_Myth_Wukong_cover_art.jpg", releaseDate: "2024-08-20" },
  { id: 2, title: "艾尔登法环", type : "ARPG", cover: "/img/game2.jpg", releaseDate: "2022-02-25" },
  { id: 3, title: "只狼", type : "ARPG", cover: "/img/game3.jpg", releaseDate: "2019-03-22" },
  { id: 4, title: "巫师3", type : "ARPG", cover: "/img/game4.jpg", releaseDate: "2015-05-19" },
  { id: 5, title: "赛博朋克2077", type : "ARPG", cover: "/img/game5.jpg", releaseDate: "2020-12-10" },
]);

const upcomingGames = ref([
  { id: 6, title: "GTA 6", type : "ARPG", cover: "/img/game6.jpg", releaseDate: "2025-10-01" },
  { id: 7, title: "死亡搁浅2", type : "ARPG", cover: "src/images/Death_Stranding_2_Icon.jpg", releaseDate: "2025-06-12" },
  { id: 8, title: "寂静岭 新作", type : "ARPG", cover: "/img/game8.jpg", releaseDate: "2025-09-20" },
  { id: 9, title: "如龙9", type : "ARPG", cover: "/img/game9.jpg", releaseDate: "2025-11-30" },
  { id: 10, title: "生化危机9", type : "ARPG", cover: "/img/game10.jpg", releaseDate: "2026-01-15" },
]);

const gameNews = ref([
  { id: 1, title: "GTA 6 确认 2025 年发售", date: "2025-09-10" },
  { id: 2, title: "《黑神话：悟空》销量突破 1000 万", date: "2025-09-05" },
  { id: 3, title: "索尼公布新一代主机消息", date: "2025-09-01" },
  { id: 4, title: "任天堂直面会新作汇总", date: "2025-08-28" },
  { id: 5, title: "Steam 秋季特惠开启", date: "2025-08-20" },
  { id: 6, title: "《赛博朋克2077》资料片新预告公开", date: "2025-08-15" },
  { id: 7, title: "《艾尔登法环》DLC 发售日公布", date: "2025-08-10" },
  { id: 8, title: "育碧确认《刺客信条》新作开发中", date: "2025-08-01" },
  { id: 9, title: "暴雪嘉年华宣布多款新作", date: "2025-07-25" },
]);


const showGames = computed(() => {
  return activeTab.value === 'hot'
    ? hotGames.value.slice(0, 6)
    : upcomingGames.value.slice(0, 6);
});

6
// 模块配置
const sections = [
  { title: "最新更新", type: "grid6", list: latestList, onMore: () => router.push("/latest") },
  { title: "热门动画", type: "grid6", list: animeList, onMore: () => router.push("/anime") },
];

// 排行榜
const rankingList = [
  { id: 1, title: "刀剑神域" },
  { id: 2, title: "JOJO的奇妙冒险" },
  { id: 3, title: "进击的巨人" },
];

// 每日一卦
const fortune = ref("点击抽签获取今日运势~");
const getFortune = () => {
  const fortunes = [
    "大吉：今日欧气爆棚！",
    "中吉：有小惊喜",
    "小吉：一切平顺",
    "凶：小心网购剁手",
  ];
  fortune.value = fortunes[Math.floor(Math.random() * fortunes.length)];
};

// 日期
const date = new Date().toLocaleDateString();

// 路由跳转函数
const goToAlbum = (album) => router.push(`/album/${album.title}`);
const goToComics = () => router.push("/comics");
const goToNovels = () => router.push("/novels");
const goToGames = () => router.push("/game");
const goToNews = () => router.push("/news");
const goToNewsDetail = (news) => router.push(`/news/${news.id}`);
const goHome = () => {
  router.push("/home");
  recommendList.sort(() => Math.random() - 0.5); // 模拟刷新推荐
};

// 返回顶部
const scrollToTop = () => {
  window.scrollTo({ top: 0, behavior: "smooth" });
};
</script>


<style scoped>
*{
  margin: 0;
  padding: 0;
}

h2{
  margin: 10px 0;
  color: #333;
}

/* 页面整体 */
.home-page {
  display: flex;
  flex-direction: column;
  background: #f9f9f9;
  min-height: 100vh;
  font-family: "Arial", "Microsoft YaHei", sans-serif;
}

/* 核心内容居中 */
.main-content {
  max-width: 1600px;
  min-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

/* 第一层布局 */
.top-section {
  display: flex;
  justify-content: space-between;
  align-items: stretch;
  gap: 30px;
  margin: 10px auto 0;
  width: 90%;
  min-width: 1200px;
}

/* 左侧轮播图 */
.carousel-wrapper {
  flex: 6;
  position: relative;
  overflow: hidden;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  background: #f0f0f0;
  height: 400px;
  min-width: 650px;
}
.carousel-img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center top;
}

/* 渐变遮罩层 */
.carousel-overlay {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 100%;
  padding: 20px;
  background: linear-gradient(to top, rgba(0, 0, 0, 0.8), transparent);
  cursor: pointer;
}

/* 遮罩层内的文字 */
.carousel-text {
  color: #fff;
  font-size: 18px;
  font-weight: bold;
  margin: 0;
  text-align: left;
}

/* 今日推荐专辑 */
.today-album {
  margin: 0px auto;
  padding: 10px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  max-width: 1000px;
  flex: 2;
}

.album-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  cursor: pointer;
}

.album-cover-wrapper {
  position: relative;
  width: 100%;
  aspect-ratio: 1 / 1;
  border-radius: 12px;
  overflow: hidden;
}

.album-cover {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.album-card:hover .album-cover {
  transform: scale(1.05);
}

/* 播放遮罩 */
.play-overlay {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.4);
  opacity: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: opacity 0.3s ease;
}
.album-card:hover .play-overlay {
  opacity: 1;
}

.play-overlay i {
  font-size: 40px;
  color: white;
}

.album-info {
  margin-top: 12px;
  text-align: center;
}

.album-title {
  font-size: 18px;
  font-weight: bold;
  color: #333;
}

.album-type {
  font-size: 14px;
  color: #888;
  margin-top: 4px;
}

.album-desc {
  font-size: 14px;
  color: #555;
  line-height: 1.4;
  margin-top: 6px;
  max-width: 260px;
}


/* 右侧 widgets */
.right-widgets {
  flex: 2;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 10px;

}

.widget {
  flex: 1;
  background: #fff;
  padding: 10px;
  border: 1px solid #ddd;
  border-radius: 6px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.button-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 8px;
}

.widget-button{
  background: #fff;
  color: #333;
  border: 1px solid #ccc;
  border-radius: 999px;
  padding: 0px 20px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
}
.widget-button:hover {
  background: #f0f0f0;
  border-color: #999;
  transform: scale(1.05);
  box-shadow: 0 4px 8px rgba(0,0,0,0.12);
}


/* ===== 推荐区 ===== */
.recommend-section {
  margin-top: 20px;
}
.recommend-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 15px;
  margin-top: 10px;
}

/* 推荐区卡片 */
.recommend-grid .card {
  background: #fff;
  padding: 8px;
  border-radius: 6px;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.1);
}
.cover {
  width: 100%;
  aspect-ratio: 16 / 9;
  object-fit: cover;
  border-radius: 6px;
}
.info {
  margin-top: 6px;
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.type {
  font-size: 14px;
  color: #999;
}
.title {
  font-size: 15px;
  font-weight: bold;
  color: #333;
  flex: 1;
  word-break: break-word;
}

/* ===== 通用模块 ===== */
.content-section {
  margin-top: 10px;
  background: #fff;
  padding: 10px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.section-header h2 {
  font-size: 20px;
  font-weight: bold;
  color: #333;
}
.more-btn {
  background: #fff;
  color: #333;
  border: 1px solid #ccc;
  border-radius: 999px;
  padding: 6px 16px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.more-btn:hover {
  background: #f0f0f0;
  border-color: #999;
  transform: scale(1.05);
}

/* 通用卡片网格 */
.card-grid {
  display: grid;
  gap: 16px;
  margin-top: 12px;
}
.card-grid.grid-6 {
  grid-template-columns: repeat(6, 1fr);
}
.card-grid.grid-3-4 {
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}

/* 通用卡片样式 */
.card {
  border: 1px solid #eee;
  border-radius: 6px;
  overflow: hidden;
  background: #fff;
  transition: transform 0.2s;
}
.card:hover {
  transform: translateY(-4px);
}
.card-cover {
  width: 100%;
  object-fit: cover;
}
.card-info {
  padding: 6px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.card-title {
  font-size: 13px;
  font-weight: bold;
  color: #333;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.card-type {
  font-size: 11px;
  color: #888;
}

/* ===== 漫画 + 小说 ===== */
.comics-novels {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
  margin-top: 20px;
}
.module {
  background: #fff;
  padding: 10px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}
.module-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.module-header h2 {
  font-size: 20px;
  font-weight: bold;
  color: #333;
}
/* 漫画/小说 竖版比例 */
.card-grid.grid-3-4 .card-cover {
  aspect-ratio: 3 / 4;
}
/* 缩小版：限制高度 */
.card-grid.small .card-cover {
  height: 200px;
  aspect-ratio: 4 / 3;
}

/* 通用模块样式 */
.content-section {
  margin-top: 10px;
  background: #fff;
  padding: 10px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

/* 页面布局 */
.game-section {
  display: flex;
  gap: 20px;
  margin-top: 30px;
}

/* 左边游戏区 */
.game-left {
  flex: 1.5;
}

/* 标签切换 */
.tabs {
  display: flex;
  align-items: center;
  margin-bottom: 10px;
}

.tabs button {
  margin-right: 10px;
  padding: 6px 12px;
  border: none;
  background: #f0f0f0;
  cursor: pointer;
  border-radius: 6px;
}
.tabs button.active {
  background: #333;
  color: white;
}

.tabs .more-btn{
  margin-left: auto;
  background: #fff;
  color: #333;
  border: 1px solid #ccc;
  border-radius: 999px;
  padding: 6px 16px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s ease;
}

/* 游戏列表 */
.game-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

/* 单个卡片 */
.game-card {
  display: flex;
  align-items: center;
  background: #fff;
  border: 1px solid #eee;
  border-radius: 6px;
  padding: 6px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.game-card:hover {
   transform: translateY(-3px);
}

/* 封面 */
.game-cover {
  width: 60px;
  height: 80px;
  object-fit: cover;
  border-radius: 4px;
  margin-right: 10px;
}

/* 信息 */
.game-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.game-title {
  font-size: 14px;
  font-weight: bold;
  color: #333;
  margin-bottom: 4px;
}
.game-type {
  font-size: 12px;
  color: #333;
  margin-bottom: 4px;
}
.game-date {
  font-size: 12px;
  color: #888;
}

/* 右边资讯 */
.game-right {
  flex: 1.5;
}
.news-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.news-list {
  margin-top: 10px;
  list-style: none;
  padding: 0;
}
.news-list li {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  cursor: pointer;
  color: #333;
  font-size: 14px;
}
.news-list li:hover {
  color: #409eff;
}
.news-list li:not(:last-child) {
  border-bottom: 1px solid #eee;
}

.news-title {
  flex: 1;
  font-weight: 500;
}
.news-date {
  font-size: 12px;
  color: #888;
  margin-left: 10px;
  white-space: nowrap;
}


/* 返回顶部按钮 */
.back-to-top{
  position: fixed;
  bottom: 50px;
  right: 30px;
  background: #409eff;
  color: white;
  border: none;
  cursor: pointer;
}


</style>
