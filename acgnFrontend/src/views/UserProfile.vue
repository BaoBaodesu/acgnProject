<template>
  <div class="min-h-screen bg-gray-50 pb-10">

    <div v-if="store.userLoading" class="flex justify-center items-center h-screen text-gray-400">
      <div class="animate-pulse">正在加载用户信息...</div>
    </div>

    <div v-else-if="store.userError" class="flex flex-col justify-center items-center h-screen text-gray-500 space-y-4">
      <div class="text-lg font-semibold">加载用户信息失败</div>
      <div class="text-sm text-gray-400">{{ store.userError }}</div>
      <el-button type="primary" @click="retryFetchUser">重试</el-button>
    </div>

    <div v-else class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6">

      <div class="bg-white rounded-2xl shadow-sm p-6 mb-6 flex flex-col md:flex-row items-center md:items-start gap-6 relative overflow-hidden transition-all duration-300 hover:shadow-md">
        <div class="absolute top-0 right-0 w-32 h-32 bg-blue-50 rounded-full blur-3xl -mr-10 -mt-10 pointer-events-none"></div>

        <div class="relative group">
          <img
              :src="store.user.avatar || defaultAvatar"
              alt="User Avatar"
              class="w-24 h-24 md:w-28 md:h-28 rounded-full object-cover border-4 border-white shadow-md group-hover:scale-105 transition-transform duration-300"
          />
          <div v-if="vipStore.isVip" class="absolute bottom-1 right-1 bg-yellow-400 text-white p-1 rounded-full border-2 border-white" title="尊贵会员">
            <StarIcon class="w-4 h-4" />
          </div>
        </div>

        <div class="flex-1 text-center md:text-left space-y-3 z-10">
          <div class="flex flex-col md:flex-row items-center gap-3">
            <h1 class="text-2xl font-bold text-gray-900">{{ store.user.username }}</h1>
            <span
                :class="[
                'px-2 py-0.5 text-xs font-semibold rounded-full border',
                vipStore.isVip ? 'bg-amber-50 text-amber-600 border-amber-200' : 'bg-gray-100 text-gray-500 border-gray-200'
              ]"
            >
              {{ vipStore.isVip ? '会员用户' : '普通用户' }}
            </span>
          </div>

          <div class="flex items-center justify-center md:justify-start gap-4 text-sm text-gray-500">
            <span class="flex items-center gap-1 bg-gray-50 px-2 py-1 rounded">
              <IdentificationIcon class="w-4 h-4" />
              UID: {{ store.user.uid }}
            </span>
            <span class="flex items-center gap-1 bg-gray-50 px-2 py-1 rounded">
              <UserIcon class="w-4 h-4" />
              {{ store.genderText }}
            </span>
          </div>

          <p class="text-gray-600 text-sm max-w-2xl line-clamp-1">{{ store.user.signature || '这个人很懒，什么都没有写' }}</p>
        </div>

        <div class="mt-4 md:mt-0">
          <el-button type="primary" plain round class="!px-6" @click="editUser">
            <PencilSquareIcon class="w-4 h-4 mr-1.5" />
            编辑资料
          </el-button>
        </div>
      </div>

      <div class="grid grid-cols-1 md:grid-cols-3 gap-4 mb-6">
        <div class="bg-white rounded-xl shadow-sm p-4 border border-gray-100">
          <p class="text-sm text-gray-500 mb-1">会员状态</p>
          <p class="text-lg font-semibold" :class="vipStore.isVip ? 'text-amber-600' : 'text-gray-700'">
            {{ vipStore.isVip ? '会员用户' : '普通用户' }}
          </p>
        </div>
        <div class="bg-white rounded-xl shadow-sm p-4 border border-gray-100">
          <p class="text-sm text-gray-500 mb-1">到期时间</p>
          <p class="text-lg font-semibold text-gray-800">{{ vipStore.formattedExpireDate }}</p>
        </div>
        <div class="bg-white rounded-xl shadow-sm p-4 border border-gray-100">
          <p class="text-sm text-gray-500 mb-1">当前点数</p>
          <p class="text-lg font-semibold text-gray-800">{{ vipStore.pointsBalance }} 点</p>
        </div>
      </div>

      <nav class="flex space-x-1 bg-white p-1 rounded-xl shadow-sm mb-6 overflow-x-auto scrollbar-hide">
        <button
            v-for="tab in store.tabs"
            :key="tab.key"
            @click="store.setActiveTab(tab.key)"
            :class="[
            'flex items-center justify-center gap-2 flex-1 min-w-[100px] py-2.5 text-sm font-medium rounded-lg transition-all duration-200 focus:outline-none',
            store.activeTab === tab.key
              ? 'bg-blue-600 text-white shadow-md shadow-blue-200'
              : 'text-gray-600 hover:bg-gray-100 hover:text-gray-900'
          ]"
        >
          <component :is="getIcon(tab.icon)" class="w-5 h-5" />
          {{ tab.label }}
        </button>
      </nav>

      <div class="grid grid-cols-1 lg:grid-cols-4 gap-6">

        <aside class="lg:col-span-1">
          <div class="bg-white rounded-xl shadow-sm overflow-hidden sticky top-4">
            <div class="p-4 border-b border-gray-100 font-bold text-gray-700 lg:block hidden">
              分类目录
            </div>
            <div class="flex lg:flex-col overflow-x-auto lg:overflow-visible p-2 lg:p-2 gap-2 scrollbar-hide">
              <button
                  v-for="sub in store.currentSubTabs"
                  :key="sub.key"
                  @click="store.setSubTab(sub.key)"
                  :class="[
                  'px-4 py-2 text-sm rounded-lg whitespace-nowrap text-left transition-colors flex items-center justify-between',
                  store.activeSubTab === sub.key
                    ? 'bg-blue-50 text-blue-600 font-semibold'
                    : 'text-gray-600 hover:bg-gray-50'
                ]"
              >
                {{ sub.label }}
                <ChevronRightIcon v-if="store.activeSubTab === sub.key" class="w-4 h-4 hidden lg:block" />
              </button>
            </div>
          </div>
        </aside>

        <main class="lg:col-span-3 min-h-[400px]">

          <ContentState
              :loading="store.contentLoading"
              :error="store.contentError"
              :empty="store.contentList.length === 0"
              @retry="store.fetchContent"
          >
            <div class="grid grid-cols-1 gap-4">
              <div
                  v-for="card in store.contentList"
                  :key="card.id"
                  class="bg-white rounded-xl p-4 shadow-sm hover:shadow-md transition-shadow duration-300 flex gap-4 group border border-transparent hover:border-blue-100"
              >
                <div class="relative w-32 h-20 sm:w-48 sm:h-28 flex-shrink-0 overflow-hidden rounded-lg bg-gray-200">
                  <span class="absolute top-1 left-1 bg-black/60 backdrop-blur-sm text-white text-[10px] px-2 py-0.5 rounded z-10">
                    {{ card.type }}
                  </span>
                  <img
                      :src="card.cover"
                      alt="cover"
                      class="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                  />
                </div>

                <div class="flex-1 min-w-0 flex flex-col justify-between py-0.5">
                  <div>
                    <div class="flex justify-between items-start">
                      <h3 class="text-base sm:text-lg font-bold text-gray-800 truncate pr-4 cursor-pointer hover:text-blue-600 transition-colors">
                        {{ card.title }}
                      </h3>

                      <el-dropdown trigger="click">
                        <button class="text-gray-400 hover:text-gray-600 p-1 rounded-full hover:bg-gray-100 transition-colors focus:outline-none">
                          <EllipsisVerticalIcon class="w-5 h-5" />
                        </button>
                        <template #dropdown>
                          <el-dropdown-menu>
                            <el-dropdown-item><HeartIcon class="w-4 h-4 mr-2" />收藏</el-dropdown-item>
                            <el-dropdown-item><ShareIcon class="w-4 h-4 mr-2" />分享</el-dropdown-item>
                            <el-dropdown-item divided class="text-red-500"><FlagIcon class="w-4 h-4 mr-2" />举报</el-dropdown-item>
                          </el-dropdown-menu>
                        </template>
                      </el-dropdown>
                    </div>

                    <p class="text-xs text-gray-400 mt-1 flex items-center gap-2">
                      <span v-if="card.updateTime" class="flex items-center gap-1">
                        <CalendarIcon class="w-3 h-3" /> {{ card.updateTime }}
                      </span>
                      <span v-if="card.episodes" class="bg-gray-100 px-1.5 rounded text-gray-500">
                        {{ card.episodes }} 集
                      </span>
                    </p>
                  </div>

                  <p class="text-sm text-gray-500 line-clamp-2 mt-2 leading-relaxed">
                    {{ card.descr }}
                  </p>
                </div>
              </div>
            </div>
          </ContentState>
        </main>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useUserProfileStore } from '@/stores/UserProfileStore';
