<template>
  <div class="navbar-wrapper">
    <header class="navbar">
      <!-- 左侧 logo -->
      <div class="logo" @click="goHome">
        <img :src="logo" alt="ACGN Logo" />
        <span class="site-name">ACGN Station</span>
      </div>

      <!-- 菜单 -->
      <nav class="menu">
        <ul>
          <li>
            <router-link to="/home">首页</router-link>
          </li>
          <li>
            <router-link to="/anime">番剧</router-link>
          </li>
          <li>
            <router-link to="/comic">漫画</router-link>
          </li>
          <li>
            <router-link to="/novel">轻小说</router-link>
          </li>
          <li>
            <router-link to="/game">游戏</router-link>
          </li>
          <li>
            <router-link to="/music">音乐</router-link>
          </li>
        </ul>
      </nav>


      <!-- 搜索框 -->
      <form class="search-bar" @submit.prevent="handleSearch">
        <input
            type="text"
            v-model="searchQuery"
            placeholder="搜索番剧 / 漫画 / 小说 / 游戏 / 音乐 / 用户"
        />
        <button type="submit" class="search-button">
          <MagnifyingGlassIcon class="icon" />
        </button>
      </form>

      <!-- 迷你音乐播放器：仅登录且设置开启且有当前曲目时显示 -->
      <NavbarMiniPlayer v-if="isLoggedIn && showNavbarPlayer && playerStore.currentTrack" />

      <!-- 功能按钮 -->
      <div class="user-actions">
        <span class="action" @click="goRanking">排行榜</span>
        <span v-if="isLoggedIn" class="action" @click="goHistory">历史</span>
        <NotifyBell v-if="isLoggedIn" />

        <!-- 用户未登录 -->
        <button v-if="!isLoggedIn" class="login-btn" @click="goLogin">登录</button>

        <!-- 用户已登录 -->
        <el-dropdown
            v-if="isLoggedIn"
            trigger="hover"
            placement="bottom-end"
            @command="handleCommand"
            :show-timeout="200"
            :hide-timeout="300"
        >
      <span class="el-dropdown-link" @click="goUserProfile">
        <img :src="avatarUrl" alt="用户头像" class="avatar" />
      </span>
          <template #dropdown>
            <div class="dropdown">
              <!-- 顶部：头像 + 用户名 -->
              <div class="dropdown-header" >
                <img :src="avatarUrl" class="dropdown-avatar" />
                <span class="username">{{ username }}</span>
              </div>

              <!-- 会员/点数 -->
              <div class="dropdown-vip">
                <button class="vip-btn" @click.stop="handleCommand('vip')">
                  {{ isVip ? "查看高级会员福利" : "购买高级会员" }}
                </button>
                <button class="points-btn" @click.stop="handleCommand('points')">
                  购买点数
                </button>
              </div>

              <!-- 菜单内容 -->
              <ul class="dropdown-list">
                <li @click="handleCommand('profile')">个人中心</li>
                <li @click="handleCommand('history')">历史记录</li>
                <li @click="handleCommand('favorites')">收藏夹</li>
                <li @click="handleCommand('settings')">设置</li>
              </ul>

              <!-- 底部：退出 -->
              <div
                  v-if="isAdminOrSuper"
                  class="goManage-footer"
                  @click="handleCommand('goManage')"
              >
                返回管理平台
              </div>
              <div class="dropdown-footer" @click="handleCommand('logout')">
                退出登录
              </div>
            </div>
          </template>
        </el-dropdown>
      </div>
    </header>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from "vue"
import { useRoute, useRouter } from "vue-router";
import request, { BASE_URL } from "@/api/request.js"
import { ElMessageBox, ElMessage } from "element-plus"
import { useUserStore } from "@/js/user.js"
import { useMusicPlayerStore } from "@/stores/useMusicPlayerStore"
import { useUserSettingsStore } from "@/stores/useUserSettingsStore"
import { getToken, clearAuth } from "@/js/auth.js"
import NotifyBell from "./notify/NotifyBell.vue"
import NavbarMiniPlayer from "./NavbarMiniPlayer.vue"
import { MagnifyingGlassIcon } from "@heroicons/vue/24/outline"

const router = useRouter()
const route = useRoute()
const menuItems = ["首页", "动画", "漫画", "游戏"]
const searchQuery = ref(route.query.q ? String(route.query.q) : "")
const userStore = useUserStore()
const playerStore = useMusicPlayerStore()
const settingsStore = useUserSettingsStore()
const showNavbarPlayer = computed(() => settingsStore.showNavbarPlayer)

