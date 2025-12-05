// src/api/gameApi.js
import request from '@/api/request';

/**
 * 注意：
 * 1. “全部游戏 / 新闻 / 平台 / 我的游戏库 / 补丁&Mod” 都走下面的静态测试数据
 * 2. 其它还没用到的接口，先保留原来的 request 调用
 */

/* ============================
 * 静态测试数据
 * ============================ */

// 平台
const MOCK_PLATFORMS = [
    { code: 'steam', name: 'Steam' },
    { code: 'ps', name: 'PlayStation' },
    { code: 'xbox', name: 'Xbox' },
    { code: 'switch', name: 'Nintendo Switch' }
];

// 标签
const MOCK_TAGS = [
    { id: 1, name: '动作' },
    { id: 2, name: '角色扮演' },
    { id: 3, name: '独立游戏' },
    { id: 4, name: '开放世界' },
    { id: 5, name: '射击' }
];

// 全部游戏 / 平台 共用
const MOCK_GAMES = [
    {
        id: 101,
        title: '黑神话：悟空',
        coverUrl:
            'https://images.unsplash.com/photo-1526402461234-4f3a83aee0c2?auto=format&fit=crop&w=600&h=800&q=80',
        releaseDate: '2024-08-20',
        status: 'released',
        isExclusive: false,
        popularity: 99,
        rating: 9.5,
        platforms: [
            { code: 'steam', name: 'Steam' },
            { code: 'ps', name: 'PlayStation' }
        ],
        tags: ['动作', '角色扮演', '开放世界']
    },
    {
        id: 102,
        title: '艾尔登法环',
        coverUrl:
            'https://images.unsplash.com/photo-1493711662062-fa541adb3fc8?auto=format&fit=crop&w=600&h=800&q=80',
        releaseDate: '2022-02-25',
        status: 'released',
        isExclusive: false,
        popularity: 97,
        rating: 9.7,
        platforms: [
            { code: 'steam', name: 'Steam' },
            { code: 'ps', name: 'PlayStation' },
            { code: 'xbox', name: 'Xbox' }
        ],
        tags: ['动作', '角色扮演']
    },
    {
        id: 103,
        title: '塞尔达传说：王国之泪',
        coverUrl:
            'https://images.unsplash.com/photo-1538481199705-c710c4e965fc?auto=format&fit=crop&w=600&h=800&q=80',
        releaseDate: '2023-05-12',
        status: 'released',
        isExclusive: true,
        popularity: 95,
        rating: 9.6,
        platforms: [{ code: 'switch', name: 'Nintendo Switch' }],
        tags: ['动作', '开放世界']
    },
    {
        id: 104,
        title: '星空 Starfield',
        coverUrl:
            'https://images.unsplash.com/photo-1511512578047-dfb367046420?auto=format&fit=crop&w=600&h=800&q=80',
        releaseDate: '2023-09-06',
        status: 'released',
        isExclusive: false,
        popularity: 80,
        rating: 8.1,
        platforms: [
            { code: 'steam', name: 'Steam' },
            { code: 'xbox', name: 'Xbox' }
        ],
        tags: ['角色扮演', '开放世界']
    },
    {
        id: 105,
        title: '最终幻想 XVI',
        coverUrl:
            'https://images.unsplash.com/photo-1552820728-8b83bb6b773f?auto=format&fit=crop&w=600&h=800&q=80',
        releaseDate: '2023-06-22',
        status: 'released',
        isExclusive: true,
        popularity: 82,
        rating: 8.5,
        platforms: [{ code: 'ps', name: 'PlayStation' }],
        tags: ['角色扮演']
    },
    {
        id: 201,
        title: '赛博朋克 2077：往日之影',
        coverUrl:
            'https://images.unsplash.com/photo-1538481199705-c710c4e965fc?auto=format&fit=crop&w=600&h=800&q=80',
        releaseDate: '2023-09-26',
        status: 'released',
        isExclusive: false,
        popularity: 93,
        rating: 9.0,
        platforms: [
            { code: 'steam', name: 'Steam' },
            { code: 'ps', name: 'PlayStation' },
            { code: 'xbox', name: 'Xbox' }
        ],
        tags: ['动作', '开放世界']
    },
    {
        id: 301,
        title: 'GTA 6',
        coverUrl:
            'https://images.unsplash.com/photo-1511512578047-dfb367046420?auto=format&fit=crop&w=600&h=800&q=80',
        releaseDate: '2025-10-01',
        status: 'upcoming',
        isExclusive: false,
        popularity: 100,
        rating: 0,
        platforms: [
            { code: 'ps', name: 'PlayStation' },
            { code: 'xbox', name: 'Xbox' }
        ],
        tags: ['动作', '开放世界']
    }
];

