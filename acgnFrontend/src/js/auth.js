import { getActivePinia } from 'pinia';
import { useAdminStore } from '@/stores/admin';

const KEY_TOKEN = 'token';
const KEY_EXPIRES_AT = 'token_expires_at';
const KEY_UID = 'uid';
const KEY_ROLE = 'role';
const KEY_REFRESH_TOKEN = 'refresh_token';
const KEY_REFRESH_EXPIRES_AT = 'refresh_token_expires_at';

const CLOCK_SKEW_MS = 5000;

function decodeExpFromJWT(token) {
  try {
    if (!token || token.split('.').length < 2) return 0;
    const payloadPart = token.split('.')[1]
      .replace(/-/g, '+')
      .replace(/_/g, '/');
    const padded = payloadPart.padEnd(payloadPart.length + (4 - payloadPart.length % 4) % 4, '=');
    const payload = JSON.parse(decodeURIComponent(escape(atob(padded))));
    if (payload?.exp) {
      return Number(payload.exp) * 1000;
    }
  } catch (err) {
    console.warn('Failed to decode JWT exp:', err);
  }
  return 0;
}

function normalizeExpiry(expiry) {
  if (expiry == null || expiry === '') return 0;
  const n = Number(expiry);
  return Number.isFinite(n) ? n : 0;
}

function resolveAccessExpiry({ accessToken, accessExpiresAt, expiresAt }) {
  return normalizeExpiry(accessExpiresAt ?? expiresAt) || decodeExpFromJWT(accessToken);
}

function resolveRefreshExpiry({ refreshToken, refreshExpiresAt }) {
  return normalizeExpiry(refreshExpiresAt) || decodeExpFromJWT(refreshToken);
}

export function saveAuth(payload = {}) {
  const accessToken = payload.accessToken || payload.token || '';
  const refreshToken = payload.refreshToken || '';
  const accessExp = resolveAccessExpiry({
    accessToken,
    accessExpiresAt: payload.accessExpiresAt,
    expiresAt: payload.expiresAt,
  });
  const refreshExp = resolveRefreshExpiry({
    refreshToken,
    refreshExpiresAt: payload.refreshExpiresAt,
  });

  if (accessToken) {
    localStorage.setItem(KEY_TOKEN, accessToken);
  } else {
    localStorage.removeItem(KEY_TOKEN);
    localStorage.removeItem(KEY_EXPIRES_AT);
  }
  if (accessExp > 0) {
    localStorage.setItem(KEY_EXPIRES_AT, String(accessExp));
  } else if (accessToken) {
    localStorage.removeItem(KEY_EXPIRES_AT);
  }

  if (refreshToken) {
    localStorage.setItem(KEY_REFRESH_TOKEN, refreshToken);
  } else {
    localStorage.removeItem(KEY_REFRESH_TOKEN);
    localStorage.removeItem(KEY_REFRESH_EXPIRES_AT);
  }
  if (refreshExp > 0) {
    localStorage.setItem(KEY_REFRESH_EXPIRES_AT, String(refreshExp));
  } else if (refreshToken) {
    localStorage.removeItem(KEY_REFRESH_EXPIRES_AT);
  }

  const user = payload.user || {};
  if (user.uid != null) localStorage.setItem(KEY_UID, String(user.uid));
  if (user.role != null) localStorage.setItem(KEY_ROLE, String(user.role));
}

export function clearAuth(options = {}) {
  const keepAdmin = options.keepAdmin === true;

  localStorage.removeItem(KEY_TOKEN);
  localStorage.removeItem(KEY_EXPIRES_AT);
  localStorage.removeItem(KEY_UID);
  localStorage.removeItem(KEY_ROLE);
  localStorage.removeItem(KEY_REFRESH_TOKEN);
  localStorage.removeItem(KEY_REFRESH_EXPIRES_AT);

  if (!keepAdmin) {
    localStorage.removeItem('adminToken');
    try {
      if (getActivePinia()) {
        useAdminStore().clearToken();
      }
    } catch (_) {
      // ignore pinia-not-ready case
    }
  }
}

export function getToken() {
  return localStorage.getItem(KEY_TOKEN) || '';
}

export function getAccessToken() {
  return getToken();
}

export function getRefreshToken() {
  return localStorage.getItem(KEY_REFRESH_TOKEN) || '';
}

export function getExpiresAt() {
  return normalizeExpiry(localStorage.getItem(KEY_EXPIRES_AT));
}

export function getAccessExpiresAt() {
  return getExpiresAt();
}

export function getRefreshExpiresAt() {
  return normalizeExpiry(localStorage.getItem(KEY_REFRESH_EXPIRES_AT));
}

export function getRole() {
  const value = localStorage.getItem(KEY_ROLE);
  if (value == null || value === '') return null;
  const num = Number(value);
  return Number.isNaN(num) ? null : num;
}

export function isAdminRole(role) {
  const normalized = role != null ? Number(role) : getRole();
  return normalized === 1 || normalized === 2;
}

export function isAccessTokenValid() {
  const token = getToken();
  if (!token) return false;

  let exp = getExpiresAt();
  if (!exp) {
    exp = decodeExpFromJWT(token);
    if (exp) {
      localStorage.setItem(KEY_EXPIRES_AT, String(exp));
    }
  }
  return exp > Date.now() + CLOCK_SKEW_MS;
}

export function isRefreshTokenValid() {
  const token = getRefreshToken();
  if (!token) return false;

  let exp = getRefreshExpiresAt();
  if (!exp) {
    exp = decodeExpFromJWT(token);
    if (exp) {
      localStorage.setItem(KEY_REFRESH_EXPIRES_AT, String(exp));
    }
  }
  return exp > Date.now() + CLOCK_SKEW_MS;
}

export function isSessionValid() {
  return isAccessTokenValid() || isRefreshTokenValid();
}

// Backward-compatible alias used by many views/stores.
export function isTokenValid() {
  return isSessionValid();
}

export function authHeader() {
  const token = getAccessToken();
  return token ? { Authorization: `Bearer ${token}` } : {};
}

let logoutTimer = null;

export function scheduleAutoLogout(onExpire) {
  if (logoutTimer) {
    clearTimeout(logoutTimer);
    logoutTimer = null;
  }

  const now = Date.now();
  const accessExp = getAccessExpiresAt();
  const refreshExp = getRefreshExpiresAt();
  const target = Math.max(accessExp, refreshExp);

  if (target <= now) {
    if (typeof onExpire === 'function') {
      onExpire();
    }
    return;
  }

  logoutTimer = setTimeout(() => {
    clearAuth();
    if (typeof onExpire === 'function') {
      onExpire();
    }
  }, target - now);
}
