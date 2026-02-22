<template>
  <aside class="music-sidebar">
    <div class="sidebar-logo">
      <div class="logo-icon">
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="currentColor" class="w-5 h-5 text-white">
          <path d="M19.952 1.651a.75.75 0 01.298.599V16.303a3 3 0 01-2.176 2.884l-1.32.377a2.553 2.553 0 11-1.403-4.909l2.311-.66a1.5 1.5 0 001.088-1.442V6.994l-9 2.572v9.737a3 3 0 01-2.176 2.884l-1.32.377a2.553 2.553 0 11-1.402-4.909l2.31-.66a1.5 1.5 0 001.088-1.442V5.25a.75.75 0 01.544-.721l10.5-3a.75.75 0 01.456.122z"/>
        </svg>
      </div>
      <span class="logo-text">ACGN Music</span>
    </div>

    <nav class="nav-main">
      <router-link :to="{ name: 'music-home' }" class="nav-item" :class="{ active: routeName === 'music-home' }">
        <HomeIcon class="nav-icon" />
        <span>主页</span>
      </router-link>
      <router-link :to="{ name: 'music-discover' }" class="nav-item" :class="{ active: routeName === 'music-discover' }">
        <GlobeAltIcon class="nav-icon" />
        <span>新发现</span>
      </router-link>
      <router-link :to="{ name: 'music-search' }" class="nav-item" :class="{ active: routeName === 'music-search' }">
        <MagnifyingGlassIcon class="nav-icon" />
        <span>搜索</span>
      </router-link>
      <router-link :to="{ name: 'music-albums' }" class="nav-item" :class="{ active: routeName === 'music-albums' }">
        <CircleStackIcon class="nav-icon" />
        <span>全部专辑</span>
      </router-link>
      <router-link :to="{ name: 'music-artists' }" class="nav-item" :class="{ active: routeName === 'music-artists' }">
        <UserIcon class="nav-icon" />
        <span>全部艺人</span>
      </router-link>
    </nav>

    <template v-if="isLoggedIn">
    <div class="sidebar-section">
      <div class="section-header" @click="libOpen = !libOpen">
        <span class="section-label">资料库</span>
        <div class="section-right">
          <EllipsisHorizontalIcon class="dots-icon" />
          <ChevronDownIcon class="chevron" :class="{ collapsed: !libOpen }" />
        </div>
      </div>
      <div v-show="libOpen" class="section-list">
        <router-link :to="{ name: 'music-library', query: { section: 'recent' } }" class="nav-item" :class="{ active: isLib('recent') }">
          <ClockIcon class="nav-icon" />
          <span>最近添加</span>
        </router-link>
        <router-link :to="{ name: 'music-library', query: { section: 'artists' } }" class="nav-item" :class="{ active: isLib('artists') }">
          <UserIcon class="nav-icon" />
          <span>艺人</span>
          <span v-if="lib.artistCount" class="count-badge">{{ lib.artistCount }}</span>
        </router-link>
        <router-link :to="{ name: 'music-library', query: { section: 'albums' } }" class="nav-item" :class="{ active: isLib('albums') }">
          <CircleStackIcon class="nav-icon" />
          <span>专辑</span>
          <span v-if="lib.albumCount" class="count-badge">{{ lib.albumCount }}</span>
        </router-link>
        <router-link :to="{ name: 'music-library', query: { section: 'songs' } }" class="nav-item" :class="{ active: isLib('songs') }">
          <MusicalNoteIcon class="nav-icon" />
          <span>歌曲</span>
          <span v-if="lib.songCount" class="count-badge">{{ lib.songCount }}</span>
        </router-link>
      </div>
    </div>

    <div class="sidebar-section playlist-grow">
      <div class="section-header" @click="plOpen = !plOpen">
        <span class="section-label">播放列表</span>
        <div class="section-right">
          <button class="icon-btn" title="新建播放列表" @click.stop="$emit('create-playlist')">
            <PlusIcon class="w-4 h-4" />
          </button>
          <ChevronDownIcon class="chevron" :class="{ collapsed: !plOpen }" />
        </div>
      </div>
      <div v-show="plOpen" class="section-list playlist-scroll">
        <router-link :to="{ name: 'music-library', query: { section: 'playlists' } }" class="nav-item" :class="{ active: isLib('playlists') }">
          <QueueListIcon class="nav-icon" />
          <span>所有播放列表</span>
        </router-link>
        <router-link
            :to="favoritePlaylistId ? { name: 'playlist-detail', params: { id: favoritePlaylistId } } : { name: 'music-library', query: { section: 'playlists' } }"
            class="nav-item"
            :class="{ active: isFavoritePlaylistActive || (!favoritePlaylistId && isLib('playlists')) }"
        >
          <HeartIcon class="nav-icon" />
          <span>喜爱歌曲</span>
        </router-link>
        <template v-if="playlistsForList && playlistsForList.length">
          <router-link v-for="pl in playlistsForList" :key="pl.id" :to="{ name: 'playlist-detail', params: { id: pl.id } }" class="nav-item" active-class="active">
            <MusicalNoteIcon class="nav-icon" />
            <span class="truncate-text">{{ pl.title || pl.name }}</span>
          </router-link>
        </template>
        <p v-else class="empty-text">暂无自建播放列表</p>
      </div>
    </div>
    </template>
  </aside>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue';