// 新闻
const MOCK_NEWS = [
    {
        id: 1,
        title: '《艾尔登法环》DLC "黄金树之影" 发售日确定',
        summary: 'FromSoftware 公布 DLC 发售日与全新实机预告，玩家将再次踏入交界地。',
        coverUrl:
            'https://images.unsplash.com/photo-1605901309584-818e25960a8f?auto=format&fit=crop&w=900&q=80',
        publishDate: '2025-12-04',
        source: 'ACGN Station',
        category: 'official',
        viewCount: 5123,
        associatedGames: [{ id: 102, name: '艾尔登法环' }],
        content:
            '<p>FromSoftware 宣布《艾尔登法环》大型 DLC「黄金树之影」正式确定发售日……（此处为示例内容）。</p>',
        sourceUrl: 'https://example.com/news/1'
    },
    {
        id: 2,
        title: 'Steam 冬季特卖时间公开，年度折扣来袭',
        summary: 'Valve 公布 2025 年冬季特卖时间表，众多 3A 大作与独立佳作即将打折。',
        coverUrl:
            'https://images.unsplash.com/photo-1526402461234-4f3a83aee0c2?auto=format&fit=crop&w=900&q=80',
        publishDate: '2025-12-03',
        source: 'ACGN Station',
        category: 'event',
        viewCount: 10234,
        associatedGames: [{ id: 101, name: '黑神话：悟空' }],
        content: '<p>本次冬促将覆盖绝大部分热门游戏……</p>',
        sourceUrl: 'https://example.com/news/2'
    },
    {
        id: 3,
        title: 'TGA 2025 年度游戏提名公布',
        summary: '《黑神话：悟空》《GTA 6》等作品入围年度游戏评选。',
        coverUrl:
            'https://images.unsplash.com/photo-1511512578047-dfb367046420?auto=format&fit=crop&w=900&q=80',
        publishDate: '2025-12-02',
        source: 'ACGN Station',
        category: 'column',
        viewCount: 8534,
        associatedGames: [
            { id: 101, name: '黑神话：悟空' },
            { id: 301, name: 'GTA 6' }
        ],
        content: '<p>TGA 2025 提名名单正式公布，包括……</p>',
        sourceUrl: 'https://example.com/news/3'
    },
    {
        id: 4,
        title: '《星空》推出性能优化大型更新',
        summary: 'Bethesda 推出新补丁，大幅提升 PC 与 Xbox 版性能表现。',
        coverUrl:
            'https://images.unsplash.com/photo-1518770660439-4636190af475?auto=format&fit=crop&w=900&q=80',
        publishDate: '2025-12-01',
        source: 'ACGN Station',
        category: 'patch',
        viewCount: 4321,
        associatedGames: [{ id: 104, name: '星空 Starfield' }],
        content: '<p>本次更新着重优化……</p>',
        sourceUrl: 'https://example.com/news/4'
    }
];

