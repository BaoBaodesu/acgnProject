<template>
  <aside class="flex flex-col w-64 h-full bg-zinc-50/95 border-r border-gray-200/80 text-gray-700 select-none backdrop-blur-xl">

    <div class="px-4 pt-4 pb-3 border-b border-gray-200/70 space-y-3">
      <div class="flex items-center">
        <div class="w-8 h-8 bg-gradient-to-br from-red-500 to-pink-600 rounded-lg flex items-center justify-center shadow-sm mr-3 text-white">
          <Music class="w-5 h-5" />
        </div>
        <h1 class="text-lg font-semibold tracking-tight text-gray-900">ACGN Music</h1>
      </div>
      <MusicSearchBar />
    </div>

    <div class="flex-1 overflow-y-auto px-3 py-4 custom-scrollbar space-y-6">

      <nav>
        <ul class="space-y-0.5">
          <li
              v-for="item in mainNavItems"
              :key="item.route"
              @click="handleNavigate(item)"
              :class="[
              'flex items-center px-3 py-2 rounded-md cursor-pointer transition-colors duration-200 text-[0.95rem]',
              activeRouteName === item.route
                ? 'bg-gray-200/70 text-red-600 font-medium'
                : 'hover:bg-gray-200/40 text-gray-600'
            ]"
          >
            <component :is="item.icon" class="w-5 h-5 mr-3 stroke-[2]" />
            {{ item.name }}
          </li>
        </ul>
      </nav>

      <nav>
        <div class="px-3 mb-2 flex items-center justify-between">
          <h3 class="text-xs font-semibold text-gray-400 uppercase tracking-wider">资料库</h3>
          <button
              class="p-1 rounded-md text-gray-400 hover:text-gray-600 hover:bg-gray-200/60 transition"
              :title="isLibraryExpanded ? '折叠' : '展开'"
              @click.stop="isLibraryExpanded = !isLibraryExpanded"
          >
            <ChevronDown v-if="isLibraryExpanded" class="w-4 h-4" />
            <ChevronRight v-else class="w-4 h-4" />
          </button>
        </div>
        <ul v-if="isLibraryExpanded" class="space-y-0.5">
          <li
              v-for="item in libraryNavItems"
              :key="item.route + '-' + (item.section || '')"
              @click="handleNavigate(item)"
              :class="[
              'flex items-center px-3 py-2 rounded-md cursor-pointer transition-colors duration-200 text-[0.95rem]',
              activeRouteName === item.route && (!item.section || item.section === activeLibrarySection)
                ? 'bg-gray-200/70 text-red-600 font-medium'
                : 'hover:bg-gray-200/40 text-gray-600'
            ]"
          >
            <component :is="item.icon" class="w-5 h-5 mr-3 stroke-[2]" />
            <span class="flex-1">{{ item.name }}</span>
            <span v-if="item.count != null" class="text-xs text-gray-400">{{ item.count }}</span>
          </li>
        </ul>
      </nav>

      <div v-if="isLoggedIn">
        <div class="px-3 mb-2 flex items-center justify-between">
          <h3 class="text-xs font-semibold text-gray-400 uppercase tracking-wider">
            播放列表
          </h3>
          <div class="flex items-center space-x-1">
            <button
                class="p-1 rounded-md text-gray-400 hover:text-gray-600 hover:bg-gray-200/60 transition"
                title="新建播放列表"
                @click.stop="openCreateDialog"
            >
              <Plus class="w-4 h-4" />
            </button>
            <button
                class="p-1 rounded-md text-gray-400 hover:text-gray-600 hover:bg-gray-200/60 transition"
                :title="isPlaylistExpanded ? '折叠' : '展开'"
                @click.stop="isPlaylistExpanded = !isPlaylistExpanded"
            >
              <ChevronDown v-if="isPlaylistExpanded" class="w-4 h-4" />
              <ChevronRight v-else class="w-4 h-4" />
            </button>
          </div>
        </div>
        <ul v-if="isPlaylistExpanded" class="space-y-0.5 pb-4">
          <li
              @click="handleAllPlaylists"
              class="flex items-center px-3 py-2 rounded-md cursor-pointer hover:bg-gray-200/40 text-gray-600 transition-colors duration-200 text-[0.95rem] group"
          >
            <ListMusic class="w-5 h-5 mr-3 stroke-[2] text-gray-400 group-hover:text-gray-500" />
            <span class="truncate">所有播放列表</span>
          </li>
          <li
              class="flex items-center px-3 py-2 rounded-md cursor-pointer hover:bg-gray-200/40 text-gray-600 transition-colors duration-200 text-[0.95rem] group"
              @click="handleFavoritePlaylist"
          >
            <Heart class="w-5 h-5 mr-3 stroke-[2] text-gray-400 group-hover:text-gray-500" />
            <span class="truncate">喜爱歌曲</span>
          </li>
          <li
              v-for="list in filteredPlaylists"
              :key="list.id"
              @click="handlePlaylistClick(list)"
              class="flex items-center px-3 py-2 rounded-md cursor-pointer hover:bg-gray-200/40 text-gray-600 transition-colors duration-200 text-[0.95rem] group"
          >
            <ListMusic class="w-5 h-5 mr-3 stroke-[2] text-gray-400 group-hover:text-gray-500" />
            <span class="truncate">{{ list.title || list.name }}</span>
          </li>
          <li v-if="filteredPlaylists.length === 0" class="px-3 py-2 text-xs text-gray-400">
            暂无自建播放列表
          </li>
        </ul>
      </div>

    </div>

    <teleport to="body">
      <div
          v-if="isCreateDialogOpen"
          class="fixed inset-0 z-[9999] bg-black/40 flex items-center justify-center px-4"
          @click="closeCreateDialog"
      >
        <div class="w-full max-w-md rounded-xl bg-white shadow-xl" @click.stop>
          <div class="px-5 py-4 border-b border-gray-100 flex items-center justify-between">
            <h2 class="text-lg font-semibold text-gray-900">新建播放列表</h2>
            <button class="p-1 text-gray-400 hover:text-gray-600" @click="closeCreateDialog">
              <X class="w-4 h-4" />
            </button>
          </div>
          <div class="px-5 py-4 space-y-4">
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">
                标题 <span class="text-red-500">*</span>
              </label>
              <input
                  v-model="createForm.title"
                  type="text"
                  placeholder="请输入播放列表名称"
                  class="w-full rounded-md border border-gray-200 px-3 py-2 text-sm focus:border-red-400 focus:outline-none focus:ring-2 focus:ring-red-100"
              />
            </div>
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-2">封面（可选）</label>

              <div class="flex flex-col items-center">
                <!-- Apple Music 风格封面框（可点击 + 可拖拽） -->
                <div
                    class="w-44 h-44 rounded-2xl border-2 border-dashed transition
             flex items-center justify-center overflow-hidden bg-gray-50
             cursor-pointer select-none"
                    :class="dragActive
        ? 'border-gray-500 bg-gray-100'
        : 'border-gray-300 hover:border-gray-400 hover:bg-gray-100/60'"
                    @click="triggerCoverPick"
                    @dragenter.prevent="onDragEnter"
                    @dragover.prevent="onDragOver"
                    @dragleave.prevent="onDragLeave"
                    @drop.prevent="onDrop"
                >
                  <img
                      v-if="coverPreview"
                      :src="coverPreview"
                      alt="封面预览"
                      class="w-full h-full object-cover"
                  />

                  <div v-else class="flex flex-col items-center justify-center">
                    <div
                        class="w-10 h-10 rounded-full bg-gray-200 text-gray-600
                 flex items-center justify-center text-xl"
                    >
                      +
                    </div>
                    <div class="mt-2 text-xs text-gray-500">
                      点击或拖拽图片到此处
                    </div>
                  </div>
                </div>

                <!-- 隐藏的 input -->
                <input
                    ref="coverInputRef"
                    type="file"
                    accept="image/*"
                    class="hidden"
                    @change="handleCoverChange"
                />

                <!-- 下面按钮区（可选） -->
                <div class="mt-3 flex items-center gap-2">
                  <button
                      v-if="createForm.coverFile"
                      type="button"
                      class="px-3 py-2 text-sm rounded-xl border border-gray-200 hover:bg-gray-50 cursor-pointer disabled:cursor-not-allowed disabled:opacity-60"
                      :disabled="coverUploading"
                      @click="handleUploadCover"
                  >
                    {{ coverUploading ? '上传中...' : '上传封面' }}
                  </button>

                  <button
                      v-if="createForm.coverFile || coverPreview"
                      type="button"
                      class="px-3 py-2 text-sm rounded-xl border border-gray-200 hover:bg-gray-50 cursor-pointer"
                      @click="clearCover"
                  >
                    清除封面
                  </button>
                </div>
              </div>
            </div>

            <div v-if="createError" class="text-sm text-red-500">
              {{ createError }}
            </div>
          </div>
          <div class="px-5 py-4 border-t border-gray-100 flex items-center justify-center gap-3">
            <button
                class="px-6 py-2 text-sm rounded-md border border-gray-200 text-gray-600 hover:bg-gray-50 cursor-pointer"
                @click="closeCreateDialog"
            >
              取消
            </button>

            <button
                class="px-6 py-2 text-sm rounded-md bg-red-500 text-white hover:bg-red-600 disabled:opacity-60 disabled:cursor-not-allowed cursor-pointer"
                :disabled="isSubmitting"
                @click="handleCreatePlaylist"
            >
              {{ isSubmitting ? '创建中...' : '创建' }}
            </button>
          </div>
        </div>
      </div>
    </teleport>
  </aside>