// 静态资源建议用 URL 解析，避免在生产环境下相对路径失效
const logo = new URL("@/assets/logo.png", import.meta.url).href
const defaultAvatar = new URL("@/assets/avatar.png", import.meta.url).href

// 由 Pinia 驱动的状态
const isLoggedIn = computed(() => userStore.isLoggedIn || !!getToken())
const isVip = computed(() => userStore.user?.vip === 1)
const isAdminOrSuper = computed(() => userStore.isAdminOrSuper)
const username = computed(() => userStore.user?.nickname || userStore.user?.username || "")

// 头像完整地址：支持 http/https 或相对路径拼 BASE_URL
const avatarUrl = computed(() => {
  const a = userStore.user?.avatar
  if (!a) return defaultAvatar
  return /^https?:\/\//i.test(a) ? a : `${BASE_URL}${a}`
})

// 首次挂载时尝试拉取用户信息
onMounted(async () => {
  const token = getToken()
  const uid = localStorage.getItem("uid")
  if (token && uid && !userStore.isLoggedIn) {
    await userStore.fetchByUid(uid)
  }
})

// // 获取用户信息（登录后调用）
// const fetchUserInfo = async () => {
//   try {
//     const token = localStorage.getItem("token")
//     if (!token) {
//       console.log("未登录，跳过获取用户信息")
//       return
//     }
//
//     const res = await request.get("/user/info")
//     if (res.code === 200) {
//       const user = res.data
//       avatarUrl.value = user.avatar ? `${BASE_URL}${user.avatar}` : defaultAvatar
//       avatar.value = user.avatar
//       username.value = user.nickname || user.username
//       isVip.value = user.vip === 1
//       isLoggedIn.value = true
//     }
//   } catch (e) {
//     console.error("获取用户信息失败", e)
//   }
// }



const goUserProfile = () => {
  const uid = localStorage.getItem("uid") || userStore.user?.uid || "0";
  router.push(`/user/${uid}`);
};


// 下拉菜单事件
const handleCommand = async (command) => {
  switch (command) {
    case "goManage":
      useMusicPlayerStore().pause()
      router.push("/admin/dashboard")
      break
    case "logout":
      try {
        await ElMessageBox.confirm(
            "确定要退出登录吗？",
            "提示",
            {
              confirmButtonText: "确定",
              cancelButtonText: "取消",
              type: "warning",
            }
        )
        // 点击确定才会执行下面

        try {
          await request.post("/user/logout")
        } catch (error) {
          console.warn("调用注销接口失败", error)
        }

        clearAuth()
        userStore.clear()
        ElMessage.success("已退出登录")
        router.replace({ name: "LoginRegister" })
      } catch {
        // 点击取消
        ElMessage.info("已取消退出")
      }
      break
    case "history":
      goHistory()
      break
    case "profile":
      const uid = localStorage.getItem("uid")
      router.push(`/user/${uid}`)
      break
    case "settings":
      const settingsUid = localStorage.getItem("uid") || userStore.user?.uid || "0"
      router.push({ path: `/user/${settingsUid}`, query: { tab: "settings" } })
      break
    case "favorites":
      const favUid = localStorage.getItem("uid") || userStore.user?.uid || "0"
      router.push({ path: `/user/${favUid}`, query: { tab: "favorite" } })
      break
    default:
      console.log("Command:", command)
  }
}

// 功能函数
const goLogin = () => {
  router.push({ name: "LoginRegister", query: { redirect: router.currentRoute.value.fullPath } })
}
const goProfile = () => console.log("进入个人中心")
const goHistory = () => {
  if (!isLoggedIn.value) {
    ElMessage.warning("请先登录后再查看历史记录")
    goLogin()
    return
  }
  router.push({ name: "History" })
}
const goRanking = () => router.push("/ranking")
const goFavorites = () => console.log("进入收藏夹")
const goSettings = () => console.log("进入设置")
const goVipPage = () => console.log("查看会员福利")
const buyVip = () => console.log("购买会员")
const buyPoints = () => console.log("购买点数")
const goHome = () => router.push("/home")

const handleSearch = () => {
  const q = searchQuery.value.trim()
  if (!q) return
  router.push({ name: "SearchResult", query: { q, type: "all" } })
}

// el-dropdown 的命令分发
// const handleCommand = (cmd) => {
//   switch (cmd) {
//     case "vip": isVip.value ? goVipPage() : buyVip(); break
//     case "points": buyPoints(); break
//     case "profile": goProfile(); break
//     case "history": goHistory(); break
//     case "favorites": goFavorites(); break
//     case "settings": goSettings(); break
//     case "logout": logout(); break
//   }
//   router.push("/login")
// }



</script>

