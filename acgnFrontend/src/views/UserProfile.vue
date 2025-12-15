<template>
  <div class="user-page">
    <div class="user-Profile-container" v-if="user">
      <!-- 用户基本信息 -->
      <div class="user-header">
        <img :src="user.avatar ? joinUrl(BASE_URL, user.avatar) : defaultAvatar" alt="avatar" class="avatar" />
        <div class="user-info">
          <!-- 用户名 -->
          <h2 class="username">{{ user.username }}</h2>

          <div class="info-row">
            <span>UID: {{ user.uid }}</span>
            <span>性别: {{ genderText }}</span>
            <span>
        类型:
        <span :class="user.vip === 1 ? 'vip' : 'normal'">
          {{ user.vip === 1 ? "会员用户" : "普通用户" }}
        </span>
      </span>
            <el-button type="primary" size="small" @click="editUser" class="edit-user-btn">
              编辑用户信息
            </el-button>
          </div>
        </div>
      </div>

      <!-- 功能模块导航 -->
      <el-menu
          class="feature-menu"
          mode="horizontal"
          :default-active="activeTab"
          @select="handleSelect"
      >
        <el-menu-item index="dynamic">动态</el-menu-item>
        <el-menu-item index="favorite">收藏夹</el-menu-item>
        <el-menu-item index="history">观看历史</el-menu-item>
        <el-menu-item index="settings">页面设置</el-menu-item>
      </el-menu>

      <div class="feature-content">
        <!-- 左侧分类 -->
        <div class="sidebar">
          <el-menu
              :default-active="activeSubTab"
              @select="handleSubSelect"
              class="sub-menu"
          >
            <el-menu-item v-for="item in currentSubTabs" :key="item.key" :index="item.key">
              {{ item.label }}
            </el-menu-item>
          </el-menu>
        </div>

        <!-- 右侧主要内容 -->
        <div class="main-content">

          <ContentState
              :loading="isLoading"
              :error="loadError"
              :empty="contentList.length === 0"
              @retry="loadContent"
          >
            <template #default>
              <!-- 内容卡片 -->
              <el-card
                  v-for="card in contentList"
                  :key="card.id"
                  class="content-card"
                  shadow="hover"
              >
                <div class="card-content">
                  <!-- 左侧封面 -->
                  <div class="cover-wrapper">
                    <span class="tag">{{ card.type }}</span>
                    <img :src="card.cover" alt="cover" class="cover" />
                  </div>
                  <!-- 右侧信息 -->
                  <div class="detail">
                    <!-- 标题 + 操作按钮 -->
                    <div class="detail-header">
                      <h3 class="title">{{ card.title }}</h3>
                      <el-dropdown trigger="click">
                        <span class="more-btn">⋮</span>
                        <template #dropdown>
                          <el-dropdown-menu>
                            <el-dropdown-item>收藏</el-dropdown-item>
                            <el-dropdown-item>分享</el-dropdown-item>
                            <el-dropdown-item divided>举报</el-dropdown-item>
                          </el-dropdown-menu>
                        </template>
                      </el-dropdown>
                    </div>

                    <!-- 内容信息 -->
                    <p v-if="card.episodes">集数: {{ card.episodes }}</p>
                    <p v-if="card.updateTime">更新时间: {{ card.updateTime }}</p>
                    <p class="descr">{{ card.descr }}</p>
                  </div>
                </div>
              </el-card>
            </template>
          </ContentState>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import request, { BASE_URL } from "@/api/request.js";
import { fetchMyGameLibrary, fetchMyGameWishlist } from "@/api/gameInteraction";
import { testData } from "@/js/testData.js"
import ContentState from "@/components/ContentState.vue";

const route = useRoute();
const router = useRouter();

import defaultAvatar from "@/assets/avatar.png"
const user = ref(null);

const joinUrl = (base, path) => {
  if (!path) return base
  return `${base.replace(/\/+$/, '')}/${String(path).replace(/^\/+/, '')}`
}
const currentSubTabs = computed(() => subTabs[activeTab.value] || [{ key: "all", label: "全部" }])


// 性别文字
const genderText = computed(() => {
  if (!user.value) return "未知";
  if (user.value.gender === 0) return "女";
  if (user.value.gender === 1) return "男";
  return "未知";
});

// 功能模块
const activeTab = ref("dynamic");
const activeSubTab = ref("all");

const subTabs = {
  dynamic: [
    { key: "all", label: "全部" },
    { key: "anime", label: "番剧" },
    { key: "comic", label: "漫画" },
    { key: "novel", label: "小说" },
    { key: "game", label: "游戏资讯" },
  ],
  favorite: [
      { key: "all", label: "全部收藏" },
      { key: "anime", label: "番剧收藏" },
      { key: "comic", label: "漫画收藏" },
      { key: "novel", label: "小说收藏" },
      { key: "game-library", label: "游戏库" },
      { key: "game-wishlist", label: "游戏愿望单" }
  ],
  history: [
      { key: "all", label: "全部记录" }
  ],
  settings: [{ key: "all", label: "设置选项" }],
};

// 模拟内容列表
const contentList = ref([]);
const myGameLibrary = ref([])
const myWishlist = ref([])

