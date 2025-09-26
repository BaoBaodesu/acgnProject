import axios from "axios";

const request = axios.create({
    baseURL: "/api",
    withCredentials: true
});

// 请求拦截器
request.interceptors.request.use(config => {
    const token = localStorage.getItem("token")
    if (token) {
        config.headers["Authorization"] = `Bearer ${token}`
    }
    return config
})

// 响应拦截器
request.interceptors.response.use(
    response => response.data,
    error => {
        console.error("请求错误：", error);
        return Promise.reject(error);
    }
);

export const BASE_URL = "http://localhost:8080"

export default request;
