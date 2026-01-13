<template>
  <el-header
    style="background: #fff; padding: 0 20px; display: flex; justify-content: space-between; align-items: center;"
  >
    <!-- 左侧标题 -->
    <h3>{{ pageTitle }}</h3>

    <!-- 右侧管理员信息 -->
    <el-dropdown trigger="click">
      <span
          class="el-dropdown-link"
          style="cursor: pointer; display: flex; align-items: center;"
      >
        <el-avatar :src="avatarUrl || defaultAvatar" size="medium" />
      </span>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item @click="goHome">Home</el-dropdown-item>
          <el-dropdown-item @click="goGithub">Github</el-dropdown-item>
          <el-dropdown-item @click="goDocs">Docs</el-dropdown-item>
          <el-dropdown-item divided @click="logout" style="color: red;"
          >Log Out</el-dropdown-item
          >
        </el-dropdown-menu>
      </template>
    </el-dropdown>
  </el-header>

  <el-container style="height: 100vh;">
    <!-- 左侧菜单 -->
    <el-aside width="220px" style="background-color: #f5f5f5;">
      <el-menu
        :default-openeds="['0', '1', '2', '3', '4', '5', '6', '8', '9']"
        :default-active="activeMenu"
        @select="handleSelect"
      >
        <!-- 首页管理（暂留占位） -->
        <el-sub-menu index="0">
          <template #title>
            <i class="el-icon-s-home"></i>
            <span>首页管理</span>
          </template>
          <el-menu-item index="0-1">轮播图</el-menu-item>
          <el-menu-item index="0-2">今日推荐专辑</el-menu-item>
          <el-menu-item index="0-3">每日一卦 + 日期</el-menu-item>
          <el-menu-item index="0-4">今日推荐</el-menu-item>
          <el-menu-item index="0-5">最新更新</el-menu-item>
          <el-menu-item index="0-6">热门动画</el-menu-item>
          <el-menu-item index="0-7">热门漫画</el-menu-item>
          <el-menu-item index="0-8">热门小说</el-menu-item>
          <el-menu-item index="0-9">游戏中心</el-menu-item>
          <el-menu-item index="0-10">最新资讯</el-menu-item>
          <el-menu-item index="0-11">热门排行</el-menu-item>
        </el-sub-menu>

        <!-- 用户管理 -->
        <el-sub-menu index="1">
          <template #title>
            <i class="el-icon-user"></i>
            <span>用户管理</span>
          </template>
          <el-menu-item index="1-1">用户列表</el-menu-item>
          <el-menu-item index="1-2">管理员管理</el-menu-item>
        </el-sub-menu>

        <!-- 视频管理 -->
        <el-sub-menu index="2">
          <template #title>
            <i class="el-icon-video-camera"></i>
            <span>视频管理</span>
          </template>
          <el-menu-item index="2-1">视频列表</el-menu-item>
          <el-menu-item index="2-2">上传视频</el-menu-item>
        </el-sub-menu>

        <!-- 番剧管理 -->
        <el-sub-menu index="3">
          <template #title>
            <i class="el-icon-film"></i>
            <span>番剧管理</span>
          </template>
          <el-menu-item index="3-1">番剧列表</el-menu-item>
          <el-menu-item index="3-4">新番管理</el-menu-item>
        </el-sub-menu>

        <!-- 漫画管理 -->
        <el-sub-menu index="4">
          <template #title>
            <i class="el-icon-notebook-2"></i>
            <span>漫画管理</span>
          </template>
          <el-menu-item index="4-1">漫画列表</el-menu-item>
          <el-menu-item index="4-2">添加漫画</el-menu-item>
        </el-sub-menu>

        <!-- 游戏管理：这里挂我们新建的几个组件 -->
        <el-sub-menu index="5">
          <template #title>
            <i class="el-icon-s-help"></i>
            <span>游戏管理</span>
          </template>
          <el-menu-item index="5-1">游戏列表</el-menu-item>
          <el-menu-item index="5-2">游戏平台</el-menu-item>
          <el-menu-item index="5-3">游戏新闻</el-menu-item>
          <el-menu-item index="5-4">首页游戏配置</el-menu-item>
        </el-sub-menu>

        <!-- 小说管理 -->
        <el-sub-menu index="6">
          <template #title>
            <i class="el-icon-reading"></i>
            <span>小说管理</span>
          </template>
          <el-menu-item index="6-1">小说列表</el-menu-item>
          <el-menu-item index="6-2">添加小说</el-menu-item>
        </el-sub-menu>

        <!-- 标签管理 -->
        <el-sub-menu index="8">
          <template #title>
            <i class="el-icon-setting"></i>
            <span>标签管理</span>
          </template>
          <el-menu-item index="8-1">标签管理</el-menu-item>
        </el-sub-menu>

        <!-- 系统设置 -->
        <el-sub-menu index="9">
          <template #title>
            <i class="el-icon-setting"></i>
            <span>系统设置</span>
          </template>
          <el-menu-item index="9-1">后台偏好设置</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>

    <!-- 右侧内容 -->
    <el-container>
      <el-main style="background: #fff;">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request, { BASE_URL } from '@/api/request.js'
