<template>
  <div class="min-h-screen bg-gray-50 pb-10">

    <div v-if="!store.user" class="flex justify-center items-center h-screen text-gray-400">
      <div class="animate-pulse">正在加载用户信息...</div>
    </div>

    <div v-else class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6">

      <div class="bg-white rounded-2xl shadow-sm p-6 sm:p-8 mb-6 relative overflow-hidden transition-all duration-300 hover:shadow-md">
        <div class="absolute top-0 right-0 w-40 h-40 bg-blue-50 rounded-full blur-3xl -mr-10 -mt-10 pointer-events-none"></div>

        <div v-if="isSelfProfile" class="absolute top-6 right-6 hidden md:block z-20">
          <el-button type="primary" plain round class="!px-5" @click="editUser">
            <PencilSquareIcon class="w-4 h-4 mr-1.5" />
            编辑资料
          </el-button>
        </div>

        <div class="flex flex-col md:flex-row items-center md:items-start gap-6 lg:gap-8 relative z-10">
          <div class="relative group shrink-0">
            <img
                :src="avatarUrl"
                alt="User Avatar"
                class="w-24 h-24 md:w-28 md:h-28 rounded-full object-cover border-4 border-white shadow-sm group-hover:scale-105 transition-transform duration-300"
            />
            <div v-if="store.isVip" class="absolute bottom-1 right-1 bg-gradient-to-br from-yellow-300 to-yellow-500 text-white p-1 rounded-full border-2 border-white shadow-sm" title="尊贵会员">
              <StarIcon class="w-4 h-4" />
            </div>
          </div>

          <div class="flex-1 w-full text-center md:text-left space-y-3">
            <div class="flex flex-col md:flex-row items-center gap-3">
              <h1 class="text-2xl font-bold text-gray-900 tracking-tight">{{ store.user.username }}</h1>
              <span
                  :class="[
                  'px-2.5 py-0.5 text-xs font-semibold rounded-full border',
                  store.isVip ? 'bg-amber-50 text-amber-600 border-amber-200' : 'bg-gray-100 text-gray-500 border-gray-200'
                ]"
              >
                {{ store.isVip ? 'PRO 会员' : '普通用户' }}
              </span>
            </div>

            <div class="flex items-center justify-center md:justify-start gap-3 text-sm text-gray-500">
              <span class="flex items-center gap-1.5 bg-gray-50 px-2.5 py-1 rounded-md border border-gray-100">
                <IdentificationIcon class="w-4 h-4 text-gray-400" />
                UID: {{ store.user.uid }}
              </span>
              <span class="flex items-center gap-1.5 bg-gray-50 px-2.5 py-1 rounded-md border border-gray-100">
                <UserIcon class="w-4 h-4 text-gray-400" />
                {{ store.genderText }}
              </span>
            </div>

            <p class="text-gray-500 text-sm max-w-2xl line-clamp-1 mt-1">{{ store.user.signature || '这个人很懒，什么都没有写' }}</p>

            <div v-if="isSelfProfile" class="mt-6 rounded-2xl border border-amber-200/60 bg-gradient-to-br from-amber-50/80 to-orange-50/50 p-5 sm:p-6 relative overflow-hidden shadow-sm">
              <div class="absolute -right-10 -top-10 w-32 h-32 bg-gradient-to-br from-amber-200/30 to-orange-300/20 rounded-full blur-2xl pointer-events-none"></div>

              <div class="grid grid-cols-3 gap-4 sm:gap-6 relative z-10">
                <div class="flex flex-col space-y-1">
                  <span class="text-xs font-medium text-amber-700/70">当前点数余额</span>
                  <span class="text-xl sm:text-2xl font-bold text-amber-600">{{ memberSummary.pointsBalance }}</span>
                </div>
                <div class="flex flex-col space-y-1">
                  <span class="text-xs font-medium text-amber-700/70">会员状态</span>
                  <span class="text-xl sm:text-2xl font-bold text-amber-600">{{ memberSummary.vipActive ? 'VIP 生效中' : '普通用户' }}</span>
                  <span v-if="memberSummary.vipActive" class="text-xs text-amber-700/60 mt-0.5">
                    至 {{ formatDateTime(memberSummary.vipExpireTime) }}
                  </span>
                </div>
                <div class="flex flex-col space-y-1">
                  <span class="text-xs font-medium text-amber-700/70">开通记录摘要</span>
                  <span class="text-xl sm:text-2xl font-bold text-amber-600">{{ memberSummary.paidOrderCount }} <span class="text-sm font-normal">笔</span></span>
                  <span class="text-xs text-amber-700/60 mt-0.5">
                    最近开通：{{ formatDateTime(memberSummary.latestPaidTime, '--') }}
                  </span>
                </div>
              </div>

              <div class="mt-5 pt-4 border-t border-amber-200/50 flex flex-col sm:flex-row sm:items-center justify-between gap-4 relative z-10">
                <div class="flex flex-wrap gap-2">
                  <span
                    v-for="item in memberSummary.privilegeItems"
                    :key="item"
                    class="rounded-full bg-white/70 px-3 py-1 text-xs font-medium text-amber-700 ring-1 ring-inset ring-amber-200/60"
                  >
                    {{ item }}
                  </span>
                </div>
                
                <div class="flex items-center gap-2 shrink-0">
                  <el-button type="warning" color="#f59e0b" plain round size="small" @click="goMembershipCenter">会员中心</el-button>
                  <el-button round size="small" @click="goMyPointsLogs">点数记录</el-button>
                  <el-button round size="small" @click="goMyMemberOrders">我的订单</el-button>
                </div>
              </div>
            </div>
          </div>

          <div v-if="isSelfProfile" class="md:hidden mt-2 w-full flex justify-center z-10">
            <el-button type="primary" plain round class="w-full max-w-[200px]" @click="editUser">
              <PencilSquareIcon class="w-4 h-4 mr-1.5" />
              编辑资料
            </el-button>
          </div>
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
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useUserProfileStore } from '@/stores/UserProfileStore';
import { useUserSettingsStore } from '@/stores/useUserSettingsStore';
import { setHistoryPreference } from '@/api/historyApi';
import { getRecommendSetting, putRecommendSetting } from '@/api/userApi';
import { fetchMemberMe, fetchMyMemberOrders, fetchPortalMemberConfig } from '@/api/memberApi';
import ContentState from '@/components/ContentState.vue'; // 假设你已有此组件
import defaultAvatar from '@/assets/avatar.png'; // 确保路径正确
import { BASE_URL } from '@/api/request';
import { ElMessage } from 'element-plus';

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
  const rawId = card?.routeParams?.id;
  if (rawId != null) {
    const normalizedId = String(rawId).trim();
    if (!/^\d+$/.test(normalizedId) || normalizedId === '0') {
      ElMessage.warning('内容ID无效，无法跳转');
      return;
    }
  }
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

