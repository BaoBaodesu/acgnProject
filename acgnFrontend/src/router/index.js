import { createRouter, createWebHistory } from "vue-router";
import { isAdminRole, isTokenValid } from "@/js/auth";
import { ElMessage } from "element-plus";

// 页面组件
import LoginRegister from "@/views/LoginRegister.vue";
import AdminLogin from "@/views/AdminLogin.vue";

const routes = [
    {
        path: "/",
        // 根据当前是否已登录，动态重定向
        redirect: () => {
            if (!isTokenValid()) return "/login";
            return isAdminRole() ? "/admin" : "/home";
        },
        meta: { requiresAuth: false },
    },
    {
        path: "/login",
        name: "LoginRegister",
        component: LoginRegister,
        meta: { hideNavbar: true, hideFooter: true, requiresAuth: false },
    },
    {
        path: "/admin-login",
        name: "AdminLogin",
        component: AdminLogin,
        meta: { hideNavbar: true, hideFooter: true, requiresAuth: false },
    },
    {
        path: "/home",
        name: "Home",
        component: () => import("@/views/Home.vue"),
        meta: { requiresAuth: true }, // 受保护
    },
    {
        path: "/admin",
        name: "Admin",
        component: () => import("@/views/Admin.vue"),
        meta: { hideNavbar: true, hideFooter: true, requiresAuth: true },
    },
    {
        path: "/anime",
        name: "Anime",
        component: () => import("@/views/Anime.vue"),
        meta: { requiresAuth: true }, // 受保护
    },
    {
        path: "/comic",
        name: "Comic",
        component: () => import("@/views/Comic.vue"), // 你可以先建个占位页面
    },
    {
        path: "/game",
        name: "Game",
        component: () => import("@/views/Game.vue"),
    },
    {
        path: "/user/:uid",
        name: "UserProfile",
        component: () => import("@/views/UserProfile.vue"),
        props: true,
        meta: { requiresAuth: true }, // 受保护
    },
    {
        path: "/user/:uid/edit",
        name: "EditUser",
        component: () => import("@/views/EditUser.vue"),
        meta: { requiresAuth: true }, // 受保护
    },
    // 番剧列表
    {
        path: "/anime-list",
        name: "AnimeList",
        component: () => import("@/views/AnimeList.vue"),
    },

// 番剧详情（受保护可按需加 meta）
    {
        path: "/anime/:id",
        name: "AnimeDetail",
        component: () => import("@/views/AnimeDetail.vue"),
        props: true,
    },

// 播放页
    {
        path: "/player/:id",
        name: "Player",
        component: () => import("@/views/Player.vue"),
        props: true,
    }

];

const router = createRouter({
    history: createWebHistory(),
    routes,
});

// 全局路由守卫：仅对 requiresAuth 的页面拦截
router.beforeEach((to, from, next) => {
    const authed = isTokenValid();

    // 已登录时，防止再进登录页
    if (authed && (to.name === "LoginRegister" || to.name === "AdminLogin")) {
        return next({ path: isAdminRole() ? "/admin" : "/home" });
    }

    // 需要登录的页面
    if (to.meta?.requiresAuth) {
        if (authed) return next();
        // 未登录，跳转登录并带回跳地址
        if (from.name) ElMessage.warning("请先登录");
        return next({ name: "LoginRegister", query: { redirect: to.fullPath } });
    }

    // 其他页面放行
    next();
});

export default router;