</template>

<script setup>
import {
  Home,
  Compass,
  Search,
  Clock,
  User,
  Music,
  LayoutGrid,
  ListMusic,
  Disc,
  Plus,
  ChevronDown,
  ChevronRight,
  Heart,
  X,
  Image
} from 'lucide-vue-next';
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { createMyPlaylist, fetchMyPlaylists, getMyLibrarySummary, uploadPlaylistCover } from '@/api/musicApi';
import { isTokenValid } from '@/js/auth';
import MusicSearchBar from '@/components/music/MusicSearchBar.vue';

// 定义 Props
const props = defineProps({
  activeRouteName: {
    type: String,
    default: ''
  },
  activeLibrarySection: {
    type: String,
    default: 'recent'
  },
  playlists: {
    type: Array,
    default: () => []
  }
});

// 定义 Emits
const emit = defineEmits(['navigate', 'select-playlist']);
const playerStore = useMusicPlayerStore();

const isPlaylistExpanded = ref(true);
const isLibraryExpanded = ref(true);
const isCreateDialogOpen = ref(false);
const isSubmitting = ref(false);
const coverUploading = ref(false);
const dragActive = ref(false);
const createError = ref('');
const localPlaylists = ref([]);
const isLoggedIn = ref(isTokenValid());
const librarySummary = ref({ recentCount: 0, artistCount: 0, albumCount: 0, trackCount: 0 });
const createForm = ref({
  title: '',
  coverFile: null,
  coverUrl: ''
});
const coverPreview = ref('');
const coverInputRef = ref(null);