// 我的游戏库
let MOCK_MY_GAMES = [
    {
        id: 101,
        title: '黑神话：悟空',
        coverUrl:
            'https://images.unsplash.com/photo-1526402461234-4f3a83aee0c2?auto=format&fit=crop&w=600&h=800&q=80',
        releaseDate: '2024-08-20',
        platforms: [
            { code: 'steam', name: 'Steam' },
            { code: 'ps', name: 'PlayStation' }
        ],
        userStatus: 'playing',
        lastPlayed: '2025-12-03',
        addedDate: '2024-08-21',
        isFavorited: true
    },
    {
        id: 102,
        title: '艾尔登法环',
        coverUrl:
            'https://images.unsplash.com/photo-1493711662062-fa541adb3fc8?auto=format&fit=crop&w=600&h=800&q=80',
        releaseDate: '2022-02-25',
        platforms: [
            { code: 'steam', name: 'Steam' },
            { code: 'ps', name: 'PlayStation' }
        ],
        userStatus: 'beaten',
        lastPlayed: '2025-11-20',
        addedDate: '2022-03-01',
        isFavorited: true
    },
    {
        id: 201,
        title: '赛博朋克 2077：往日之影',
        coverUrl:
            'https://images.unsplash.com/photo-1511512578047-dfb367046420?auto=format&fit=crop&w=600&h=800&q=80',
        releaseDate: '2023-09-26',
        platforms: [
            { code: 'steam', name: 'Steam' },
            { code: 'xbox', name: 'Xbox' }
        ],
        userStatus: 'not_started',
        lastPlayed: '',
        addedDate: '2023-10-01',
        isFavorited: false
    },
    {
        id: 103,
        title: '塞尔达传说：王国之泪',
        coverUrl:
            'https://images.unsplash.com/photo-1538481199705-c710c4e965fc?auto=format&fit=crop&w=600&h=800&q=80',
        releaseDate: '2023-05-12',
        platforms: [{ code: 'switch', name: 'Nintendo Switch' }],
        userStatus: 'dropped',
        lastPlayed: '2025-01-10',
        addedDate: '2023-05-20',
        isFavorited: false
    }
];

// 补丁 / Mod
const MOCK_PATCH_MODS = [
    {
        id: 1,
        title: '《上古卷轴V》4K 高清材质包',
        associatedGame: { id: 9991, name: '上古卷轴 V：天际' },
        type: 'mod',
        version: 'v3.2',
        platform: 'PC (Steam)',
        updatedAt: '2025-12-02',
        description: '替换绝大部分场景与人物材质，支持最高 4K 分辨率。',
        downloadUrl: '#'
    },
    {
        id: 2,
        title: '《艾尔登法环》帧数解锁补丁',
        associatedGame: { id: 102, name: '艾尔登法环' },
        type: 'mod',
        version: 'v1.0',
        platform: 'PC (Steam)',
        updatedAt: '2025-11-30',
        description: '解除 60fps 限制，支持高刷显示器。',
        downloadUrl: '#'
    },
    {
        id: 3,
        title: '《黑神话：悟空》官方性能优化补丁',
        associatedGame: { id: 101, name: '黑神话：悟空' },
        type: 'official_patch',
        version: '1.0.5',
        platform: 'PC / PS5',
        updatedAt: '2025-12-01',
        description: '优化加载时间、修复部分卡顿与闪退问题。',
        downloadUrl: '#'
    }
];

/* ============================
 * 工具函数
 * ============================ */

function filterAndPaginate(list, { page = 1, pageSize = 20 }) {
    const total = list.length;
    const start = (page - 1) * pageSize;
    const items = list.slice(start, start + pageSize);
    return { items, total };
}

/* ============================
 * API 封装（带静态数据）
 * ============================ */

