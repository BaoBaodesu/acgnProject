<template>
  <div class="navbar-wrapper">
    <header class="navbar">
      <!-- 宸︿晶 logo -->
      <div class="logo" @click="goHome">
        <img :src="logo" alt="ACGN Logo" />
        <span class="site-name">ACGN Station</span>
      </div>

      <!-- 鑿滃崟 -->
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


      <!-- 鎼滅储妗?-->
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

      <!-- 杩蜂綘闊充箰鎾斁鍣細浠呯櫥褰曚笖璁剧疆寮€鍚笖鏈夊綋鍓嶆洸鐩椂鏄剧ず -->
      <NavbarMiniPlayer v-if="isLoggedIn && showNavbarPlayer && playerStore.currentTrack" />

      <!-- 鍔熻兘鎸夐挳 -->
      <div class="user-actions">
        <span class="action" @click="goRanking">排行榜</span>
        <span v-if="isLoggedIn" class="action" @click="goHistory">历史</span>
        <NotifyBell v-if="isLoggedIn" />

        <!-- 用户未登录 -->
        <button v-if="!isLoggedIn" class="login-btn" @click="goLogin">登录</button>

        <!-- 鐢ㄦ埛宸茬櫥褰?-->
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
              <!-- 椤堕儴锛氬ご鍍?+ 鐢ㄦ埛鍚?-->
              <div class="dropdown-header" >
                <img :src="avatarUrl" class="dropdown-avatar" />
                <span class="username">{{ username }}</span>
              </div>

              <!-- 浼氬憳/鐐规暟 -->
              <div class="dropdown-vip">
                <button class="vip-btn" @click.stop="handleCommand('vip')">
                  {{ isVip ? "查看高级会员福利" : "购买高级会员" }}
                </button>
                <button class="points-btn" @click.stop="handleCommand('points')">
                  点数记录
                </button>
              </div>

              <!-- 鑿滃崟鍐呭 -->
              <ul class="dropdown-list">
                <li @click="handleCommand('profile')">个人中心</li>
                <li @click="handleCommand('history')">历史记录</li>
                <li @click="handleCommand('favorites')">收藏夹</li>
                <li @click="handleCommand('settings')">设置</li>
              </ul>

              <!-- 搴曢儴锛氶€€鍑?-->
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

// 闈欐€佽祫婧愬缓璁敤 URL 瑙ｆ瀽锛岄伩鍏嶅湪鐢熶骇鐜涓嬬浉瀵硅矾寰勫け鏁?
const logo = new URL("@/assets/logo.png", import.meta.url).href
const defaultAvatar = new URL("@/assets/avatar.png", import.meta.url).href

// 鐢?Pinia 椹卞姩鐨勭姸鎬?
const isLoggedIn = computed(() => userStore.isLoggedIn || !!getToken())
const isVip = computed(() => userStore.user?.vip === 1)
const isAdminOrSuper = computed(() => userStore.isAdminOrSuper)
const username = computed(() => userStore.user?.nickname || userStore.user?.username || "")

// 澶村儚瀹屾暣鍦板潃锛氭敮鎸?http/https 鎴栫浉瀵硅矾寰勬嫾 BASE_URL
const avatarUrl = computed(() => {
  const a = userStore.user?.avatar
  if (!a) return defaultAvatar
  return /^https?:\/\//i.test(a) ? a : `${BASE_URL}${a}`
})

// 棣栨鎸傝浇鏃跺皾璇曟媺鍙栫敤鎴蜂俊鎭?
onMounted(async () => {
  const token = getToken()
  const uid = localStorage.getItem("uid")
  if (token && uid && !userStore.isLoggedIn) {
    await userStore.fetchByUid(uid)
  }
})

