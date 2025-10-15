import axios from "axios";
import { authHeader, isTokenValid, clearAuth } from '@/js/auth';
import router from '@/router';
import { ElMessage } from 'element-plus';


const request = axios.create({
    baseURL: "/api",
    timeout: 15000,
    withCredentials: true
});

// 请求拦截器
request.interceptors.request.use(config => {
    // const token = localStorage.getItem("token")
    // if (token) {
    //     config.headers["Authorization"] = `Bearer ${token}`
    // }

    if(isTokenValid()){
        config.header = {
            ...(config.header || {}),
            ...authHeader(),
        }
    }

    return config
})

// 响应拦截器
request.interceptors.response.use(

    (resp) => {
        // 你的后端格式 { code, message, data }
        if (resp?.data?.code === 401) {
            ElMessage.error(resp.data.message || '登录已过期，请重新登录');
            clearAuth();
            router.replace({ name: 'LoginRegister', query: { redirect: router.currentRoute.value.fullPath } });
        }
        return resp.data ?? resp;
    },
    (error) => {
        const status = error?.response?.status;
        if (status === 401) {
            ElMessage.error('登录已过期，请重新登录');
            clearAuth();
            router.replace({ name: 'LoginRegister', query: { redirect: router.currentRoute.value.fullPath } });
        }
        return Promise.reject(error);
    }
);

export const BASE_URL = "http://localhost:8080"

export default request;