const resolvePayload = (resp) => resp?.data?.data ?? resp?.data ?? resp;
const resolveSuccess = (response, fallbackMessage) => {
  if (response?.code && response.code !== 200) {
    throw new Error(response?.message || fallbackMessage);
  }
  return resolvePayload(response);
};

const normalizePlaylists = (lists) => (Array.isArray(lists) ? lists : []).map((item) => ({
  ...item,
  id: item.id ?? item.playlistId,
  title: item.title ?? item.name ?? '未命名歌单',
  type: item.type ?? item.playlistType
}));

const resolvedPlaylists = computed(() => {
  const merged = [...normalizePlaylists(props.playlists), ...normalizePlaylists(localPlaylists.value)];
  const byId = new Map();
  merged.forEach((item) => {
    if (item?.id != null) {
      byId.set(String(item.id), item);
    }
  });
  return Array.from(byId.values());
});

const favoritePlaylist = computed(() =>
    resolvedPlaylists.value.find((item) => (
      item.type === 2
      || item.shortName === 'favorite'
      || item.shortName === 'favorites'
      || item.title === '喜爱歌曲'
      || item.name === '喜爱歌曲'
    ))
);

const filteredPlaylists = computed(() =>
    resolvedPlaylists.value.filter((item) => item.type !== 2 && item.title !== '喜爱歌曲')
);

