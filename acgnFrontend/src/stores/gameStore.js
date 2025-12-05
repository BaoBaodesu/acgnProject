// src/stores/gameStore.js
import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import gameApi from '@/api/gameApi';

// =======================
// 本地测试数据（Mock）
// =======================
const TEST_PLATFORMS = [
    { code: 'steam', name: 'Steam' },
    { code: 'ps', name: 'PlayStation' },
    { code: 'xbox', name: 'Xbox' },
    { code: 'switch', name: 'Nintendo Switch' }
];

const TEST_TAGS = [
    { id: 1, name: '动作' },
    { id: 2, name: '角色扮演' },
    { id: 3, name: '独立游戏' },
    { id: 4, name: '开放世界' }
];

const TEST_FAVORITE_IDS = [101, 102, 201];

const TEST_USER_STATUS = [
    { gameId: 101, status: 'playing' },
    { gameId: 102, status: 'beaten' },
    { gameId: 201, status: 'not_started' }
];

export const useGameStore = defineStore('game', () => {
    // ==========================================
    // State
    // ==========================================
    const platforms = ref([]);          // 平台元数据
    const tags = ref([]);               // 标签元数据
    const isMetaDataLoaded = ref(false);

    const favoriteGameIds = ref(new Set());     // Set<number>
    const userGameStatuses = ref(new Map());    // Map<number, string>

    const loading = ref(false);

    // ==========================================
    // Getters
    // ==========================================

    // 是否已收藏
    const isFavorited = computed(() => (gameId) => {
        return favoriteGameIds.value.has(gameId);
    });

    // 获取游戏状态
    const getGameStatus = computed(() => (gameId) => {
        return userGameStatuses.value.get(gameId) || null;
    });

    // 平台 code -> name 映射
    const platformMap = computed(() => {
        const map = {};
        platforms.value.forEach((p) => {
            map[p.code] = p.name;
        });
        return map;
    });

    // ==========================================
    // Actions
    // ==========================================

    // 加载平台 / 标签 元数据（目前用本地测试数据）
    const fetchMetaData = async () => {
        if (isMetaDataLoaded.value) return;

        loading.value = true;
        try {
            // 真接后端时可以改成：
            // const [platformsData, tagsData] = await Promise.all([
            //   gameApi.fetchPlatforms(),
            //   gameApi.fetchGameTags()
            // ]);
            // platforms.value = platformsData;
            // tags.value = tagsData;

            platforms.value = TEST_PLATFORMS;
            tags.value = TEST_TAGS;
            isMetaDataLoaded.value = true;
        } catch (err) {
            console.error('Failed to load game meta data:', err);
        } finally {
            loading.value = false;
        }
    };

    // 加载当前用户的收藏、游戏状态（目前用本地测试数据）
    const fetchUserData = async () => {
        try {
            // 真实环境示例：
            // const favs = await gameApi.fetchUserFavoritesIds();
            // favoriteGameIds.value = new Set(favs);
            //
            // const library = await gameApi.fetchMyLibrary();
            // userGameStatuses.value.clear();
            // library.forEach(item => {
            //   userGameStatuses.value.set(item.gameId, item.status);
            // });

            favoriteGameIds.value = new Set(TEST_FAVORITE_IDS);
            userGameStatuses.value.clear();
            TEST_USER_STATUS.forEach((item) => {
                userGameStatuses.value.set(item.gameId, item.status);
            });

            console.log('Mock user game data loaded in gameStore');
        } catch (err) {
            console.error('Failed to sync user data:', err);
        }
    };

    // 切换收藏状态（乐观更新）
    const toggleFavorite = async (gameId) => {
        const isCurrentlyFav = favoriteGameIds.value.has(gameId);

        // 本地先改
        if (isCurrentlyFav) {
            favoriteGameIds.value.delete(gameId);
        } else {
            favoriteGameIds.value.add(gameId);
        }

        try {
            if (typeof gameApi.toggleFavorite === 'function') {
                await gameApi.toggleFavorite(gameId);
            } else {
                console.warn('gameApi.toggleFavorite is not implemented, only mock updated.');
            }
        } catch (err) {
            // 回滚
            if (isCurrentlyFav) {
                favoriteGameIds.value.add(gameId);
            } else {
                favoriteGameIds.value.delete(gameId);
            }
            console.error('Failed to toggle favorite:', err);
            throw err;
        }
    };

    // 更新游戏状态（在玩 / 通关等）
    const updateGameStatus = async (gameId, status) => {
        const oldStatus = userGameStatuses.value.get(gameId);

        userGameStatuses.value.set(gameId, status);

        try {
            if (typeof gameApi.updateGameStatus === 'function') {
                await gameApi.updateGameStatus(gameId, status);
            } else {
                console.warn('gameApi.updateGameStatus is not implemented, only mock updated.');
            }
        } catch (err) {
            // 回滚
            if (oldStatus) {
                userGameStatuses.value.set(gameId, oldStatus);
            } else {
                userGameStatuses.value.delete(gameId);
            }
            console.error('Failed to update status:', err);
            throw err;
        }
    };

    return {
        // state
        platforms,
        tags,
        favoriteGameIds,
        userGameStatuses,
        isMetaDataLoaded,
        loading,

        // getters
        isFavorited,
        getGameStatus,
        platformMap,

        // actions
        fetchMetaData,
        fetchUserData,
        toggleFavorite,
        updateGameStatus,
    };
});
