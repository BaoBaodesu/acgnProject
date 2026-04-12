<script setup>
import { computed } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useBreadcrumbTitlesStore } from "@/stores/breadcrumbTitles";

const route = useRoute();
const router = useRouter();

const BREADCRUMB_CACHE_KEY = "__acgn_breadcrumb_referrer__";

const getRouteRecordByName = (name) => {
  if (!name) return null;
  return router.getRoutes().find((record) => record.name === name) || null;
};

/** 将默认子路由规范为布局路由，避免面包屑出现重复「番剧/漫画」且链接错误 */
const normalizeToLayoutRecord = (record) => {
  if (!record?.name) return record;
  if (record.name === "AnimeHome") return getRouteRecordByName("Anime") || record;
  if (record.name === "ComicHome") return getRouteRecordByName("Comic") || record;
  return record;
};

/** 解析 location 为 path 字符串，用于按路径去重 */
const resolveToPath = (location) => {
  if (!location) return "";
  try {
    const resolved = router.resolve(location);
    return resolved?.path ?? "";
  } catch {
    return "";
  }
};

const getRouteRecordByPath = (path) => {
  if (!path) return null;
  return router.getRoutes().find((record) => record.path === path) || null;
};

const getRootRecord = (currentRecord) => {
  if (currentRecord?.meta?.breadcrumbRoot && currentRecord.meta.breadcrumb !== false) {
    return currentRecord;
  }
  const explicitRootName = currentRecord?.meta?.breadcrumbRoot;
  if (explicitRootName && explicitRootName !== true) {
    return getRouteRecordByName(explicitRootName);
  }
  return router.getRoutes().find((record) => record.meta?.breadcrumbRoot) || null;
};

const safeJsonParse = (value) => {
  if (typeof value !== "string") return null;
  try {
    return JSON.parse(value);
  } catch (error) {
    console.warn("Failed to parse breadcrumb JSON", error);
    return null;
  }
};

const loadReferrerInfo = (name) => {
  if (typeof window === "undefined" || !name) return null;
  const raw = window.sessionStorage.getItem(BREADCRUMB_CACHE_KEY);
  if (!raw) return null;
  const cache = safeJsonParse(raw);
  if (!cache || typeof cache !== "object") return null;
  const info = cache[name];
  if (!info || typeof info !== "object") return null;
  return info;
};

const normalizeQueryValue = (value) => {
  if (Array.isArray(value)) {
    return value[value.length - 1];
  }
  return value ?? null;
};

const parseFromQuery = (currentRoute) => {
  const query = currentRoute.query || {};
  const fromName = normalizeQueryValue(query.fromName || query.referrerName);
  const fromPath = normalizeQueryValue(query.fromPath || query.referrerPath);
  const fromLabel = normalizeQueryValue(query.fromTitle || query.fromLabel);
  if (fromName || fromPath) {
    return {
      name: fromName || undefined,
      path: fromPath || undefined,
      label: fromLabel || undefined,
    };
  }

  let raw = normalizeQueryValue(query.from || query.referrer);
  if (raw == null) return null;

  if (typeof raw === "object") {
    return raw;
  }

  let text = String(raw);
  if (!text) return null;

  if (text.startsWith("%7B") && text.endsWith("%7D")) {
    text = decodeURIComponent(text);
  }

  if ((text.startsWith("{") && text.endsWith("}")) || (text.startsWith("[") && text.endsWith("]"))) {
    const parsed = safeJsonParse(text);
    if (parsed) return parsed;
  }

  if (text.startsWith("/")) {
    return { path: text };
  }

  return { name: text };
};

const breadcrumbTitles = useBreadcrumbTitlesStore();

const resolveLabel = (record, activeRoute, fallbackLabel) => {
  if (!record) return fallbackLabel || "";
  const id = activeRoute?.params?.id;
  if (record.name === "AnimeDetail" && id) {
    const title = breadcrumbTitles.getAnimeTitle(id);
    if (title) return title;
  }
  if (record.name === "NovelDetail" && id) {
    const title = breadcrumbTitles.getNovelTitle(id);
    if (title) return title;
  }
  if (record.name === "ComicDetail" && id) {
    const title = breadcrumbTitles.getComicTitle(id);
    if (title) return title;
  }
  if (record.name === "GameDetail" && id) {
    const title = breadcrumbTitles.getGameTitle(id);
    if (title) return title;
  }
  if (record.name === "GameNewsDetail" && id) {
    const title = breadcrumbTitles.getGameNewsTitle(id);
    if (title) return title;
  }
  const metaValue = record.meta?.breadcrumb;
  if (metaValue === false) return false;
  if (typeof metaValue === "function") {
    // 展示 referrer 链时 activeRoute 是当前页（如 Player），不能用其 params 去跑「个人空间」等其它路由的函数型 breadcrumb，否则会出「用户 undefined」。有缓存 label 时优先用。
    if (record.name !== activeRoute?.name && fallbackLabel) {
      return String(fallbackLabel);
    }
    try {
      const result = metaValue(activeRoute);
      if (result != null) return String(result);
    } catch (error) {
      console.warn("Failed to resolve breadcrumb function", error);
    }
  }
  if (typeof metaValue === "string" && metaValue.trim()) {
    return metaValue;
  }
  if (typeof record.meta?.title === "string" && record.meta.title.trim()) {
    return record.meta.title;
  }
  if (fallbackLabel) return fallbackLabel;
  if (typeof record.name === "string") {
    return record.name;
  }
  return record.path;
};