const syncLoginState = () => {
  isLoggedIn.value = isTokenValid();
};

// 导航菜单数据配置
const mainNavItems = [
  { name: '主页', route: 'music-home', icon: Home },
  { name: '新发现', route: 'music-discover', icon: Compass },
  { name: '搜索', route: 'music-search', icon: Search },
  { name: '所有专辑', route: 'MusicAllAlbums', icon: LayoutGrid },
];

const baseLibraryNavItems = [
  { name: '最近添加', route: 'music-library', section: 'recent', icon: Clock, countKey: 'recentCount' },
  { name: '艺人', route: 'music-library', section: 'artists', icon: User, countKey: 'artistCount' },
  { name: '专辑', route: 'music-library', section: 'albums', icon: Disc, countKey: 'albumCount' },
  { name: '歌曲', route: 'music-library', section: 'tracks', icon: Music, countKey: 'trackCount' },
];
const libraryNavItems = computed(() => {
  if (!isLoggedIn.value) {
    return [];
  }
  return baseLibraryNavItems
      .filter((item) => (librarySummary.value[item.countKey] || 0) > 0)
      .map((item) => ({ ...item, count: librarySummary.value[item.countKey] || 0 }));
});

// 处理导航点击
const handleNavigate = (item) => {
  const target = { name: item.route };
  if (item.section) {
    target.query = { section: item.section };
  }
  emit('navigate', target);
};

const handleAllPlaylists = () => {
  emit('navigate', { name: 'music-library', query: { section: 'playlists' } });
};

const handleFavoritePlaylist = async () => {
  let target = favoritePlaylist.value;
  if (!target) {
    await fetchPlaylists();
    target = favoritePlaylist.value;
  }
  if (target?.id != null) {
    emit('select-playlist', target);
    return;
  }
  emit('navigate', { name: 'music-library', query: { section: 'tracks' } });
};

// 处理播放列表点击
const handlePlaylistClick = (playlist) => {
  emit('select-playlist', playlist);
};


const fetchLibrarySummary = async () => {
  if (!isLoggedIn.value) {
    librarySummary.value = { recentCount: 0, artistCount: 0, albumCount: 0, trackCount: 0 };
    return;
  }
  try {
    const response = await getMyLibrarySummary();
    const data = resolvePayload(response) || {};
    librarySummary.value = {
      recentCount: Number(data.recentCount || 0),
      artistCount: Number(data.artistCount || 0),
      albumCount: Number(data.albumCount || 0),
      trackCount: Number(data.trackCount || 0),
    };
  } catch (error) {
    librarySummary.value = { recentCount: 0, artistCount: 0, albumCount: 0, trackCount: 0 };
  }
};

const fetchPlaylists = async () => {
  try {
    const response = await fetchMyPlaylists();
    const data = resolveSuccess(response, '获取歌单失败');
    localPlaylists.value = Array.isArray(data) ? data : [];
  } catch (error) {
    localPlaylists.value = [];
  }
};