const gameApi = {
    /* --------- 全部游戏 / 搜索 ---------- */
    searchGames(params = {}) {
        const {
            keyword = '',
            platform = [],
            tag = [],
            status = '',
            sort = 'popular',
            page = 1,
            pageSize = 20
        } = params;

        let list = [...MOCK_GAMES];

        if (keyword) {
            const kw = keyword.toLowerCase();
            list = list.filter((g) => g.title.toLowerCase().includes(kw));
        }

        if (platform && platform.length) {
            const arr = Array.isArray(platform) ? platform : [platform];
            list = list.filter(
                (g) =>
                    g.platforms &&
                    g.platforms.some((p) => arr.includes(p.code))
            );
        }

        if (tag && tag.length) {
            const tags = Array.isArray(tag) ? tag : [tag];
            list = list.filter(
                (g) =>
                    g.tags &&
                    g.tags.some((t) => tags.includes(t))
            );
        }

        if (status === 'released') {
            list = list.filter((g) => g.status === 'released');
        } else if (status === 'upcoming') {
            list = list.filter((g) => g.status === 'upcoming');
        }

        switch (sort) {
            case 'latest':
            case 'releaseDate':
                list.sort(
                    (a, b) =>
                        new Date(b.releaseDate) - new Date(a.releaseDate)
                );
                break;
            case 'rating':
                list.sort((a, b) => (b.rating || 0) - (a.rating || 0));
                break;
            case 'popular':
            default:
                list.sort(
                    (a, b) => (b.popularity || 0) - (a.popularity || 0)
                );
                break;
        }

        return Promise.resolve(filterAndPaginate(list, { page, pageSize }));
    },

    /* --------- 新闻列表 / 详情 ---------- */

    // 头条（最多 3 条）
    fetchTopNews(category = 'all') {
        let list = [...MOCK_NEWS];
        if (category && category !== 'all') {
            list = list.filter((n) => n.category === category);
        }
        list.sort((a, b) => b.viewCount - a.viewCount);
        return Promise.resolve(list.slice(0, 3));
    },

    // 主列表：GameNewsHome.vue 调用
    fetchNews(params = {}) {
        const {
            category = 'all',
            keyword = '',
            page = 1,
            pageSize = 10
        } = params;

        let list = [...MOCK_NEWS];

        if (category && category !== 'all') {
            list = list.filter((n) => n.category === category);
        }

        if (keyword) {
            const kw = keyword.toLowerCase();
            list = list.filter(
                (n) =>
                    n.title.toLowerCase().includes(kw) ||
                    n.summary.toLowerCase().includes(kw)
            );
        }

        list.sort(
            (a, b) =>
                new Date(b.publishDate) - new Date(a.publishDate)
        );

        return Promise.resolve(filterAndPaginate(list, { page, pageSize }));
    },

    // 热门新闻侧边栏
    fetchHotTopics() {
        const list = [...MOCK_NEWS].sort(
            (a, b) => b.viewCount - a.viewCount
        );
        return Promise.resolve(list);
    },

    // 新闻详情页
    fetchNewsDetail(id) {
        const item = MOCK_NEWS.find((n) => n.id === Number(id));
        if (!item) {
            return Promise.reject(new Error('News not found'));
        }
        return Promise.resolve(item);
    },

    /* --------- 平台相关 ---------- */

    fetchPlatforms() {
        return Promise.resolve(MOCK_PLATFORMS);
    },

    fetchGameTags() {
        return Promise.resolve(MOCK_TAGS);
    },

    fetchPlatformDetail(code) {
        const platform = MOCK_PLATFORMS.find(
            (p) => p.code === code
        );
        if (!platform) {
            return Promise.reject(new Error('Platform not found'));
        }
        // 额外补充描述、logo
        return Promise.resolve({
            code: platform.code,
            name: platform.name,
            logoUrl:
                'https://dummyimage.com/160x60/000/fff&text=' +
                encodeURIComponent(platform.name),
            description: `${platform.name} 平台的示例介绍文本，用于测试页面布局。`,
            themeColor:
                platform.code === 'steam'
                    ? '#1b2838'
                    : platform.code === 'ps'
                        ? '#003087'
                        : platform.code === 'xbox'
                            ? '#107c10'
                            : '#e60012'
        });
    },

    // GamePlatformView.vue 调用
    fetchPlatformGames(code, mode, params = {}) {
        const { page = 1, pageSize = 24, tag } = params;
        let list = MOCK_GAMES.filter((g) =>
            g.platforms?.some((p) => p.code === code)
        );

        if (tag && tag !== 'all') {
            list = list.filter((g) => g.tags?.includes(tag));
        }

        if (mode === 'exclusive') {
            list = list.filter((g) => g.isExclusive);
        } else if (mode === 'new') {
            list.sort(
                (a, b) =>
                    new Date(b.releaseDate) - new Date(a.releaseDate)
            );
        } else {
            // popular
            list.sort(
                (a, b) => (b.popularity || 0) - (a.popularity || 0)
            );
        }

        return Promise.resolve(filterAndPaginate(list, { page, pageSize }));
    },

    // 下拉搜索用
    searchGamesForSelect(keyword) {
        if (!keyword) return Promise.resolve([]);
        const kw = keyword.toLowerCase();
        const list = MOCK_GAMES.filter((g) =>
            g.title.toLowerCase().includes(kw)
        ).map((g) => ({ id: g.id, name: g.title }));
        return Promise.resolve(list);
    },

    /* --------- 我的游戏库 ---------- */

    // 用于筛选框的平台列表（只返回用户拥有的）
    fetchPlatformsForUser() {
        const map = new Map();
        MOCK_MY_GAMES.forEach((g) => {
            (g.platforms || []).forEach((p) => {
                map.set(p.code, p);
            });
        });
        return Promise.resolve(Array.from(map.values()));
    },

    // MyGameLibrary.vue 调用
    fetchMyGames(params = {}) {
        const { status = 'all', platformCode = 'all', sort = 'lastPlayed' } =
            params;

        let list = [...MOCK_MY_GAMES];

        if (status && status !== 'all') {
            list = list.filter((g) => g.userStatus === status);
        }

        if (platformCode && platformCode !== 'all') {
            list = list.filter((g) =>
                g.platforms?.some((p) => p.code === platformCode)
            );
        }

        switch (sort) {
            case 'addedDate':
                list.sort(
                    (a, b) =>
                        new Date(b.addedDate) - new Date(a.addedDate)
                );
                break;
            case 'title':
                list.sort((a, b) => a.title.localeCompare(b.title));
                break;
            case 'releaseDate':
                list.sort(
                    (a, b) =>
                        new Date(b.releaseDate) - new Date(a.releaseDate)
                );
                break;
            case 'lastPlayed':
            default:
                list.sort(
                    (a, b) =>
                        new Date(b.lastPlayed || 0) -
                        new Date(a.lastPlayed || 0)
                );
                break;
        }

        return Promise.resolve(list);
    },

    updateGameStatus(id, status) {
        const idx = MOCK_MY_GAMES.findIndex(
            (g) => g.id === Number(id)
        );
        if (idx !== -1) {
            MOCK_MY_GAMES[idx] = {
                ...MOCK_MY_GAMES[idx],
                userStatus: status,
                lastPlayed: new Date().toISOString().slice(0, 10)
            };
        }
        return Promise.resolve({ success: true });
    },

    removeFromLibrary(id) {
        MOCK_MY_GAMES = MOCK_MY_GAMES.filter(
            (g) => g.id !== Number(id)
        );
        return Promise.resolve({ success: true });
    },

    // 供 Pinia store 使用的简单别名（只做假数据）
    toggleFavoriteGame(id, favorite = true) {
        const item = MOCK_MY_GAMES.find(
            (g) => g.id === Number(id)
        );
        if (item) item.isFavorited = favorite;
        return Promise.resolve({ success: true });
    },
    toggleFavorite(id) {
        // 让 gameStore 可以调用
        return this.toggleFavoriteGame(id, true);
    },

    /* --------- 补丁 / Mod Hub ---------- */
    fetchPatchModList(params = {}) {
        const { gameId, type, platformCode, page = 1, pageSize = 15 } = params;
        let list = [...MOCK_PATCH_MODS];

        if (gameId) {
            list = list.filter(
                (p) => p.associatedGame.id === Number(gameId)
            );
        }
        if (type && type !== 'all') {
            list = list.filter((p) => p.type === type);
        }
        if (platformCode && platformCode !== 'all') {
            list = list.filter((p) =>
                p.platform.toLowerCase().includes(platformCode)
            );
        }

        list.sort(
            (a, b) =>
                new Date(b.updatedAt) - new Date(a.updatedAt)
        );

        return Promise.resolve(filterAndPaginate(list, { page, pageSize }));
    },

    /* ==========================
     * 其它接口：暂时保持原样
     * ========================== */

    fetchFeaturedBanners() {
        return request.get('/game/featured-banners');
    },
    fetchMonthlyHighlight() {
        return request.get('/game/monthly-highlight');
    },
    fetchRecentNews(params) {
        return request.get('/game/news', { params });
    },
    fetchPopularGames() {
        return request.get('/game/popular');
    },
    fetchUpcomingGames() {
        return request.get('/game/upcoming');
    },
    fetchRecentGames() {
        return request.get('/game/recent');
    },
    fetchGameDetail(id) {
        return request.get(`/game/${id}`);
    },
    fetchGameNews(id) {
        return request.get(`/game/${id}/news`);
    },
    fetchGamePatchMods(id) {
        return request.get(`/game/${id}/patch-mods`);
    },
    fetchGamePatchModList(params) {
        // 已在上面用静态数据实现，这个保留只是为了兼容旧代码
        return this.fetchPatchModList(params);
    },
    fetchGamePatchModsByGame(id) {
        return request.get(`/game/${id}/patch-mods`);
    }
};

export default gameApi;
