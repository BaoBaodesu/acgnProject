// src/js/auth.js
import { getActivePinia } from 'pinia';
import { useAdminStore } from '@/stores/admin';

const KEY_TOKEN = 'token';
const KEY_EXPIRES_AT = 'token_expires_at';
const KEY_UID = 'uid';
const KEY_ROLE = 'role';

// 解析 JWT 的 exp（秒）-> 毫秒时间戳
function decodeExpFromJWT(token) {
    try {
        const payload = JSON.parse(
            decodeURIComponent(escape(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))))
        );
        if (payload?.exp) return payload.exp * 1000;
    } catch (e) {
        console.warn('JWT 解析失败:', e);
    }
    return 0;
}

export function saveAuth({ token, expiresAt, user }) {
    if (token) {
        localStorage.setItem(KEY_TOKEN, token);
        // 后端没给 expiresAt 就从 token 解
        const exp = expiresAt ?? decodeExpFromJWT(token);
        if (exp) localStorage.setItem(KEY_EXPIRES_AT, String(exp));
    }
    if (user?.uid != null) localStorage.setItem(KEY_UID, String(user.uid));
    if (user?.role != null) localStorage.setItem(KEY_ROLE, String(user.role));
}

export function clearAuth() {
    localStorage.removeItem(KEY_TOKEN);
    localStorage.removeItem(KEY_EXPIRES_AT);
    localStorage.removeItem(KEY_UID);
    localStorage.removeItem(KEY_ROLE);
    localStorage.removeItem('adminToken');
    try {
        if (getActivePinia()) {
            useAdminStore().clearToken();
        }
    } catch (_) {
        // Pinia 链路未就绪时仅清理本地存储
    }
}

export function getToken() {
    return localStorage.getItem(KEY_TOKEN) || '';
}

export function getExpiresAt() {
    const v = localStorage.getItem(KEY_EXPIRES_AT);
    return v ? Number(v) : 0;
}

export function getRole() {
    const v = localStorage.getItem(KEY_ROLE);
    if (v == null || v === '') return null;
    const num = Number(v);
    return Number.isNaN(num) ? null : num;
}

export function isAdminRole(role) {
    const normalized = role != null ? Number(role) : getRole();
    return normalized === 1 || normalized === 2;
}


export function isTokenValid() {
    const t = getToken();
    let exp = getExpiresAt();
    // 兜底：万一本地没存过期时间，再从 token 解一次
    if (t && !exp) {
        exp = decodeExpFromJWT(t);
        if (exp) localStorage.setItem(KEY_EXPIRES_AT, String(exp));
    }
    return Boolean(t) && exp > Date.now();
}

export function authHeader() {
    const t = getToken();
    return t ? { Authorization: `Bearer ${t}` } : {};
}

let logoutTimer = null;
export function scheduleAutoLogout(onExpire) {
    if (logoutTimer) clearTimeout(logoutTimer);
    const exp = getExpiresAt();
    const ms = Math.max(0, exp - Date.now());
    if (ms > 0) {
        logoutTimer = setTimeout(() => {
            clearAuth();
            if (typeof onExpire === 'function') onExpire();
        }, ms);
    }
}