// 加载用户信息
const loadUser = async () => {
  try {
    const uid = route.params.uid;
    if (!uid) {
      ElMessage.error("缺少用户ID");
      router.push("/home");
      return;
    }

    const res = await request.get(`/user/${uid}`);
    if (res.code === 200) {
      user.value = res.data;
    } else {
      ElMessage.error(res.message || "用户信息加载失败");
    }
  } catch (e) {
    console.error("加载用户信息失败", e);
    ElMessage.error("请求失败，请稍后再试");
  }
};

const isLoading = ref(false)
const loadError = ref(null)
const toDateText = (value) => {
  if (!value) return ""
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ""
  return date.toISOString().split("T")[0]
}

const mapGameItemToCard = (item, typeLabel) => ({
  id: item.contentId || item.gameId,
  type: typeLabel,
  title: item.title,
  cover: item.coverUrl,
  descr: item.platformText || "",
  updateTime: toDateText(item.releaseDate),
})

async function loadMyGameLibrary(page = 1) {
  const res = await fetchMyGameLibrary(page, 20)
  if (res.code === 200) {
    myGameLibrary.value = res.data?.items || []
    return
  }
  throw new Error(res.message || "加载游戏库失败")
}

async function loadMyWishlist(page = 1) {
  const res = await fetchMyGameWishlist(page, 20)
  if (res.code === 200) {
    myWishlist.value = res.data?.items || []
    return
  }
  throw new Error(res.message || "加载愿望单失败")
}

async function loadContent() {
  isLoading.value = true
  loadError.value = null

  try {
    if (activeTab.value === "favorite" && activeSubTab.value === "game-library") {
      await loadMyGameLibrary()
      contentList.value = myGameLibrary.value.map(item => mapGameItemToCard(item, "游戏库"))
    } else if (activeTab.value === "favorite" && activeSubTab.value === "game-wishlist") {
      await loadMyWishlist()
      contentList.value = myWishlist.value.map(item => mapGameItemToCard(item, "愿望单"))
    } else {
      const allData = testData[activeTab.value] || []
      contentList.value = activeSubTab.value === "all"
          ? allData
          : allData.filter(item => item.category === activeSubTab.value)
    }
  } catch (e) {
    console.error("加载失败", e)
    loadError.value = e?.message || "未知错误"
  } finally {
    isLoading.value = false
  }
}

// 事件
function handleSelect(tab) {
  activeTab.value = tab
  const list = subTabs[tab] || [{ key: "all", label: "全部" }]
  activeSubTab.value = list[0]?.key || "all"
  loadContent()
}

function handleSubSelect(sub) {
  activeSubTab.value = sub;
  loadContent();
}
function editUser() {
  if (user.value) {
    router.push(`/user/${user.value.uid}/edit`);
  }
}

// 挂载时加载
onMounted(() => {
  loadUser();
  loadContent();
});
</script>

<style scoped>

.user-page{
  display: flex;
  flex-direction: column;
  background: #f9f9f9;
  min-height: 100vh;
}
.user-Profile-container {
  padding: 20px;
  max-width: 1600px;
  min-width: 1200px;

}
.user-header {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
  background: #fff;
  padding: 10px;
  border-radius: 8px;
  box-shadow: 0 3px 10px rgba(0, 0, 0, 0.1);
}
.avatar {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  margin-right: 20px;
}
.user-info h2 {
  margin: 0;
}
.vip {
  color: #e6a23c;
  font-weight: bold;
}
.normal {
  color: #606266;
}
.edit-user-btn{
  transition: all 0.2s ease;
}
.edit-user-btn:hover{
  transform: scale(1.05);
}

.feature-menu {
  margin-bottom: 20px;
}
.feature-content {
  display: flex;
}
.sidebar {
  width: 200px;
  margin-right: 20px;
}
.main-content {
  flex: 1;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 16px;
}
.content-card {
  border-radius: 10px;
}

/* 用户信息区 */
.user-info .username {
  margin: 0 0 8px 0;
}

.info-row {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}

/* 主内容卡片：单列 */
.main-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 800px;
  min-width: 400px;
}

/* 每个卡片 */
.content-card {
  border-radius: 8px;
}

/* 卡片布局：左图右文 */
.card-content {
  display: flex;
  align-items: flex-start;
  gap: 16px;
}
.card-content p {
  margin: 0px;
  padding: 5px;
}

/* 封面 */
.cover-wrapper {
  position: relative;
  flex: 1;
  max-width: 40%; /* 左右比例 1:1.5 */
  aspect-ratio: 16 / 9; /* 强制16:9 */
}
.cover {
  width: 100%;
  height: 100%;
  border-radius: 6px;
  object-fit: cover;
}

/* 左上角标签 */
.tag {
  position: absolute;
  top: 6px;
  left: 6px;
  background: #409EFF;
  color: #fff;
  font-size: 12px;
  padding: 2px 6px;
  border-radius: 4px;
  font-weight: bold;
}

/* 右侧信息 */
.detail {
  flex: 1.5;
  display: flex;
  flex-direction: column;
  justify-content: flex-start;
  gap: 6px;
  overflow: hidden;
}

/* 标题+按钮一行 */
.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.title {
  font-size: 16px;
  font-weight: bold;
  margin: 0;
  flex: 1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 三点按钮 */
.more-btn {
  cursor: pointer;
  font-size: 18px;
  padding: 4px;
  user-select: none;
}

/* 描述文字省略号 */
.descr {
  font-size: 14px;
  color: #666;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2; /* 限制2行 */
  -webkit-box-orient: vertical;
}
</style>