import { clearAuth } from '@/js/auth.js'

const router = useRouter()
const route = useRoute()

const activeMenu = ref(route.meta?.menuIndex || '1-1')
const pageTitle = ref(route.meta?.title || '管理后台')

const avatarUrl = ref('')
const defaultAvatar = '/src/assets/avatar.png'

// 获取管理员信息
const fetchAdminInfo = async () => {
  try {
    const uid = localStorage.getItem('uid')
    if (!uid) return

    const res = await request.get('/user/info', { params: { uid } })
    if (res.code === 200) {
      avatarUrl.value = res.data.avatar ? `${BASE_URL}${res.data.avatar}` : defaultAvatar
    }
  } catch (e) {
    console.error('获取管理员信息失败', e)
    avatarUrl.value = defaultAvatar
  }
}

// 退出登录
const logout = async () => {
  try {
    await request.post('/user/logout')
  } catch (error) {
    console.warn('注销失败', error)
  } finally {
    clearAuth()
    ElMessage.success('已退出登录')
    router.replace({ name: 'LoginRegister' })
  }
}

// 其他导航
const goHome = () => {
  window.location.href = '/'
}
const goGithub = () => {
  window.open('https://github.com', '_blank')
}
const goDocs = () => {
  window.open('https://element-plus.org', '_blank')
}

// 菜单切换逻辑
const menuRouteMap = {
  '0-1': '/admin/home/carousel',
  '0-2': '/admin/home/today-album',
  '0-3': '/admin/home/fortune',
  '0-4': '/admin/home/today-recommend',
  '0-5': '/admin/home/latest',
  '0-6': '/admin/home/hot-anime',
  '0-7': '/admin/home/hot-comic',
  '0-8': '/admin/home/hot-novel',
  '0-9': '/admin/home/game-center',
  '0-10': '/admin/home/latest-news',
  '0-11': '/admin/home/ranking',
  '1-1': '/admin/users',
  '1-2': '/admin/admins',
  '2-1': '/admin/videos',
  '2-2': '/admin/videos/upload',
  '3-1': '/admin/anime',
  '3-4': '/admin/anime/new',
  '4-1': '/admin/comic',
  '4-2': '/admin/comic/create',
  '5-1': '/admin/game/list',
  '5-2': '/admin/game/platforms',
  '5-3': '/admin/game/news',
  '5-4': '/admin/game/home-config',
  '6-1': '/admin/novel',
  '6-2': '/admin/novel/create',
  '8-1': '/admin/tags',
  '9-1': '/admin/settings',
}

const handleSelect = (index) => {
  activeMenu.value = index
  const target = menuRouteMap[index]
  if (target) {
    router.push(target)
  }
}

const syncFromRoute = () => {
  activeMenu.value = route.meta?.menuIndex || activeMenu.value
  pageTitle.value = route.meta?.title || '管理后台'
}

watch(
  () => route.fullPath,
  () => syncFromRoute(),
  { immediate: true },
)

onMounted(() => {
  fetchAdminInfo()
})
</script>

<style scoped>
.el-header {
  border-bottom: 1px solid #ebeef5;
  height: 60px;
  line-height: 60px;
}
.page-header {
  background: #fff;
  font-size: 18px;
  font-weight: bold;
}
</style>
