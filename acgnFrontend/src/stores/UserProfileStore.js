import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import dayjs from 'dayjs';
import { ElMessage } from 'element-plus';
import request, { BASE_URL } from '@/api/request';
import { fetchHistory as fetchHistoryApi } from '@/api/historyApi';
import { fetchMyFavoriteAnime, fetchMyFollowAnime } from '@/api/animeInteraction';
import { fetchMyFavoriteComic, fetchMyFollowComic } from '@/api/comicInteraction';
import { fetchMyFavoriteNovel, fetchMyFollowNovel } from '@/api/novelInteraction';
import { fetchMyFavoritePlaylists } from '@/api/musicApi';
import { toIdString } from '@/js/id';
import defaultAvatar from '@/assets/avatar.png';

const unwrap = (res) => {
    if (res && typeof res === 'object' && 'code' in res) {
        if (res.code !== 200) {
            throw new Error(res.message || '请求失败');
        }
        return res.data;
    }
    return res;
};

const formatDate = (value) => (value ? dayjs(value).format('YYYY-MM-DD') : '');

const historyTypeLabel = {
    1: '番剧',
    2: '视频',
    3: '漫画',
    4: '小说',
    5: '游戏',
    6: '音乐',
};

const historyTypeParam = {
    all: 'all',
    anime: 'anime',
    comic: 'comic',
    novel: 'novel',
    game: 'game',
};

