import request from "@/api/request.js";

export const HOME_SECTION_KEYS = [
    "home:carousel",
    "home:today_album",
    "home:fortune",
    "home:today_recommend",
    "home:latest",
    "home:hot_anime",
    "home:hot_comic",
    "home:hot_novel",
    "home:game_center",
    "home:latest_news",
    "home:ranking",
];

export function fetchHomeConfig(key) {
    if (!key) {
        return Promise.reject(new Error("缺少配置 key"));
    }
    return request.get(`/admin/home/config/${encodeURIComponent(key)}`);
}

export function fetchAllHomeConfigs() {
    return request.get("/admin/home/config");
}

export function saveHomeConfig(key, config) {
    if (!key) {
        return Promise.reject(new Error("缺少配置 key"));
    }
    return request.put(`/admin/home/config/${encodeURIComponent(key)}`, config || {});
}

export function previewHomeConfig() {
    return request.post("/admin/home/preview");
}