import { useRoute } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { isTokenValid } from '@/js/auth';
import {
  HomeIcon,
  GlobeAltIcon,
  MagnifyingGlassIcon,
  ClockIcon,
  UserIcon,
  MusicalNoteIcon,
  HeartIcon,
  PlusIcon,
  ChevronDownIcon,
  QueueListIcon,
  CircleStackIcon,
  EllipsisHorizontalIcon,
} from '@heroicons/vue/24/outline';

defineEmits(['create-playlist']);

const route = useRoute();
const store = useMusicPlayerStore();

const libOpen = ref(true);
const plOpen = ref(true);

const isLoggedIn = computed(() => isTokenValid());
const routeName = computed(() => route.name);
const lib = computed(() => store.userLibrary || {});
const userPlaylists = computed(() => store.playlists || []);

const favoritePlaylistId = computed(() => {
  const list = store.playlists || [];
  const pl = list.find((p) => p.shortName === 'favorite' || p.title === '喜爱歌曲');
  return pl?.id ?? null;
});

/** 用于侧栏列表的播放列表：排除喜爱歌曲，避免与上方固定「喜爱歌曲」重复显示 */
const playlistsForList = computed(() => {
  const list = userPlaylists.value || [];
  const fid = favoritePlaylistId.value;
  if (fid == null) return list;
  return list.filter((p) => String(p.id) !== String(fid));
});

const isFavoritePlaylistActive = computed(() =>
  route.name === 'playlist-detail' && favoritePlaylistId.value != null && String(route.params?.id) === String(favoritePlaylistId.value)
);

function isLib(section) {
  return route.name === 'music-library' && route.query.section === section;
}

onMounted(() => {
  if (!isLoggedIn.value) return;
  if (!store.userLibrary?.loaded) {
    store.loadUserLibrarySummary();
  }
  if (!store.playlists?.length) {
    store.loadPlaylists();
  }
});

watch(() => route.name, () => {
  if (route.name === 'music-library' && isLoggedIn.value && !store.userLibrary?.loaded) {
    store.loadUserLibrarySummary();
  }
});

watch(isLoggedIn, (val) => {
  if (val) {
    store.loadUserLibrarySummary();
    store.loadPlaylists();
  }
});
</script>

<style scoped>
.music-sidebar {
  width: 230px;
  flex-shrink: 0;
  background: #fbfbfb;
  border-right: 1px solid #e5e5e7;
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow-y: auto;
  user-select: none;
}
.sidebar-logo { display: flex; align-items: center; gap: 10px; padding: 20px 20px 16px; }
.logo-icon { width: 34px; height: 34px; border-radius: 9px; background: linear-gradient(135deg, #fc3c44, #d12f6b); display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.logo-text { font-size: 15px; font-weight: 700; color: #1d1d1f; letter-spacing: -0.3px; }
.nav-main { padding: 0 8px 4px; }
.nav-item { display: flex; align-items: center; gap: 10px; padding: 7px 12px; border-radius: 8px; font-size: 13px; color: #1d1d1f; text-decoration: none; transition: background 0.15s; cursor: pointer; line-height: 1.4; }
.nav-item:hover { background: #f0f0f0; }
.nav-item.active { background: #fce4e6; color: #d63341; font-weight: 500; }
.nav-icon { width: 18px; height: 18px; flex-shrink: 0; opacity: 0.7; }
.nav-item.active .nav-icon { opacity: 1; color: #d63341; }
.count-badge { margin-left: auto; font-size: 11px; color: #999; font-variant-numeric: tabular-nums; }
.sidebar-section { border-top: 1px solid #e5e5e7; margin-top: 4px; padding-top: 4px; }
.section-header { display: flex; align-items: center; justify-content: space-between; padding: 8px 12px 4px 20px; cursor: pointer; }
.section-label { font-size: 11px; font-weight: 700; color: #86868b; text-transform: uppercase; letter-spacing: 0.5px; }
.section-right { display: flex; align-items: center; gap: 2px; }
.dots-icon { width: 18px; height: 18px; color: #86868b; opacity: 0; transition: opacity 0.2s; }
.section-header:hover .dots-icon { opacity: 1; }
.icon-btn { width: 24px; height: 24px; display: flex; align-items: center; justify-content: center; border-radius: 6px; border: none; background: transparent; color: #86868b; cursor: pointer; transition: background 0.15s; }
.icon-btn:hover { background: #e5e5e7; }
.chevron { width: 16px; height: 16px; color: #86868b; transition: transform 0.2s; }
.chevron.collapsed { transform: rotate(-90deg); }
.section-list { padding: 2px 8px 6px; }
.playlist-grow { flex: 1; min-height: 0; display: flex; flex-direction: column; }
.playlist-scroll { overflow-y: auto; max-height: 280px; flex: 1; }
.truncate-text { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; flex: 1; }
.empty-text { padding: 4px 12px; font-size: 12px; color: #b0b0b0; margin: 0; }
.music-sidebar::-webkit-scrollbar { width: 4px; }
.music-sidebar::-webkit-scrollbar-thumb { background: rgba(0,0,0,0.08); border-radius: 2px; }
</style>