const openCreateDialog = () => {
  createError.value = '';
  isCreateDialogOpen.value = true;
};

const closeCreateDialog = () => {
  isCreateDialogOpen.value = false;
  createError.value = '';
  createForm.value = { title: '', coverFile: null, coverUrl: '' };
  if (coverPreview.value) {
    URL.revokeObjectURL(coverPreview.value);
  }
  coverPreview.value = '';
  dragActive.value = false;
  if (coverInputRef.value) {
    coverInputRef.value.value = '';
  }
};

const setCoverFile = (file) => {
  if (!file) return;
  if (coverPreview.value) {
    URL.revokeObjectURL(coverPreview.value);
  }
  createForm.value.coverFile = file;
  createForm.value.coverUrl = '';
  coverPreview.value = URL.createObjectURL(file);
};

const handleCoverChange = (event) => {
  const file = event.target.files?.[0];
  setCoverFile(file);
};

const triggerCoverPick = () => {
  coverInputRef.value?.click();
};

const clearCover = () => {
  if (coverPreview.value) {
    URL.revokeObjectURL(coverPreview.value);
  }
  coverPreview.value = '';
  createForm.value.coverFile = null;
  createForm.value.coverUrl = '';
  dragActive.value = false;
  if (coverInputRef.value) {
    coverInputRef.value.value = '';
  }
};

const onDragEnter = () => {
  dragActive.value = true;
};

const onDragOver = () => {
  dragActive.value = true;
};

const onDragLeave = () => {
  dragActive.value = false;
};

const onDrop = (event) => {
  dragActive.value = false;
  const file = event.dataTransfer?.files?.[0];
  setCoverFile(file);
};

const handleUploadCover = async () => {
  if (!createForm.value.coverFile) return;
  coverUploading.value = true;
  createError.value = '';
  try {
    const response = await uploadPlaylistCover(createForm.value.coverFile);
    const data = resolveSuccess(response, '封面上传失败');
    let coverUrl = '';
    if (typeof data === 'string') {
      coverUrl = data;
    } else if (data && typeof data === 'object') {
      coverUrl = data.url || data.coverUrl || data.path || '';
    }
    if (!coverUrl) {
      throw new Error('封面上传失败');
    }
    createForm.value.coverUrl = coverUrl;
  } catch (error) {
    createError.value = '封面上传失败，请重试';
  } finally {
    coverUploading.value = false;
  }
};

const handleCreatePlaylist = async () => {
  if (!createForm.value.title.trim()) {
    createError.value = '标题不能为空';
    return;
  }
  isSubmitting.value = true;
  createError.value = '';
  try {
    if (createForm.value.coverFile && !createForm.value.coverUrl) {
      await handleUploadCover();
    }
    const response = await createMyPlaylist({
      title: createForm.value.title.trim(),
      coverUrl: createForm.value.coverUrl || undefined
    });
    const playlistId = resolveSuccess(response, '创建失败');
    if (!playlistId) {
      throw new Error('创建失败');
    }
    await fetchPlaylists();
    await playerStore.loadPlaylists();
    closeCreateDialog();
  } catch (error) {
    createError.value = '创建失败，请稍后再试';
  } finally {
    isSubmitting.value = false;
  }
};

onMounted(async () => {
  syncLoginState();
  window.addEventListener('storage', syncLoginState);
  if (isLoggedIn.value && (!props.playlists || props.playlists.length === 0)) {
    await fetchPlaylists();
  }
  await fetchLibrarySummary();
});

onBeforeUnmount(() => {
  window.removeEventListener('storage', syncLoginState);
});

watch(
    () => isLoggedIn.value,
    () => {
      fetchLibrarySummary();
    }
);

watch(
    () => props.playlists,
    (next) => {
      if (Array.isArray(next) && next.length) {
        localPlaylists.value = next;
      }
    },
    { deep: true }
);
</script>
