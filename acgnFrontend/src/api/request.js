import axios from 'axios';
import {
  authHeader,
  clearAuth,
  getRefreshToken,
  isRefreshTokenValid,
  saveAuth,
} from '@/js/auth';
import router from '@/router';
import { ElMessage } from 'element-plus';
import { useUserStore } from '@/js/user';
import { getActivePinia } from 'pinia';

const API_BASE = import.meta.env?.VITE_API_BASE_URL || '';

const AUTH_MODE = {
  REQUIRED: 'required',
  OPTIONAL: 'optional',
  NONE: 'none',
};

const normalizeBaseUrl = (url) => {
  if (!url) return '';
  const trimmed = url.replace(/\/$/, '');
  if (/^https?:\/\//i.test(trimmed)) {
    return trimmed;
  }
  return trimmed.startsWith('/') ? trimmed : `/${trimmed}`;
};

const normalizePath = (url) => {
  if (!url || typeof url !== 'string') return '';
  return url.replace(/^https?:\/\/[^/]+/i, '').replace(/^\/+/, '').split('?')[0];
};

const isOptionalEndpointByConvention = (url, method) => {
  const pathPart = normalizePath(url);
  const lowerMethod = String(method || '').toLowerCase();

  const isOptionalUserEndpoint =
    pathPart.startsWith('novel/my/') ||
    pathPart.startsWith('anime/my/') ||
    pathPart.startsWith('comic/my/');

  const isOptionalInteractionEndpoint =
    lowerMethod === 'get' &&
    (/^anime\/\d+\/interaction$/.test(pathPart) ||
      /^comic\/\d+\/interaction$/.test(pathPart) ||
      /^game\/\d+\/interaction$/.test(pathPart));

  const isOptionalMusicEndpoint =
    lowerMethod === 'get' &&
    (pathPart === 'music' ||
      pathPart.startsWith('music/recommend/personalized') ||
      pathPart.startsWith('music/library') ||
      pathPart.startsWith('music/discover'));

  return isOptionalUserEndpoint || isOptionalInteractionEndpoint || isOptionalMusicEndpoint;
};

const resolveAuthMode = (config) => {
  const mode = config?.authMode;
  if (mode === AUTH_MODE.REQUIRED || mode === AUTH_MODE.OPTIONAL || mode === AUTH_MODE.NONE) {
    return mode;
  }
  if (isOptionalEndpointByConvention(config?.url, config?.method)) {
    return AUTH_MODE.OPTIONAL;
  }
  return AUTH_MODE.REQUIRED;
};

const shouldRetrySimpleGet = (error, config) => {
  const method = String(config?.method || 'get').toLowerCase();
  if (method !== 'get' || config?._simpleRetry || config?.skipSimpleRetry) {
    return false;
  }

  const status = error?.response?.status;
  if (status === 401) {
    return false;
  }
  if (typeof status === 'number') {
    return status >= 500;
  }

  const code = error?.code;
  return code === 'ECONNABORTED' || code === 'ERR_NETWORK' || code === 'ETIMEDOUT' || !status;
};

const BASE = normalizeBaseUrl(API_BASE);

const request = axios.create({
  baseURL: BASE || '/',
  timeout: 15000,
  withCredentials: true,
});

const refreshClient = axios.create({
  baseURL: BASE || '/',
  timeout: 15000,
  withCredentials: true,
});

const clearSession = ({ keepAdmin = false } = {}) => {
  clearAuth({ keepAdmin });
  if (getActivePinia()) {
    const userStore = useUserStore();
    userStore.clear();
  }
};

const isAdminRequest = (url = '') => typeof url === 'string' && normalizePath(url).startsWith('admin/');

const isAdminRoute = () => {
  const currentPath = typeof router?.currentRoute?.value?.path === 'string'
    ? router.currentRoute.value.path
    : (typeof window !== 'undefined' ? window.location?.pathname || '' : '');
  return typeof currentPath === 'string' && currentPath.startsWith('/admin');
};

let refreshPromise = null;

const refreshAccessToken = async () => {
  const refreshToken = getRefreshToken();
  if (!refreshToken || !isRefreshTokenValid()) {
    throw new Error('NO_REFRESH_TOKEN');
  }

  if (!refreshPromise) {
    refreshPromise = refreshClient
      .post('/user/refresh', { refreshToken })
      .then((resp) => {
        const body = resp?.data ?? resp;
        if (!body || body.code !== 200 || !body.data) {
          throw new Error(body?.message || 'Refresh failed');
        }
        saveAuth(body.data);
        return body.data;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }

  return refreshPromise;
};

request.interceptors.request.use((config) => {
  const adminToken = localStorage.getItem('adminToken');
  const mode = resolveAuthMode(config);
  config.authMode = mode;

  if (adminToken && isAdminRequest(config.url)) {
    config.headers = {
      ...(config.headers || {}),
      Authorization: `Bearer ${adminToken}`,
    };
    return config;
  }

  if (mode === AUTH_MODE.NONE || isAdminRequest(config.url)) {
    return config;
  }

  const header = authHeader();
  if (header.Authorization) {
    config.headers = {
      ...(config.headers || {}),
      ...header,
    };
  }

  return config;
});

request.interceptors.response.use(
  (resp) => {
    const body = resp?.data ?? resp;
    if (body && body.code === 401) {
      const error = new Error(body.message || 'Unauthorized');
      error.response = { status: 401, data: body };
      error.config = resp?.config || {};
      return Promise.reject(error);
    }
    return body;
  },
  async (error) => {
    const status = error?.response?.status;
    const config = error?.config || {};
    const url = config?.url || '';
    const mode = resolveAuthMode(config);
    const backendMessage = error?.response?.data?.message;

    if (shouldRetrySimpleGet(error, config)) {
      config._simpleRetry = true;
      return request(config);
    }

    if (status === 401 && !isAdminRequest(url)) {
      const canRefresh = mode !== AUTH_MODE.NONE;

      const shouldTryRefresh =
        !config._retry &&
        !config.skipAuthRefresh &&
        canRefresh &&
        isRefreshTokenValid();

      if (shouldTryRefresh) {
        try {
          await refreshAccessToken();
          config._retry = true;
          config.headers = {
            ...(config.headers || {}),
            ...authHeader(),
          };
          return request(config);
        } catch (_) {
          // fall through to mode-based handling below
        }
      }

      if (mode === AUTH_MODE.REQUIRED) {
        ElMessage.error(backendMessage || '登录已失效，请重新登录');
        clearSession({ keepAdmin: isAdminRoute() });
        if (router.currentRoute.value.name !== 'LoginRegister') {
          router.replace({
            name: 'LoginRegister',
            query: { redirect: router.currentRoute.value.fullPath },
          });
        }
      }

      return Promise.reject(error);
    }

    if (status === 401 && isAdminRequest(url)) {
      return Promise.reject(error);
    }

    if (backendMessage) {
      return Promise.reject(new Error(backendMessage));
    }

    return Promise.reject(error);
  }
);

export const BASE_URL = 'http://localhost:8080';

export default request;
