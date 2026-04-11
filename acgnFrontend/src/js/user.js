// src/stores/user.js
import { defineStore } from "pinia"
import request from "@/api/request.js"

export const useUserStore = defineStore("user", {
    state: () => ({
        user: null,           // { uid, nickname, avatar, ... }
    }),
    getters: {
        isLoggedIn: (s) => !!s.user?.uid,
        avatarUrl: (s) => s.user?.avatar || "",
        nickname: (s) => s.user?.nickname || "",
        isAdminOrSuper: (s) => {
            const role = s.user?.role
            return role === 1 || role === 2
        },
    },
    actions: {
        // 从后端拉取，常用于登录后或手动刷新
        async fetchByUid(uid) {
            if (!uid) return
            const res = await request.get(`/user/${uid}`, { authMode: 'none' })
            if (res.code === 200) {
                this.user = res.data
            }
            return res
        },
        // 直接覆盖到仓库（表单更新成功后用）
        setUser(payload) {
            this.user = { ...(this.user || {}), ...payload }
        },
        // 仅更新头像（可选）
        updateAvatar(url) {
            if (!this.user) this.user = {}
            this.user.avatar = url
        },
        // 退出登录时清空
        clear() {
            this.user = null
        }
    }
})