import { useVipStore } from '@/stores/vipStore';
import ContentState from '@/components/ContentState.vue'; // 假设你已有此组件
import defaultAvatar from '@/assets/avatar.png'; // 确保路径正确

// 引入 Heroicons
import {
  SparklesIcon,
  HeartIcon,
  ClockIcon,
  Cog6ToothIcon,
  UserIcon,
  IdentificationIcon,
  StarIcon,
  PencilSquareIcon,
  ChevronRightIcon,
  EllipsisVerticalIcon,
  CalendarIcon,
  ShareIcon,
  FlagIcon
} from '@heroicons/vue/24/outline';

const route = useRoute();
const router = useRouter();
const store = useUserProfileStore();
const vipStore = useVipStore();
const uid = route.params.uid;

// 图标映射辅助函数
const iconMap = {
  SparklesIcon, HeartIcon, ClockIcon, Cog6ToothIcon
};
const getIcon = (name) => iconMap[name] || SparklesIcon;

const editUser = () => {
  if (store.user) {
    router.push(`/user/${store.user.uid}/edit`);
  }
};

const retryFetchUser = () => {
  store.fetchUser(uid);
};

onMounted(() => {
  store.fetchUser(uid);
  store.fetchContent();
  vipStore.loadStatus();
});
</script>

<style scoped>
/* 大部分样式已替换为 Tailwind Utility Classes。
  这里仅保留极少量必要的自定义样式，如隐藏滚动条。
*/
.scrollbar-hide::-webkit-scrollbar {
  display: none;
}
.scrollbar-hide {
  -ms-overflow-style: none;
  scrollbar-width: none;
}
</style>