<style scoped>
.navbar-wrapper {
  --navbar-height: 76px;
  position: relative;
  display: block;
  width: 100%;
}
.navbar {
  background: #000;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 20px;
  gap: 20px;
  width: 100%;
  min-width: 100%;
  box-sizing: border-box;
  min-height: var(--navbar-height);
  z-index: 800;
}


/* logo */
.logo {
  display: flex;
  align-items: center;
  cursor: pointer;
}
.logo img {
  height: 35px;
  margin-right: 8px;
}

/* 菜单 */
.menu ul {
  display: flex;
  list-style: none;
  gap: 20px;
  margin: 0;
  padding: 0;
  white-space: nowrap;
  flex-wrap: nowrap;
}

.menu ul li a {
  color: #fff;
  text-decoration: none;
}
.menu ul li a.router-link-active {
  font-weight: bold;
  border-bottom: 2px solid #ffcc00;
}


/* 搜索框容器 */
.search-bar {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: center; /* 确保输入框和按钮垂直居中 */
  position: relative;
}

/* 输入框 */
.search-bar input {
  padding: 8px 14px;
  width: 360px;
  max-width: 80%;
  border-radius: 9999px;
  border: 1px solid #334155;
  background: #0f172a;
  color: #e2e8f0;
  transition: border-color 0.2s ease;
}

.search-bar input:focus {
  outline: none;
  border-color: #3b82f6;
}

/* 搜索按钮 - 修改部分 */
.search-bar .search-button {
  /* 移除绝对定位，让它自然排在 input 右边 */
  position: static;
  transform: none;

  /* 添加左边距，与输入框隔开 */
  margin-left: 10px;

  /* 按钮基础样式 */
  border: none;
  background: transparent;
  color: #94a3b8;
  cursor: pointer;
  padding: 8px; /* 稍微增加点击范围 */
  border-radius: 50%; /* 圆形悬停效果 */

  /* 确保按钮不被压缩 */
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.search-bar .search-button:hover {
  color: #e2e8f0;
  background: rgba(148, 163, 184, 0.2); /* 悬停背景色稍微加深 */
}

.search-bar .icon {
  width: 20px; /* 稍微调大一点图标 */
  height: 20px;
}

/* 用户操作区 */
.user-actions {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-right: 5%;
  position: relative;
}
.user-actions .action {
  cursor: pointer;
}
.user-actions .avatar {
  width: 35px;
  height: 35px;
  border-radius: 50%;
  cursor: pointer;
}

/* 登录按钮 */
.login-btn {
  padding: 5px 12px;
  border: none;
  background-color: #3596e5;
  border-radius: 4px;
  cursor: pointer;
}

/* 菜单容器 */
.dropdown {
  width: 220px;
  background: #fff;
  border: 1px solid #eee;
  border-radius: 8px;
  box-shadow: 0 4px 10px rgba(0,0,0,0.1);
  z-index: 100;
  padding: 10px 0;
  color: #000;
}

/* 顶部头像+用户名 */
.dropdown-header {
  display: flex;
  align-items: center;
  padding: 10px;
}
.dropdown-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
}
.username {
  margin-left: 10px;
  font-weight: bold;
}

.avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
}
.dropdown-avatar {
  width: 60px;
  height: 60px;
  border-radius: 50%;
}

/* 会员/点数按钮 */
.dropdown-vip {
  display: flex;
  justify-content: space-around;
  margin: 10px 0;
}
.vip-btn, .points-btn {
  padding: 5px 8px;
  font-size: 12px;
  border: none;
  color: #454545;
  font-weight: bold;
  border-radius: 4px;
  cursor: pointer;
}
.vip-btn {
  background-color: #ffcc00;
}
.points-btn {
  background-color: #e3e3e3;
}

/* 菜单列表 */
.dropdown-list {
  list-style: none;
  padding: 0;
  margin: 0;
}
.dropdown-list li {
  padding: 8px 15px;
  cursor: pointer;
  font-weight: bold;
  color: #454545;
}
.dropdown-list li:hover {
  background-color: #f5f5f5;
}

/* 底部退出 */
.dropdown-footer {
  padding: 10px 15px;
  text-align: center;
  color: #d33;
  cursor: pointer;
  font-weight: bold;
  border-top: 1px solid #eee;
}
.dropdown-footer:hover {
  background-color: #f5f5f5;
}
.goManage-footer {
  padding: 10px 15px;
  text-align: center;
  color: #3382dd;
  cursor: pointer;
  font-weight: bold;
  border-top: 1px solid #eee;
}
.goManage-footer:hover {
  background-color: #f5f5f5;
}
</style>