// // 鑾峰彇鐢ㄦ埛淇℃伅锛堢櫥褰曞悗璋冪敤锛?
// const fetchUserInfo = async () => {
//   try {
//     const token = localStorage.getItem("token")
//     if (!token) {
//       console.log("鏈櫥褰曪紝璺宠繃鑾峰彇鐢ㄦ埛淇℃伅")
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
//     console.error("鑾峰彇鐢ㄦ埛淇℃伅澶辫触", e)
//   }
// }



const goUserProfile = () => {
  const uid = localStorage.getItem("uid") || userStore.user?.uid || "0";
  router.push(`/user/${uid}`);
};


// 涓嬫媺鑿滃崟浜嬩欢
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
        // 鐐瑰嚮纭畾鎵嶄細鎵ц涓嬮潰

        try {
          await request.post("/user/logout")
        } catch (error) {
          console.warn("璋冪敤娉ㄩ攢鎺ュ彛澶辫触", error)
        }

        clearAuth()
        userStore.clear()
        ElMessage.success("已退出登录")
        router.replace({ name: "LoginRegister" })
      } catch {
        // 鐐瑰嚮鍙栨秷
        ElMessage.info("已取消退出")
      }
      break
    case "vip":
      router.push({ name: "MembershipCenter" })
      break
    case "points":
      router.push({ name: "MyPointsLogs" })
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

// 鍔熻兘鍑芥暟
const goLogin = () => {
  router.push({ name: "LoginRegister", query: { redirect: router.currentRoute.value.fullPath } })
}
const goHistory = () => {
  if (!isLoggedIn.value) {
    ElMessage.warning("请先登录后再查看历史记录")
    goLogin()
    return
  }
  router.push({ name: "History" })
}
const goRanking = () => router.push("/ranking")
const goHome = () => router.push("/home")

const handleSearch = () => {
  const q = searchQuery.value.trim()
  if (!q) return
  router.push({ name: "SearchResult", query: { q, type: "all" } })
}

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

/* 鑿滃崟 */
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


/* 鎼滅储妗嗗鍣?*/
.search-bar {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: center; /* 纭繚杈撳叆妗嗗拰鎸夐挳鍨傜洿灞呬腑 */
  position: relative;
}

/* 杈撳叆妗?*/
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

/* 鎼滅储鎸夐挳 - 淇敼閮ㄥ垎 */
.search-bar .search-button {
  /* 绉婚櫎缁濆瀹氫綅锛岃瀹冭嚜鐒舵帓鍦?input 鍙宠竟 */
  position: static;
  transform: none;

  /* 娣诲姞宸﹁竟璺濓紝涓庤緭鍏ユ闅斿紑 */
  margin-left: 10px;

  /* 鎸夐挳鍩虹鏍峰紡 */
  border: none;
  background: transparent;
  color: #94a3b8;
  cursor: pointer;
  padding: 8px; /* 绋嶅井澧炲姞鐐瑰嚮鑼冨洿 */
  border-radius: 50%; /* 鍦嗗舰鎮仠鏁堟灉 */

  /* 纭繚鎸夐挳涓嶈鍘嬬缉 */
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.search-bar .search-button:hover {
  color: #e2e8f0;
  background: rgba(148, 163, 184, 0.2); /* 鎮仠鑳屾櫙鑹茬◢寰姞娣?*/
}

.search-bar .icon {
  width: 20px; /* 绋嶅井璋冨ぇ涓€鐐瑰浘鏍?*/
  height: 20px;
}

/* 鐢ㄦ埛鎿嶄綔鍖?*/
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

/* 鐧诲綍鎸夐挳 */
.login-btn {
  padding: 5px 12px;
  border: none;
  background-color: #3596e5;
  border-radius: 4px;
  cursor: pointer;
}

/* 鑿滃崟瀹瑰櫒 */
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

/* 椤堕儴澶村儚+鐢ㄦ埛鍚?*/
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

/* 浼氬憳/鐐规暟鎸夐挳 */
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

/* 鑿滃崟鍒楄〃 */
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

/* 搴曢儴閫€鍑?*/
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



