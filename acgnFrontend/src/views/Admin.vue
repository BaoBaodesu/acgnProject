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
          :default-openeds="['0', '1', '2', '3', '4', '5', '6', '8', '9', '10']"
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
          <el-menu-item index="0-8">热门游戏区</el-menu-item>
          <el-menu-item index="0-9">游戏资讯区</el-menu-item>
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
          <el-menu-item index="5-4">补丁 & Mod</el-menu-item>
          <el-menu-item index="5-5">首页游戏配置</el-menu-item>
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

        <!-- 会员与支付 -->
        <el-sub-menu index="10">
          <template #title>
            <i class="el-icon-s-cooperation"></i>
            <span>会员与支付</span>
          </template>
          <el-menu-item index="10-1">会员套餐</el-menu-item>
          <el-menu-item index="10-2">支付订单</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>

    <!-- 右侧内容 -->
    <el-container>
      <el-main style="background: #fff;">
        <component :is="currentComponent" />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request, { BASE_URL } from '@/api/request.js'
import { clearAuth } from '@/js/auth.js'

// 现有子组件
import UserList from '@/components/adminList/UserList.vue'
import AdminManage from '@/components/adminList/AdminManage.vue'
import AnimeManage from '@/components/adminList/AnimeManage.vue'
import VideoManage from '@/components/adminList/VideoManage.vue'
import VideoUpload from '@/components/video/VideoUpload.vue'
import AdminSetting from '@/components/adminList/AdminSetting.vue'
import TagManage from '@/components/adminList/TagManage.vue'
import ComicManage from '@/components/adminList/ComicManage.vue'
import NewAnimeManage from '@/components/adminList/NewAnimeManage.vue'
import VipPlanManage from '@/components/adminList/VipPlanManage.vue'
import PayOrderList from '@/components/adminList/PayOrderList.vue'

// 新增：游戏管理端组件
import GameManage from '@/components/adminList/GameManage.vue'
import GamePlatformManage from '@/components/adminList/GamePlatformManage.vue'
import GameNewsManage from '@/components/adminList/GameNewsManage.vue'
import GamePatchModManage from '@/components/adminList/GamePatchModManage.vue'
import GameHomeConfig from '@/components/adminList/GameHomeConfig.vue'

const router = useRouter()

const activeMenu = ref('1-1')
const pageTitle = ref('用户列表')
const currentComponent = ref(UserList)

// 菜单 index => 标题 + 组件映射（新增 5-1 ~ 5-5）
const componentConfig = {
  '1-1': { title: '用户列表', comp: UserList },
  '1-2': { title: '管理员管理', comp: AdminManage },

  '2-1': { title: '视频列表', comp: VideoManage },
  '2-2': { title: '视频上传', comp: VideoUpload },

  '3-1': { title: '番剧列表', comp: AnimeManage },
  '3-4': { title: '新番管理', comp: NewAnimeManage },

  '4-1': { title: '漫画列表', comp: ComicManage },

  // 游戏管理
  '5-1': { title: '游戏列表', comp: GameManage },
  '5-2': { title: '游戏平台管理', comp: GamePlatformManage },
  '5-3': { title: '游戏新闻管理', comp: GameNewsManage },
  '5-4': { title: '补丁 & Mod 管理', comp: GamePatchModManage },
  '5-5': { title: '首页游戏区配置', comp: GameHomeConfig },

  '8-1': { title: '标签维护', comp: TagManage },
  '9-1': { title: '后台偏好设置', comp: AdminSetting },

  '10-1': { title: '会员套餐', comp: VipPlanManage },
  '10-2': { title: '支付订单', comp: PayOrderList }
}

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
const handleSelect = (index) => {
  activeMenu.value = index
  const config = componentConfig[index]
  if (config) {
    pageTitle.value = config.title
    currentComponent.value = config.comp
  } else {
    pageTitle.value = '管理后台'
    currentComponent.value = null
  }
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