const extractParamKeys = (path) => {
  if (!path) return [];
  return path
    .split("/")
    .filter((segment) => segment.startsWith(":"))
    .map((segment) => segment.replace(/^:/, ""));
};

const resolveRouteLocation = (record, activeRoute, fallbackPath) => {
  if (!record) return fallbackPath || null;
  if (fallbackPath) return fallbackPath;
  if (record.name) {
    const keys = extractParamKeys(record.path);
    if (keys.length === 0) return { name: record.name };
    const params = {};
    keys.forEach((key) => {
      if (activeRoute.params?.[key] != null) {
        params[key] = activeRoute.params[key];
      }
    });
    return { name: record.name, params };
  }
  return record.path;
};

const resolveRefRecord = (refInfo) => {
  if (!refInfo) return null;
  if (refInfo.name) {
    const byName = getRouteRecordByName(refInfo.name);
    if (byName) return byName;
  }
  if (refInfo.path) {
    const resolved = router.resolve(refInfo.path);
    if (resolved.matched.length) {
      return resolved.matched[resolved.matched.length - 1];
    }
    return getRouteRecordByPath(refInfo.path);
  }
  return null;
};

const collectAncestry = (startRecord, activeRoute, overrides = {}) => {
  if (!startRecord) return [];
  const chain = [];
  const visited = new Set();
  let current = startRecord;
  let nextLabel = overrides.label;
  let nextLocation = overrides.location;

  while (current) {
    const key = current.name || current.path;
    if (key && visited.has(key)) break;
    if (key) visited.add(key);

    const label = resolveLabel(current, activeRoute, nextLabel);
    nextLabel = undefined;
    if (label !== false) {
      const to = resolveRouteLocation(current, activeRoute, nextLocation);
      const recordKey = current.name || current.path || null;
      chain.unshift({ label, to, recordKey });
    }
    nextLocation = undefined;

    const parentName = current.meta?.breadcrumbParent;
    if (!parentName) break;
    const parentRecord = getRouteRecordByName(parentName);
    if (!parentRecord) break;
    current = parentRecord;
  }

  return chain;
};

const breadcrumbs = computed(() => {
  const currentName = route.name;
  const currentRecord = currentName ? getRouteRecordByName(currentName) : null;
  if (!currentRecord) return [];

  if (route.meta?.hideBreadcrumb || currentRecord.meta?.hideBreadcrumb || currentRecord.meta?.breadcrumb === false) {
    return [];
  }

  const levelValueRaw = currentRecord.meta?.breadcrumbLevel;
  const levelValue = Number(levelValueRaw);
  if (Number.isFinite(levelValue) && levelValue <= 1) {
    return [];
  }

  const queryRef = parseFromQuery(route);
  const cachedRef = loadReferrerInfo(currentName);
  const refInfo = queryRef || cachedRef || null;

  const ancestors = [];
  const seenPaths = new Set();
  const pushChain = (chain) => {
    chain.forEach((item) => {
      const path = resolveToPath(item.to);
      if (path && seenPaths.has(path)) return;
      if (path) seenPaths.add(path);
      ancestors.push(item);
    });
  };

  if (refInfo) {
    let refRecord = resolveRefRecord(refInfo);
    if (refRecord && refRecord !== currentRecord) {
      refRecord = normalizeToLayoutRecord(refRecord);
      pushChain(
        collectAncestry(refRecord, route, {
          label: refInfo.label,
          location: refInfo.path,
        })
      );
    } else {
      const fallbackLabel =
        refInfo.label ||
        (refInfo.name ? String(refInfo.name) : null) ||
        (refInfo.path ? String(refInfo.path) : null);
      if (fallbackLabel) {
        pushChain([{ label: fallbackLabel, to: refInfo.path || null }]);
      }
    }
  }

  const parentName = currentRecord.meta?.breadcrumbParent;
  if (parentName) {
    const parentRecord = getRouteRecordByName(parentName);
    if (parentRecord && parentRecord !== currentRecord) {
      pushChain(collectAncestry(parentRecord, route));
    }
  }

  if (!ancestors.length) {
    const rootRecord = getRootRecord(currentRecord);
    if (rootRecord && rootRecord !== currentRecord) {
      pushChain(collectAncestry(rootRecord, route));
    }
  }

  const currentLabel = resolveLabel(currentRecord, route);
  if (currentLabel === false) {
    return ancestors.map(({ recordKey, ...rest }) => rest);
  }

  return [
    ...ancestors.map(({ recordKey, ...rest }) => rest),
    { label: currentLabel, to: null },
  ];
});
</script>

<template>
  <nav v-if="breadcrumbs.length" class="breadcrumb-wrapper" aria-label="Breadcrumb">
    <el-breadcrumb separator="/">
      <el-breadcrumb-item v-for="(item, index) in breadcrumbs" :key="index">
        <router-link v-if="item.to && index !== breadcrumbs.length - 1" :to="item.to" class="breadcrumb-link">
          {{ item.label }}
        </router-link>
        <span v-else class="breadcrumb-current">{{ item.label }}</span>
      </el-breadcrumb-item>
    </el-breadcrumb>
  </nav>
</template>

<style scoped>
.breadcrumb-wrapper {
  padding: 12px 24px 0;
  background-color: transparent;
}

.breadcrumb-link {
  color: #409eff;
}

.breadcrumb-link:hover {
  color: #66b1ff;
}

.breadcrumb-current {
  color: #606266;
  font-weight: 600;
}

@media (max-width: 768px) {
  .breadcrumb-wrapper {
    padding: 10px 16px 0;
  }
}
</style>
