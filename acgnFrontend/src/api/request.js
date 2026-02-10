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
    const currentPath = router?.currentRoute?.value?.path;
    const isAdminRoute = typeof currentPath === 'string' && currentPath.startsWith('/admin');
    const isAdminRequest = typeof config.url === 'string' && config.url.startsWith('/admin/');
    if (adminToken && (isAdminRequest || isAdminRoute)) {
        config.headers = {
            ...(config.headers || {}),
            Authorization: `Bearer ${adminToken}`,
        };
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
        if (body && typeof body.code !== 'undefined' && body.code !== 200) {
            if (body.code === 401) {
                ElMessage.error(body.message || '登录已过期，请重新登录');
                clearSession();
                router.replace({ name: 'LoginRegister', query: { redirect: router.currentRoute.value.fullPath } });
            }
            const error = new Error(body.message || '请求失败')
            error.bizCode = body.code
            error.data = body
            return Promise.reject(error)
        }
        return body;
    },
    (error) => {
        const status = error?.response?.status;
        if (status === 401) {
            ElMessage.error('登录已过期，请重新登录');
            clearSession();
            router.replace({ name: 'LoginRegister', query: { redirect: router.currentRoute.value.fullPath } });
        }
        return Promise.reject(error);
    }
);

export const BASE_URL = "http://localhost:8080"

export default request;
