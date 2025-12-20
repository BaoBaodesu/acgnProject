import { createRouter, createWebHistory } from "vue-router";
import { isAdminRole, isTokenValid } from "@/js/auth";
import { ElMessage } from "element-plus";

// 页面组件
import LoginRegister from "@/views/LoginRegister.vue";
import AdminLogin from "@/views/AdminLogin.vue";

const routes = [
    {
        path: "/",
        // // 根据当前是否已登录，动态重定向
        // redirect: () => {
        //     if (!isTokenValid()) return "/login";
        //     return isAdminRole() ? "/admin" : "/home";
        // },
        // 暂时关闭登录校验后，默认跳转到首页
        redirect: () => "/home",
        meta: { requiresAuth: false, breadcrumb: false, hideBreadcrumb: true },
    },
    {
        path: "/login",
        name: "LoginRegister",
        component: LoginRegister,
        meta: { hideNavbar: true, hideFooter: true, requiresAuth: false, breadcrumb: false, hideBreadcrumb: true },
    },
    {
        path: "/admin-login",
        name: "AdminLogin",
        component: AdminLogin,
        meta: { hideNavbar: true, hideFooter: true, requiresAuth: false, breadcrumb: false, hideBreadcrumb: true },
    },
    {
        path: "/home",
        name: "Home",
        component: () => import("@/views/Home.vue"),
        meta: { requiresAuth: true, breadcrumb: "首页", breadcrumbRoot: true, breadcrumbLevel: 1 }, // 受保护
    },
    {
        path: "/home2",
        name: "Home2",
        component: () => import("@/views/Home2.vue"),
        meta: { requiresAuth: true, breadcrumb: "首页2", breadcrumbRoot: true, breadcrumbLevel: 1 },
    },
    {
        path: "/history",
        name: "History",
        component: () => import("@/views/History.vue"),
        meta: { requiresAuth: true, breadcrumb: "历史记录", breadcrumbParent: "Home", breadcrumbLevel: 1 },
        beforeEnter: (to, from, next) => {
            if (isTokenValid()) return next();
            ElMessage.warning("请先登录后再查看观看历史");
            next({ name: "LoginRegister", query: { redirect: to.fullPath } });
        },
    },
    {
        path: "/notify",
        name: "NotifyCenter",
        component: () => import("@/views/notify/NotifyCenter.vue"),
        meta: { requiresAuth: true, breadcrumb: "消息中心", breadcrumbParent: "Home", breadcrumbLevel: 1 },
    },
    {
        path: "/admin",
        name: "Admin",
        component: () => import("@/views/Admin.vue"),
        meta: { hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
    },
    {
        path: "/anime",
        name: "Anime",
        component: () => import("@/views/anime/Anime.vue"),
        meta: { requiresAuth: true, breadcrumb: "番剧", breadcrumbParent: "Home", breadcrumbLevel: 1 }, // 受保护
    },
    {
        path: "/new-anime",
        name: "NewAnime",
        component: () => import("@/views/anime/NewAnime.vue"),
        meta: { requiresAuth: true, breadcrumb: "新番速览", breadcrumbParent: "Anime", breadcrumbLevel: 2 },
    },
    {
        path: "/comic",
        name: "Comic",
        component: () => import("@/views/comic/Comic.vue"),
        meta: { breadcrumb: "漫画", breadcrumbParent: "Home", breadcrumbLevel: 1 },
    },
    {
        path: "/comic-list",
        name: "ComicList",
        component: () => import("@/views/comic/ComicList.vue"),
        alias: ["/comic-new-rank", "/comic-hot-rank"],
        meta: { breadcrumb: "漫画列表", breadcrumbParent: "Comic", breadcrumbLevel: 2 },
    },
    {
        path: "/comic/:id",
        name: "ComicDetail",
        component: () => import("@/views/comic/ComicDetail.vue"),
        props: true,
        meta: { breadcrumb: (route) => route.params?.title || `漫画 ${route.params.id || ""}` || "漫画详情", breadcrumbParent: "Comic", breadcrumbLevel: 2 },
    },
    {
        path: "/game",
        component: () => import("@/views/game/Game.vue"), // 布局：带侧边栏
        meta: { hideNavbar: false, hideFooter: false, hideBreadcrumb: true },
        children: [
            {
                path: "",
                name: "GameHome",
                component: () => import("@/views/game/GameHome.vue"), // 游戏首页内容
                meta: { breadcrumb: "游戏", breadcrumbParent: "Home", breadcrumbLevel: 1 },
            },
            {
                path: "list",
                name: "GameList",
                component: () => import("@/views/game/GameList.vue"),
                meta: { breadcrumb: "全部游戏", breadcrumbParent: "GameHome", breadcrumbLevel: 2 },
            },
            {
                path: "news",
                name: "GameNewsHome",
                component: () => import("@/views/game/GameNewsHome.vue"),
                meta: { breadcrumb: "游戏新闻", breadcrumbParent: "GameHome", breadcrumbLevel: 2 },
            },
            {
                path: "news/:id",
                name: "GameNewsDetail",
                component: () => import("@/views/game/GameNewsDetail.vue"),
                props: true,
                meta: {
                    breadcrumb: (route) =>
                        route.params?.title || `新闻 ${route.params.id || ""}`,
                    breadcrumbParent: "GameNewsHome",
                    breadcrumbLevel: 3,
                },
            },
            {
                path: ":id",
                name: "GameDetail",
                component: () => import("@/views/game/GameDetail.vue"),
                props: true,
                meta: {
                    breadcrumb: (route) =>
                        route.params?.title || `游戏 ${route.params.id || ""}`,
                    breadcrumbParent: "GameHome",
                    breadcrumbLevel: 2,
                },
            },
            {
                path: "platform/:code",
                name: "GamePlatformView",
                component: () => import("@/views/game/GamePlatformView.vue"),
                props: true,
                meta: {
                    breadcrumb: (route) => route.params?.code || "平台",
                    breadcrumbParent: "GameHome",
                    breadcrumbLevel: 2,
                },
            },
            {
                path: "patches",
                name: "GamePatchModHub",
                component: () => import("@/views/game/GamePatchModHub.vue"),
                meta: {
                    breadcrumb: "补丁与Mod",
                    breadcrumbParent: "GameHome",
                    breadcrumbLevel: 2,
                },
            },
            {
                path: "my-library",
                name: "MyGameLibrary",
                component: () => import("@/views/game/MyGameLibrary.vue"),
                meta: {
                    breadcrumb: "我的游戏库",
                    breadcrumbParent: "GameHome",
                    breadcrumbLevel: 2,
                },
            },
        ],
    },
    {
        path: "/novel",
        name: "Novel",
        component: () => import("@/views/novel/Novel.vue"),
        meta: { requiresAuth: true, breadcrumb: "轻小说", breadcrumbParent: "Home", breadcrumbLevel: 1 },
    },
    {
        path: "/novel/all",
        name: "NovelList",
        component: () => import("@/views/novel/NovelList.vue"),
        meta: { requiresAuth: true, breadcrumb: "全部小说", breadcrumbParent: "Novel", breadcrumbLevel: 2 },
    },
    {
        path: "/novel/:id",
        name: "NovelDetail",
        component: () => import("@/views/novel/NovelDetail.vue"),
        props: true,
        meta: {
            requiresAuth: true,
            breadcrumb: (route) => route.params?.title || `小说 ${route.params.id || ""}` || "小说详情",
            breadcrumbParent: "Novel",
            breadcrumbLevel: 2,
        },
    },
    {
        path: "/novel/:id/read",
        name: "NovelReader",
        component: () => import("@/views/novel/NovelReader.vue"),
        props: true,
        meta: { requiresAuth: true, breadcrumb: "阅读", breadcrumbParent: "NovelDetail", breadcrumbLevel: 3, hideNavbar: true, hideFooter: true, },
    },
    {
        path: "/user/:uid",
        name: "UserProfile",
        component: () => import("@/views/UserProfile.vue"),
        props: true,
        meta: { requiresAuth: true, breadcrumb: (route) => `用户 ${route.params.uid}`, breadcrumbParent: "Home", breadcrumbLevel: 2 }, // 受保护
    },
    {
        path: "/user/:uid/edit",
        name: "EditUser",
        component: () => import("@/views/EditUser.vue"),
        meta: { requiresAuth: true, breadcrumb: "编辑资料", breadcrumbParent: "UserProfile", breadcrumbLevel: 3 }, // 受保护
    },
    {
        path: "/vip-center",
        name: "VipCenter",
        component: () => import("@/views/user/VipCenter.vue"),
        meta: { requiresAuth: true, breadcrumb: "会员中心", breadcrumbParent: "Home", breadcrumbLevel: 1 },
    },
    {
        path: "/pay/result",
        name: "PayResult",
        component: () => import("@/views/pay/PayResult.vue"),
        meta: { requiresAuth: false, breadcrumb: "支付结果", breadcrumbParent: "Home", breadcrumbLevel: 2 },
    },
    // 番剧列表
    {
        path: "/anime-list",
        name: "AnimeList",
        component: () => import("@/views/anime/AnimeList.vue"),
        meta: { breadcrumb: "番剧列表", breadcrumbParent: "Anime", breadcrumbLevel: 2 },
    },
    {
        path: "/anime/my-follow",
        name: "MyFollowAnime",
        component: () => import("@/views/anime/MyFollowAnime.vue"),
        meta: { requiresAuth: true, breadcrumb: "我的追番", breadcrumbParent: "Anime", breadcrumbLevel: 2 },
    },

// 番剧详情（受保护可按需加 meta）
    {
        path: "/anime/:id",
        name: "AnimeDetail",
        component: () => import("@/views/anime/AnimeDetail.vue"),
        props: true,
        meta: {
            breadcrumb: (route) =>
                route.params?.title ||
                route.params?.name ||
                route.query?.title ||
                route.query?.name ||
                "番剧详情",
            breadcrumbParent: "Anime",
            breadcrumbLevel: 2,
        },
    },

// 播放页
    {
        path: "/player/:id",
        name: "Player",
        component: () => import("@/views/Player.vue"),
        props: true,
        meta: { breadcrumb: "播放", breadcrumbParent: "AnimeDetail", breadcrumbLevel: 3 },
    },

// 漫画阅读器测试页
    {
        path: "/comic/:id/read",
        name: "ReaderModule",
        component: () => import("@/views/comic/ComicReader.vue"),
        props: true,
        alias: "/comic-reader",
        meta: {
            breadcrumb: "漫画阅读器",
            breadcrumbParent: "Comic",
            breadcrumbLevel: 2,
            requiresAuth: false, // 不需要登录
            hideNavbar: true,
            hideFooter: true,
        },
    },
    {
        path: "/music",
        component: () => import("@/components/music/MusicLayout.vue"),
        meta: { hideNavbar: false, hideFooter: false, hideBreadcrumb: true, requiresAuth: true },
        children: [
            { path: "", redirect: { name: "music-home" } },
            {
                path: "home",
                name: "music-home",
                component: () => import("@/views/music/Music.vue"),
                meta: { breadcrumb: "音乐", breadcrumbParent: "Home", breadcrumbLevel: 1 },
            },
            {
                path: "discover",
                name: "music-discover",
                component: () => import("@/views/music/MusicDiscover.vue"),
                meta: { breadcrumb: "音乐发现", breadcrumbParent: "music-home", breadcrumbLevel: 2 },
            },
            {
                path: "library",
                name: "music-library",
                component: () => import("@/views/music/MusicLibrary.vue"),
                meta: { breadcrumb: "音乐资料库", breadcrumbParent: "music-home", breadcrumbLevel: 2 },
            },
            {
                path: "search",
                name: "music-search",
                component: () => import("@/views/music/MusicSearchResult.vue"),
                meta: { breadcrumb: "音乐搜索", breadcrumbParent: "music-home", breadcrumbLevel: 2 },
            },
            {
                path: "playlist/:id",
                name: "playlist-detail",
                component: () => import("@/views/music/PlaylistDetail.vue"),
                props: true,
                meta: {
                    breadcrumb: (route) => route.params?.title || `歌单 ${route.params.id || ""}` || "歌单详情",
                    breadcrumbParent: "music-home",
                    breadcrumbLevel: 2,
                },
            },
            {
                path: "artist/:id",
                name: "artist-detail",
                component: () => import("@/views/music/ArtistDetail.vue"),
                props: true,
                meta: {
                    breadcrumb: (route) => route.params?.title || `艺人 ${route.params.id || ""}` || "艺人详情",
                    breadcrumbParent: "music-home",
                    breadcrumbLevel: 2,
                },
            },
            {
                path: "album/:id",
                name: "album-detail",
                component: () => import("@/views/music/PlaylistDetail.vue"),
                props: true,
                meta: {
                    breadcrumb: (route) => route.params?.title || `专辑 ${route.params.id || ""}` || "专辑详情",
                    breadcrumbParent: "music-home",
                    breadcrumbLevel: 2,
                },
            },
        ],
    },
];

const router = createRouter({
    history: createWebHistory(),
    routes,
});

// 全局路由守卫：仅对 requiresAuth 的页面拦截
router.beforeEach((to, from, next) => {
    // const authed = isTokenValid();
    //
    // // 已登录时，防止再进登录页
    // if (authed && (to.name === "LoginRegister" || to.name === "AdminLogin")) {
    //     return next({ path: isAdminRole() ? "/admin" : "/home" });
    // }
    //
    // // 需要登录的页面
    // if (to.meta?.requiresAuth) {
    //     if (authed) return next();
    //     // 未登录，跳转登录并带回跳地址
    //     if (from.name) ElMessage.warning("请先登录");
    //     return next({ name: "LoginRegister", query: { redirect: to.fullPath } });
    // }
    //
    // // 其他页面放行
    // 路由守卫临时关闭，所有页面直接放行
    next();
});

const BREADCRUMB_CACHE_KEY = "__acgn_breadcrumb_referrer__";

const loadReferrerMap = () => {
    if (typeof window === "undefined") return {};
    const raw = window.sessionStorage.getItem(BREADCRUMB_CACHE_KEY);
    if (!raw) return {};
    try {
        const parsed = JSON.parse(raw);
        return typeof parsed === "object" && parsed !== null ? parsed : {};
    } catch (err) {
        console.warn("Failed to parse breadcrumb cache", err);
        return {};
    }
};

const saveReferrerMap = (map) => {
    if (typeof window === "undefined") return;
    window.sessionStorage.setItem(BREADCRUMB_CACHE_KEY, JSON.stringify(map));
};

router.afterEach((to, from) => {
    if (typeof window === "undefined") return;
    if (!to.name || !from.name) return;
    const referrerMap = loadReferrerMap();
    referrerMap[to.name] = {
        name: from.name,
        path: from.fullPath,
        label: typeof from.meta?.breadcrumb === "function"
            ? from.meta.breadcrumb(from)
            : from.meta?.breadcrumb || from.meta?.title || from.name,
    };
    saveReferrerMap(referrerMap);
});

export default router;
