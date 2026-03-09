<template>
  <div class="min-h-screen bg-gray-50 pb-10">

    <div v-if="!store.user" class="flex justify-center items-center h-screen text-gray-400">
      <div class="animate-pulse">正在加载用户信息...</div>
    </div>

    <div v-else class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6">

      <div class="bg-white rounded-2xl shadow-sm p-6 mb-6 flex flex-col md:flex-row items-center md:items-start gap-6 relative overflow-hidden transition-all duration-300 hover:shadow-md">
        <div class="absolute top-0 right-0 w-32 h-32 bg-blue-50 rounded-full blur-3xl -mr-10 -mt-10 pointer-events-none"></div>

        <div class="relative group">
          <img
              :src="avatarUrl"
              alt="User Avatar"
              class="w-24 h-24 md:w-28 md:h-28 rounded-full object-cover border-4 border-white shadow-md group-hover:scale-105 transition-transform duration-300"
          />
          <div v-if="store.isVip" class="absolute bottom-1 right-1 bg-yellow-400 text-white p-1 rounded-full border-2 border-white" title="尊贵会员">
            <StarIcon class="w-4 h-4" />
          </div>
        </div>

        <div class="flex-1 text-center md:text-left space-y-3 z-10">
          <div class="flex flex-col md:flex-row items-center gap-3">
            <h1 class="text-2xl font-bold text-gray-900">{{ store.user.username }}</h1>
            <span
                :class="[
                'px-2 py-0.5 text-xs font-semibold rounded-full border',
                store.isVip ? 'bg-amber-50 text-amber-600 border-amber-200' : 'bg-gray-100 text-gray-500 border-gray-200'
              ]"
            >
              {{ store.isVip ? 'PRO 会员' : '普通用户' }}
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

          <!-- 页面设置选项卡：迷你音乐播放器开关等 -->
          <div v-if="store.activeTab === 'settings'" class="bg-white rounded-xl shadow-sm p-6">
            <h3 class="text-lg font-semibold text-gray-800 mb-4">通用设置</h3>
            <div class="flex items-center justify-between py-3 border-b border-gray-100">
              <div>
                <div class="font-medium text-gray-800">顶部音乐播放器</div>
                <div class="text-sm text-gray-500 mt-0.5">在导航栏显示迷你音乐播放器，方便在非音乐页面控制音乐播放</div>
              </div>
              <el-switch
                  :model-value="settingsStore.showNavbarPlayer"
                  @update:model-value="settingsStore.setShowNavbarPlayer"
              />
            </div>
            <div class="flex items-center justify-between py-3 border-b border-gray-100">
              <div>
                <div class="font-medium text-gray-800">记录观看历史</div>
                <div class="text-sm text-gray-500 mt-0.5">开启后，番剧、漫画、轻小说、音乐等观看与播放进度会记录到历史，便于续看</div>
              </div>
              <el-switch
                  :model-value="settingsStore.recordViewHistory"
                  @update:model-value="onRecordViewHistoryChange"
              />
            </div>

            <h3 class="text-lg font-semibold text-gray-800 mt-6 mb-4">推荐偏好</h3>
            <p class="text-sm text-gray-500 mb-4">设置首页「今日推荐」中各类别至少展示的数量（0～8），默认每类至少 2 条</p>
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div class="flex items-center justify-between py-2 border-b border-gray-100">
                <span class="font-medium text-gray-800">番剧</span>
                <el-input-number
                    :model-value="settingsStore.recommendConfig?.animeMin ?? 2"
                    :min="0"
                    :max="8"
                    :step="1"
                    controls-position="right"
                    @update:model-value="(v) => onRecommendMinChange('animeMin', v)"
                />
              </div>
              <div class="flex items-center justify-between py-2 border-b border-gray-100">
                <span class="font-medium text-gray-800">漫画</span>
                <el-input-number
                    :model-value="settingsStore.recommendConfig?.comicMin ?? 2"
                    :min="0"
                    :max="8"
                    :step="1"
                    controls-position="right"
                    @update:model-value="(v) => onRecommendMinChange('comicMin', v)"
                />
              </div>
              <div class="flex items-center justify-between py-2 border-b border-gray-100">
                <span class="font-medium text-gray-800">轻小说</span>
                <el-input-number
                    :model-value="settingsStore.recommendConfig?.novelMin ?? 2"
                    :min="0"
                    :max="8"
                    :step="1"
                    controls-position="right"
                    @update:model-value="(v) => onRecommendMinChange('novelMin', v)"
                />
              </div>
              <div class="flex items-center justify-between py-2 border-b border-gray-100">
                <span class="font-medium text-gray-800">游戏</span>
                <el-input-number
                    :model-value="settingsStore.recommendConfig?.gameMin ?? 2"
                    :min="0"
                    :max="8"
                    :step="1"
                    controls-position="right"
                    @update:model-value="(v) => onRecommendMinChange('gameMin', v)"
                />
              </div>
            </div>
          </div>

          <!-- 动态 / 收藏夹 / 历史：内容卡片列表 -->
          <ContentState
              v-else
              :loading="store.isLoading"
              :error="store.loadError"
              :empty="store.contentList.length === 0"
              @retry="store.fetchContent"
          >
            <div class="grid grid-cols-1 gap-4">
              <div
                  v-for="card in store.contentList"
                  :key="card.id"
                  class="bg-white rounded-xl p-4 shadow-sm hover:shadow-md transition-shadow duration-300 flex gap-4 group border border-transparent hover:border-blue-100"
              >
                <div
                    class="relative w-32 h-20 sm:w-48 sm:h-28 flex-shrink-0 overflow-hidden rounded-lg bg-gray-200 cursor-pointer"
                    @click="handleCardClick(card)"
                >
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
                      <h3
                          class="text-base sm:text-lg font-bold text-gray-800 truncate pr-4 cursor-pointer hover:text-blue-600 transition-colors"
                          @click="handleCardClick(card)"
                      >
                        {{ card.title }}
                      </h3>

                      <el-dropdown trigger="click">
                        <button class="text-gray-400 hover:text-gray-600 p-1 rounded-full hover:bg-gray-100 transition-colors focus:outline-none">
                          <EllipsisVerticalIcon class="w-5 h-5" />
                        </button>
                        <template #dropdown>
                          <el-dropdown-menu>
                            <el-dropdown-item class="text-red-500"><HeartIcon class="w-4 h-4 mr-2" />取消收藏</el-dropdown-item>
                            <el-dropdown-item><ShareIcon class="w-4 h-4 mr-2" />分享</el-dropdown-item>
                          </el-dropdown-menu>
                        </template>
                      </el-dropdown>
                    </div>

                    <p class="text-xs text-gray-400 mt-1 flex items-center gap-2 flex-wrap">
                      <span v-if="card.updateTime" class="flex items-center gap-1">
                        <CalendarIcon class="w-3 h-3" /> {{ card.updateTime }}
                      </span>
                      <span v-if="card.meta" class="bg-gray-100 px-1.5 rounded text-gray-500">
                        {{ card.meta }}
                      </span>
                      <span v-else-if="card.episodes" class="bg-gray-100 px-1.5 rounded text-gray-500">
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
import { computed, onMounted, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useUserProfileStore } from '@/stores/UserProfileStore';
import { useUserSettingsStore } from '@/stores/useUserSettingsStore';
import { setHistoryPreference } from '@/api/historyApi';
import { getRecommendSetting, putRecommendSetting } from '@/api/userApi';
import ContentState from '@/components/ContentState.vue'; // 假设你已有此组件
import defaultAvatar from '@/assets/avatar.png'; // 确保路径正确
import { BASE_URL } from '@/api/request';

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
  ShareIcon
} from '@heroicons/vue/24/outline';

