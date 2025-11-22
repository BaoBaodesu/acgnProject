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
        path: "/admin",
        name: "Admin",
        component: () => import("@/views/Admin.vue"),
        meta: { hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
    },
    {
        path: "/anime",
        name: "Anime",
        component: () => import("@/views/Anime.vue"),
        meta: { requiresAuth: true, breadcrumb: "番剧", breadcrumbParent: "Home", breadcrumbLevel: 1 }, // 受保护
    },
    {
        path: "/new-anime",
        name: "NewAnime",
        component: () => import("@/views/NewAnime.vue"),
        meta: { requiresAuth: true, breadcrumb: "新番速览", breadcrumbParent: "Anime", breadcrumbLevel: 2 },
    },
    {
        path: "/comic",
        name: "Comic",
        component: () => import("@/views/Comic.vue"), // 你可以先建个占位页面
        meta: { breadcrumb: "漫画", breadcrumbParent: "Home", breadcrumbLevel: 1 },
    },
    {
        path: "/game",
        name: "Game",
        component: () => import("@/views/Game.vue"),
        meta: { breadcrumb: "游戏", breadcrumbParent: "Home", breadcrumbLevel: 1 },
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
    // 番剧列表
    {
        path: "/anime-list",
        name: "AnimeList",
        component: () => import("@/views/AnimeList.vue"),
        meta: { breadcrumb: "番剧列表", breadcrumbParent: "Anime", breadcrumbLevel: 2 },
    },

// 番剧详情（受保护可按需加 meta）
    {
        path: "/anime/:id",
        name: "AnimeDetail",
        component: () => import("@/views/AnimeDetail.vue"),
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
        path: "/comic-reader",
        name: "ComicReader",
        component: () => import("@/views/ComicReader.vue"),
        meta: {
            breadcrumb: "漫画阅读器",
            breadcrumbParent: "Comic",
            breadcrumbLevel: 2,
            requiresAuth: false, // 不需要登录
            hideNavbar: true,
            hideFooter: true,
        },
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