const toAbsoluteUrl = (url) => {
    if (!url) return '';
    if (/^https?:\/\//i.test(url)) return url;
    return url.startsWith('/') ? `${BASE_URL}${url}` : `${BASE_URL}/${url}`;
};

const buildHistoryRoute = (record) => {
    const contentId = toIdString(record?.contentId);
    if (!contentId) return {};
    if (record.contentType === 6) {
        return {
            routeName: 'musicAlbumDetail',
            routeParams: { id: contentId },
        };
    }
    if (record.contentType === 5) {
        return {
            routeName: 'GameDetail',
            routeParams: { id: contentId },
        };
    }
    if (record.contentType === 3) {
        const query = {};
        if (record.chapterId != null) {
            query.chapterId = toIdString(record.chapterId);
        }
        if (record.pageNo != null) {
            query.page = String(record.pageNo);
        }
        return {
            routeName: 'ReaderModule',
            routeParams: { id: contentId },
            routeQuery: query,
        };
    }
    if (record.contentType === 4) {
        const query = {};
        if (record.chapterId != null) {
            query.chapterId = toIdString(record.chapterId);
        }
        return {
            routeName: 'NovelReader',
            routeParams: { id: contentId },
            routeQuery: query,
        };
    }
    const query = {};
    if (record.episodeId != null) {
        query.episodeId = toIdString(record.episodeId);
    }
    return {
        routeName: 'Player',
        routeParams: { id: contentId },
        routeQuery: query,
    };
};

const buildHistoryCard = (record) => {
    const episodeInfo = record.episodeTitle || (record.episodeNo ? `第 ${record.episodeNo} 集` : '');
    const chapterInfo = record.chapterTitle || (record.chapterIndex ? `第 ${record.chapterIndex} 话` : '');
    const progressInfo = record.progressValue ? `进度 ${record.progressValue}` : '';
    const routeInfo = buildHistoryRoute(record);

    return {
        id: record.historyId || record.contentId,
        title: record.title || '未命名内容',
        cover: toAbsoluteUrl(record.coverUrl) || defaultAvatar,
        contentType: record.contentType,
        type: historyTypeLabel[record.contentType] || '内容',
        episodes: record.episodeNo || record.chapterIndex || '',
        updateTime: record.lastViewedAt ? formatDate(record.lastViewedAt) : '',
        meta: episodeInfo || chapterInfo || progressInfo || '',
        descr: record.media || record.episodeTitle || record.chapterTitle || '',
        routeName: routeInfo.routeName,
        routeParams: routeInfo.routeParams || {},
        routeQuery: routeInfo.routeQuery || {},
    };
};

const buildFollowCard = (item, type, options = {}) => ({
    id: item.contentId || item.animeId || item.comicId || item.novelId || item.gameId,
    title: item.title || '未命名内容',
    cover: toAbsoluteUrl(item.coverUrl) || defaultAvatar,
    type,
    contentType: options.contentType || '',
    routeName: options.routeName,
    routeParams: options.routeParams || {},
    routeQuery: options.routeQuery || {},
    updateTime: formatDate(item.lastUpdateTime || item.releaseDate),
    meta: [
        item.latestEpNo ? `最新第${item.latestEpNo}集` : '',
        item.watchedEpNo ? `已看到第${item.watchedEpNo}集` : '',
        item.latestChapterIndex ? `最新第${item.latestChapterIndex}话` : '',
        item.lastReadChapterIndex ? `上次看到第${item.lastReadChapterIndex}话` : '',
        item.platformText,
        item.inLibrary ? '在库' : '',
        item.inWishlist ? '愿望单' : '',
    ].filter(Boolean).join(' · '),
    descr: item.description || '',
});

const buildMusicFavoriteCard = (item) => ({
    id: item.id,
    title: item.title || '未命名专辑',
    cover: toAbsoluteUrl(item.coverUrl) || defaultAvatar,
    type: '音乐专辑',
    contentType: 6,
    routeName: 'playlist-detail',
    routeParams: { id: item.id },
    updateTime: '',
    meta: item.trackCount ? `${item.trackCount} 首歌曲` : '',
    descr: item.description || '',
});

const buildFavoriteCard = (item, type, options = {}) => ({
    id: options.id ?? item.contentId,
    title: item.title || '未命名内容',
    cover: toAbsoluteUrl(item.coverUrl) || defaultAvatar,
    type,
    contentType: options.contentType || '',
    routeName: options.routeName,
    routeParams: options.routeParams || {},
    routeQuery: options.routeQuery || {},
    updateTime: formatDate(item.favoriteTime),
    meta: options.meta || '',
    descr: options.descr || '',
});

const appendAnimeFollowTask = (tasks) => {
    tasks.push(fetchMyFollowAnime().then(res => {
        const data = unwrap(res);
        return (data?.items || []).map(item => {
            const episodeId = item.watchedEpisodeId ? String(item.watchedEpisodeId) : null;
            const routeName = episodeId ? 'Player' : 'AnimeDetail';
            return buildFollowCard(item, '番剧', {
                contentType: 1,
                routeName,
                routeParams: { id: String(item.contentId || item.animeId) },
                routeQuery: episodeId ? { episodeId } : {},
            });
        });
    }));
};

const appendComicFollowTask = (tasks) => {
    tasks.push(fetchMyFollowComic().then(res => {
        const data = unwrap(res);
        return (data?.items || []).map(item => buildFollowCard(item, '漫画', {
            contentType: 3,
            routeName: 'ComicDetail',
            routeParams: { id: String(item.contentId || item.comicId) },
        }));
    }));
};

const appendNovelFollowTask = (tasks) => {
    tasks.push(fetchMyFollowNovel().then(res => {
        const data = unwrap(res);
        return (data?.items || []).map(item => buildFollowCard(item, '轻小说', {
            contentType: 4,
            routeName: 'NovelDetail',
            routeParams: { id: String(item.contentId || item.novelId) },
        }));
    }));
};

const appendAnimeFavoriteTask = (tasks) => {
    tasks.push(fetchMyFavoriteAnime().then(res => {
        const data = unwrap(res);
        return (data?.items || []).map(item => {
            const episodeId = item.episodeId ? String(item.episodeId) : null;
            const meta = item.episodeNo ? `第${item.episodeNo}集` : '';
            const id = `${item.contentId}-${episodeId || 'unknown'}`;
            return buildFavoriteCard(item, '番剧', {
                id,
                contentType: 1,
                routeName: 'Player',
                routeParams: { id: String(item.contentId) },
                routeQuery: episodeId ? { episodeId } : {},
                meta,
                descr: item.episodeTitle || '',
            });
        });
    }));
};

const appendComicFavoriteTask = (tasks) => {
    tasks.push(fetchMyFavoriteComic().then(res => {
        const data = unwrap(res);
        return (data?.items || []).map(item => {
            const chapterId = item.chapterId ? String(item.chapterId) : null;
            const meta = item.chapterIndex ? `第${item.chapterIndex}话` : '';
            const id = `${item.contentId}-${chapterId || 'unknown'}`;
            return buildFavoriteCard(item, '漫画', {
                id,
                contentType: 3,
                routeName: 'ReaderModule',
                routeParams: { id: String(item.contentId) },
                routeQuery: chapterId ? { chapterId } : {},
                meta,
                descr: item.chapterTitle || '',
            });
        });
    }));
};

const appendNovelFavoriteTask = (tasks) => {
    tasks.push(fetchMyFavoriteNovel().then(res => {
        const data = unwrap(res);
        return (data?.items || []).map(item => {
            const chapterId = item.chapterId ? String(item.chapterId) : null;
            const meta = item.chapterIndex ? `第${item.chapterIndex}章` : '';
            const id = `${item.contentId}-${chapterId || 'unknown'}`;
            return buildFavoriteCard(item, '轻小说', {
                id,
                contentType: 4,
                routeName: 'NovelReader',
                routeParams: { id: String(item.contentId) },
                routeQuery: chapterId ? { chapterId } : {},
                meta,
                descr: item.chapterTitle || '',
            });
        });
    }));
};

export const useUserProfileStore = defineStore('userProfile', () => {
    // --- State ---
    const user = ref(null);
    const isLoading = ref(false);
    const loadError = ref(null);
    const contentList = ref([]);

    // 导航状态
    const activeTab = ref('dynamic');
    const activeSubTab = ref('all');

    // --- Getters ---
    const genderText = computed(() => {
        if (!user.value) return '未知';
        return user.value.gender === 1 ? '男' : user.value.gender === 0 ? '女' : '未知';
    });

    const isVip = computed(() => user.value?.vip === 1);

    // 选项卡配置
    const tabs = [
        { key: 'dynamic', label: '动态', icon: 'SparklesIcon' },
        { key: 'favorite', label: '收藏夹', icon: 'HeartIcon' },
        { key: 'history', label: '观看历史', icon: 'ClockIcon' },
        { key: 'settings', label: '页面设置', icon: 'Cog6ToothIcon' },
    ];

    const subTabsMap = {
        dynamic: [
            { key: 'all', label: '全部' },
            { key: 'anime', label: '番剧' },
            { key: 'comic', label: '漫画' },
            { key: 'novel', label: '小说' },
        ],
        favorite: [
            { key: 'all', label: '全部收藏' },
            { key: 'anime', label: '番剧收藏' },
            { key: 'comic', label: '漫画收藏' },
            { key: 'novel', label: '轻小说收藏' },
            { key: 'music', label: '音乐专辑收藏' },
        ],
        history: [{ key: 'all', label: '全部记录' }],
        settings: [{ key: 'all', label: '通用设置' }],
    };

    const currentSubTabs = computed(() => subTabsMap[activeTab.value] || []);

    // --- Actions ---

    // 加载用户信息
    const fetchUser = async (uid) => {
        try {
            const res = await request.get(`/user/${uid}`, { authMode: 'none' });
            const data = unwrap(res);
            user.value = data;
        } catch (error) {
            ElMessage.error(error.message || '用户信息获取失败');
            user.value = null;
        }
    };

    // 加载内容列表
    const fetchContent = async () => {
        isLoading.value = true;
        loadError.value = null;
        contentList.value = [];

        try {
            if (activeTab.value === 'history') {
                const historyRes = await fetchHistoryApi({
                    type: historyTypeParam[activeSubTab.value] || 'all',
                    page: 1,
                    size: 20,
                    includeSubscribe: activeTab.value === 'dynamic',
                });
                if (historyRes?.code && historyRes.code !== 200) {
                    throw new Error(historyRes.message || '历史记录加载失败');
                }
                const historyData = historyRes?.data ?? historyRes;
                const records = historyData?.groups?.flatMap(group => group.items || []) || [];
                contentList.value = records.map(buildHistoryCard);
                return;
            }

            if (activeTab.value === 'dynamic') {
                const tasks = [];
                if (['all', 'anime'].includes(activeSubTab.value)) {
                    appendAnimeFollowTask(tasks);
                }
                if (['all', 'comic'].includes(activeSubTab.value)) {
                    appendComicFollowTask(tasks);
                }
                if (['all', 'novel'].includes(activeSubTab.value)) {
                    appendNovelFollowTask(tasks);
                }
                const results = await Promise.allSettled(tasks);
                const fulfilled = results
                    .filter(result => result.status === 'fulfilled')
                    .flatMap(result => result.value);
                const hasError = results.some(result => result.status === 'rejected');
                if (!fulfilled.length && hasError) {
                    throw new Error('动态加载失败');
                }
                contentList.value = fulfilled;
                return;
            }

            if (activeTab.value === 'favorite') {
                const tasks = [];
                if (['all', 'anime'].includes(activeSubTab.value)) {
                    appendAnimeFavoriteTask(tasks);
                }
                if (['all', 'comic'].includes(activeSubTab.value)) {
                    appendComicFavoriteTask(tasks);
                }
                if (['all', 'novel'].includes(activeSubTab.value)) {
                    appendNovelFavoriteTask(tasks);
                }
                if (['all', 'music'].includes(activeSubTab.value)) {
                    tasks.push(fetchMyFavoritePlaylists().then(res => {
                        const data = unwrap(res);
                        return (data?.items || []).map(item => buildMusicFavoriteCard(item));
                    }));
                }
                const results = await Promise.allSettled(tasks);
                const fulfilled = results
                    .filter(result => result.status === 'fulfilled')
                    .flatMap(result => result.value);
                const hasError = results.some(result => result.status === 'rejected');
                if (!fulfilled.length && hasError) {
                    throw new Error('收藏加载失败');
                }
                contentList.value = fulfilled;
                return;
            }

            contentList.value = [];
        } catch (e) {
            loadError.value = '加载失败，请重试';
            ElMessage.error(e.message || '数据加载出错');
        } finally {
            isLoading.value = false;
        }
    };

    const setActiveTab = (tab) => {
        activeTab.value = tab;
        // 重置子标签为第一个
        activeSubTab.value = subTabsMap[tab]?.[0]?.key || 'all';
        fetchContent();
    };

    const setSubTab = (subKey) => {
        activeSubTab.value = subKey;
        fetchContent();
    };

    return {
        user,
        isLoading,
        loadError,
        contentList,
        activeTab,
        activeSubTab,
        genderText,
        isVip,
        tabs,
        currentSubTabs,
        fetchUser,
        fetchContent,
        setActiveTab,
        setSubTab
    };
});