const route = useRoute();
const router = useRouter();
const store = useUserProfileStore();
const settingsStore = useUserSettingsStore();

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

const onRecordViewHistoryChange = (value) => {
  settingsStore.setRecordViewHistory(value);
  setHistoryPreference(!value);
};

const onRecommendMinChange = (key, value) => {
  const v = Number(value);
  const clamped = Number.isNaN(v) ? 2 : Math.min(8, Math.max(0, v));
  settingsStore.setRecommendConfig({ [key]: clamped });
  if (store.user?.uid) {
    putRecommendSetting(settingsStore.recommendConfig).catch(() => {});
  }
};

const handleCardClick = (card) => {
  if (!card?.routeName) return;
  router.push({
    name: card.routeName,
    params: card.routeParams || {},
    query: card.routeQuery || {},
  });
};

const avatarUrl = computed(() => {
  const avatar = store.user?.avatar;
  if (!avatar) return defaultAvatar;
  return /^https?:\/\//i.test(avatar) ? avatar : `${BASE_URL}${avatar}`;
});

watch(
  () => route.query.tab,
  (tab) => {
    if (tab && ['dynamic', 'favorite', 'history', 'settings'].includes(tab)) {
      store.setActiveTab(tab);
    }
  },
  { immediate: true }
);

watch(
  () => store.activeTab,
  (tab) => {
    if (tab === 'settings' && store.user?.uid) {
      getRecommendSetting()
        .then((res) => {
          const data = res?.data?.data ?? res?.data;
          if (data && typeof data === 'object') {
            settingsStore.setRecommendConfig({
              animeMin: data.animeMin,
              comicMin: data.comicMin,
              novelMin: data.novelMin,
              gameMin: data.gameMin
            });
          }
        })
        .catch(() => {});
    }
  },
  { immediate: true }
);

onMounted(async () => {
  const uid = route.params.uid;
  await store.fetchUser(uid);
  if (!route.query.tab || !['dynamic', 'favorite', 'history', 'settings'].includes(route.query.tab)) {
    await store.fetchContent();
  }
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
