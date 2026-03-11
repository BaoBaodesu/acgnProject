<template>
  <el-header
    style="background: #fff; padding: 0 20px; display: flex; justify-content: space-between; align-items: center;"
  >
    <h3>{{ pageTitle }}</h3>

    <el-dropdown trigger="click">
      <span class="el-dropdown-link" style="cursor: pointer; display: flex; align-items: center;">
        <el-avatar :src="avatarUrl || defaultAvatar" size="medium" />
      </span>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item @click="goHome">主页</el-dropdown-item>
          <el-dropdown-item @click="goGithub">Github</el-dropdown-item>
          <el-dropdown-item @click="goDocs">Docs</el-dropdown-item>
          <el-dropdown-item divided @click="logout" style="color: red;">注销登录</el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
  </el-header>

  <el-container style="height: 100vh;">
    <el-aside width="220px" style="background-color: #f5f5f5;">
      <el-menu
        :default-active="activeMenu"
        :default-openeds="openMenus"
        :router="true"
        unique-opened
      >
        <el-menu-item index="/admin/dashboard">
          <i class="el-icon-data-analysis"></i>
          <span>仪表盘</span>
        </el-menu-item>

        <el-sub-menu index="home">
          <template #title>
            <i class="el-icon-s-home"></i>
            <span>首页管理</span>
          </template>
          <el-menu-item index="/admin/home/carousel">轮播图</el-menu-item>
          <el-menu-item index="/admin/home/today-album">今日推荐专辑</el-menu-item>
          <el-menu-item index="/admin/home/fortune-date">每日一签 + 日期</el-menu-item>
          <el-menu-item index="/admin/home/recommend">今日推荐</el-menu-item>
          <el-menu-item index="/admin/home/latest">最新更新</el-menu-item>
          <el-menu-item index="/admin/home/hot-anime">热门动画</el-menu-item>
          <el-menu-item index="/admin/home/hot-comic">热门漫画</el-menu-item>
          <el-menu-item index="/admin/home/hot-novel">热门小说</el-menu-item>
          <el-menu-item index="/admin/home/game-center">游戏中心</el-menu-item>
          <el-menu-item index="/admin/home/news">最新资讯</el-menu-item>
          <el-menu-item index="/admin/home/ranking">热门排行</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="ranking">
          <template #title>
            <i class="el-icon-s-data"></i>
            <span>榜单管理</span>
          </template>
          <el-menu-item index="/admin/ranking">热度榜单</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="user">
          <template #title>
            <i class="el-icon-user"></i>
            <span>用户管理</span>
          </template>
          <el-menu-item index="/admin/users">用户列表</el-menu-item>
          <el-menu-item index="/admin/admins">管理员管理</el-menu-item>
          <el-menu-item index="/admin/member-plans">会员套餐管理</el-menu-item>
          <el-menu-item index="/admin/pay-orders">支付订单管理</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="video">
          <template #title>
            <i class="el-icon-video-camera"></i>
            <span>视频管理</span>
          </template>
          <el-menu-item index="/admin/videos">视频列表</el-menu-item>
          <el-menu-item index="/admin/videos/upload">上传视频</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="anime">
          <template #title>
            <i class="el-icon-film"></i>
            <span>番剧管理</span>
          </template>
          <el-menu-item index="/admin/anime">番剧列表</el-menu-item>
          <el-menu-item index="/admin/anime/new-season">新番管理</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="comic">
          <template #title>
            <i class="el-icon-notebook-2"></i>
            <span>漫画管理</span>
          </template>
          <el-menu-item index="/admin/comics">漫画列表</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="game">
          <template #title>
            <i class="el-icon-s-help"></i>
            <span>游戏管理</span>
          </template>
          <el-menu-item index="/admin/games">游戏列表</el-menu-item>
          <el-menu-item index="/admin/games/news">游戏新闻</el-menu-item>
          <el-menu-item index="/admin/games/home-config">首页游戏配置</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="music">
          <template #title>
            <i class="el-icon-headset"></i>
            <span>音乐管理</span>
          </template>
          <el-menu-item index="/admin/music/albums">专辑管理</el-menu-item>
          <el-menu-item index="/admin/music/tracks">歌曲管理</el-menu-item>
          <el-menu-item index="/admin/music/playlists">歌单管理</el-menu-item>
          <el-menu-item index="/admin/music/artists">艺人管理</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="novel">
          <template #title>
            <i class="el-icon-reading"></i>
            <span>小说管理</span>
          </template>
          <el-menu-item index="/admin/novels">小说列表</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="tag">
          <template #title>
            <i class="el-icon-setting"></i>
            <span>标签管理</span>
          </template>
          <el-menu-item index="/admin/tags">标签管理</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="setting">
          <template #title>
            <i class="el-icon-setting"></i>
            <span>系统设置</span>
          </template>
          <el-menu-item index="/admin/settings">后台偏好设置</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="comment">
          <template #title>
            <i class="el-icon-chat-dot-round"></i>
            <span>评论管理</span>
          </template>
          <el-menu-item index="/admin/comments">评论与举报</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>

    <el-container>
      <el-main style="background: #fff;">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request, { BASE_URL } from '@/api/request.js'
import { clearAuth } from '@/js/auth.js'
import { useAdminStore } from '@/stores/admin'

const router = useRouter()
const route = useRoute()

const activeMenu = computed(() => route.path)
const pageTitle = computed(() => route.meta?.title || '管理后台')
const openMenus = computed(() => {
  if (route.path.startsWith('/admin/home')) return ['home']
  if (route.path.startsWith('/admin/ranking')) return ['ranking']
  if (route.path.startsWith('/admin/users') || route.path.startsWith('/admin/admins') || route.path.startsWith('/admin/member-plans') || route.path.startsWith('/admin/pay-orders')) return ['user']
  if (route.path.startsWith('/admin/videos')) return ['video']
  if (route.path.startsWith('/admin/anime')) return ['anime']
  if (route.path.startsWith('/admin/comics')) return ['comic']
  if (route.path.startsWith('/admin/games')) return ['game']
  if (route.path.startsWith('/admin/music')) return ['music']
  if (route.path.startsWith('/admin/novel')) return ['novel']
  if (route.path.startsWith('/admin/tags')) return ['tag']
  if (route.path.startsWith('/admin/settings')) return ['setting']
  if (route.path.startsWith('/admin/comments')) return ['comment']
  return []
})

const avatarUrl = ref('')
const defaultAvatar = '/src/assets/avatar.png'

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

const logout = async () => {
  try {
    await request.post('/user/logout')
  } catch (error) {
    console.warn('注销失败', error)
  } finally {
    clearAuth()
    try {
      useAdminStore().clearToken()
    } catch (_) {
      // ignore
    }
    ElMessage.success('已退出登录')
    router.replace({ name: 'LoginRegister' })
  }
}

const goHome = () => {
  window.location.href = '/'
}
const goGithub = () => {
  window.open('https://github.com', '_blank')
}
const goDocs = () => {
  window.open('https://element-plus.org', '_blank')
}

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