const defaultPrivilegeItems = ['免广告', '会员标识', '会员专享内容', '开通赠送点数'];

const memberSummary = ref({
  pointsBalance: 0,
  vipActive: false,
  vipExpireTime: null,
  paidOrderCount: 0,
  latestPaidTime: null,
  privilegeItems: defaultPrivilegeItems,
});

const isSelfProfile = computed(() => {
  const loginUid = String(localStorage.getItem('uid') || '');
  const profileUid = String(store.user?.uid || '');
  return !!loginUid && loginUid === profileUid;
});

const unwrapResult = (resp) => {
  const body = resp?.data ?? resp ?? {};
  if (Object.prototype.hasOwnProperty.call(body, 'code')) {
    if (body.code !== 200) {
      throw new Error(body.message || '请求失败');
    }
    return body.data;
  }
  return body;
};

const formatDateTime = (value, fallback = '未开通') => {
  if (!value) return fallback;
  return String(value).replace('T', ' ').slice(0, 19);
};

const goMembershipCenter = () => {
  router.push({ name: 'MembershipCenter' });
};

const goMyPointsLogs = () => {
  router.push({ name: 'MyPointsLogs' });
};

const goMyMemberOrders = () => {
  router.push({ name: 'MyMembershipOrders' });
};

const loadMemberSummary = async () => {
  if (!isSelfProfile.value) return;
  try {
    const [meResult, orderResult, configResult] = await Promise.allSettled([
      fetchMemberMe(),
      fetchMyMemberOrders({ page: 1, size: 1, payStatus: 1 }),
      fetchPortalMemberConfig(),
    ]);

    if (meResult.status !== 'fulfilled' || orderResult.status !== 'fulfilled') {
      throw new Error('member summary load failed');
    }

    const meData = unwrapResult(meResult.value) || {};
    const orderData = unwrapResult(orderResult.value) || {};
    const configData = configResult.status === 'fulfilled'
      ? (unwrapResult(configResult.value) || {})
      : {};
    const records = Array.isArray(orderData.records) ? orderData.records : [];
    const privilegeItems = Array.isArray(configData?.memberPrivilegeConfig?.items)
      && configData.memberPrivilegeConfig.items.length
      ? configData.memberPrivilegeConfig.items
      : defaultPrivilegeItems;

    memberSummary.value = {
      pointsBalance: Number(meData.pointsBalance || 0),
      vipActive: Boolean(meData.vipActive),
      vipExpireTime: meData.vipExpireTime || null,
      paidOrderCount: Number(orderData.total || 0),
      latestPaidTime: records.length ? records[0].notifyTime : null,
      privilegeItems,
    };
  } catch (_) {
    // keep profile page stable even if member APIs fail.
  }
};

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
  await loadMemberSummary();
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
