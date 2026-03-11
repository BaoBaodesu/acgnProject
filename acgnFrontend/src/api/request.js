import axios from "axios";
import { authHeader, isTokenValid, clearAuth } from '@/js/auth';
import router from '@/router';
import { ElMessage } from 'element-plus';
import { useUserStore } from '@/js/user';
import { getActivePinia } from 'pinia';

const API_BASE = import.meta.env?.VITE_API_BASE_URL || ""

const normalizeBaseUrl = (url) => {
    if (!url) return ""
    // 允许 http/https 全路径，也允许以 / 开头的相对路径
    const trimmed = url.replace(/\/$/, "")
    if (/^https?:\/\//i.test(trimmed)) {
        return trimmed
    }
    return trimmed.startsWith("/") ? trimmed : `/${trimmed}`
}

const BASE = normalizeBaseUrl(API_BASE)
const request = axios.create({
    baseURL: BASE || "/",
    timeout: 15000,
    withCredentials: true
});

// 请求拦截器
const clearSession = () => {
    clearAuth();
    if (getActivePinia()) {
        const userStore = useUserStore();
        userStore.clear();
    }
};


request.interceptors.request.use(config => {
    const header = authHeader();
    const adminToken = localStorage.getItem('adminToken');
    const currentPath = (typeof router?.currentRoute?.value?.path === 'string')
        ? router.currentRoute.value.path
        : (typeof window !== 'undefined' ? window.location?.pathname || '' : '');
    const isAdminRoute = typeof currentPath === 'string' && currentPath.startsWith('/admin');
    const isAdminRequest = typeof config.url === 'string' && config.url.startsWith('/admin/');
    // 管理端请求优先使用 adminToken，避免被普通用户 token 覆盖
    if (adminToken && (isAdminRequest || isAdminRoute)) {
        config.headers = {
            ...(config.headers || {}),
            Authorization: `Bearer ${adminToken}`,
        };
        return config;
    }
    if (header.Authorization && !isAdminRequest) {
        config.headers = {
            ...(config.headers || {}),
            ...header,
        };

        if (!isTokenValid()) {
            clearSession();
            // // 立刻跳转登录，带上当前路由作为回跳
            //     router.replace({ name: 'LoginRegister', query: { redirect: router.currentRoute.value.fullPath } });
            // // 中断这次请求，避免继续发到服务端
            //     return Promise.reject(new axios.Cancel('Token expired'));

            // 路由守卫关闭后，提示后终止本次请求即可
            return Promise.reject(new axios.Cancel('Token expired'));
        }
    }

    return config
})

// 响应拦截器
request.interceptors.response.use(
    (resp) => {
        // 后端格式 { code, message, data }
        const body = resp?.data ?? resp
        if (body && body.code === 401) {
            const rawUrl = resp?.config?.url || '';
            const pathPart = String(rawUrl).replace(/^\/+/, '').split('?')[0];
            const isOptionalMusic = (pathPart === 'music' || pathPart.startsWith('music/')) &&
                (pathPart === 'music' || pathPart.startsWith('music/recommend/personalized') || pathPart.startsWith('music/library') || pathPart.startsWith('music/discover'));
            if (isOptionalMusic) {
                return Promise.reject(new Error(body.message || 'Unauthorized'));
            }
            ElMessage.error(body.message || '登录已过期，请重新登录');
            clearSession();
            router.replace({ name: 'LoginRegister', query: { redirect: router.currentRoute.value.fullPath } });
        }
        return body;
    },
    (error) => {
        const status = error?.response?.status;
        const url = error?.config?.url || '';
        const method = (error?.config?.method || '').toLowerCase();
        const backendMessage = error?.response?.data?.message;

        // 对于「我的」类可选模块（未登录时允许正常浏览页面，只是没有个性化数据），不强制跳登录
        const isOptionalUserEndpoint =
            status === 401 &&
            typeof url === 'string' &&
            (url.startsWith('/novel/my/')
                || url.startsWith('/anime/my/')
                || url.startsWith('/comic/my/'));

        // 番剧 / 漫画详情页上的互动状态（like/follow 等概览）在未登录时是可选信息：
        // 未登录只需让请求失败即可，不能全局跳转到登录页
        const isOptionalInteractionEndpoint =
            status === 401 &&
            method === 'get' &&
            typeof url === 'string' &&
            (
                /\/anime\/\d+\/interaction$/.test(url.replace(/^\/backend/, '')) ||
                /\/comic\/\d+\/interaction$/.test(url.replace(/^\/backend/, '')) ||
                /\/game\/\d+\/interaction$/.test(url.replace(/^\/backend/, ''))
            );

        // 音乐主页、专属推荐、新发现、曲库等：未登录或 Token 无效时仍可展示页面（冷启动/空数据），不强制跳登录
        const pathPart = (typeof url === 'string' ? url : '').replace(/^\/+/, '').split('?')[0];
        const isOptionalMusicEndpoint =
            status === 401 &&
            method === 'get' &&
            (pathPart === 'music' || pathPart.startsWith('music/')) &&
            (pathPart === 'music' || pathPart.startsWith('music/recommend/personalized') || pathPart.startsWith('music/library') || pathPart.startsWith('music/discover'));

        if (isOptionalUserEndpoint || isOptionalInteractionEndpoint || isOptionalMusicEndpoint) {
            // 交给调用方自行处理 401（通常视为未登录用户，无个性化数据）
            return Promise.reject(error);
        }

        if (status === 401) {
            ElMessage.error('登录已过期，请重新登录');
            clearSession();
            router.replace({ name: 'LoginRegister', query: { redirect: router.currentRoute.value.fullPath } });
        }
        if (backendMessage) {
            return Promise.reject(new Error(backendMessage));
        }
        return Promise.reject(error);
    }
);

export const BASE_URL = "http://localhost:8080"

export default request;
