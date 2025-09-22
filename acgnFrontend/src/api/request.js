import axios from "axios";

const request = axios.create({
    baseURL: "/api",
    withCredentials: true
});

// 请求拦截器
request.interceptors.request.use(config => {
    // 如果有 token，可以加上
    // config.headers['Authorization'] = localStorage.getItem('token') || '';
    return config;
});

// 响应拦截器
request.interceptors.response.use(
    response => response.data,
    error => {
        console.error("请求错误：", error);
        return Promise.reject(error);
    }
);

export default request;
