<template>
  <div class="admin-card-page home-section-manage">
    <el-card class="admin-card-panel" shadow="hover">
      <div class="card-header">
        <h3 class="card-title">{{ title }}</h3>
        <div class="card-actions">
          <el-button type="primary" :loading="saving" @click="saveConfig">保存</el-button>
          <el-button @click="restoreDefault">恢复默认</el-button>
          <el-button @click="resetConfig">重置</el-button>
          <el-button type="success" @click="openPreview">预览</el-button>
        </div>
      </div>

      <el-form :model="form" label-width="110px" class="section-form" v-loading="loading">
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="启用">
              <el-switch v-model="form.enable" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="模式">
              <el-select v-model="form.mode" placeholder="请选择">
                <el-option label="手动" value="manual" />
                <el-option label="自动" value="auto" />
                <el-option label="混合" value="mix" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="展示数量">
              <el-input-number v-model="form.limit" :min="1" :max="50" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="开始时间">
              <el-date-picker
                v-model="form.startAt"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="不限制"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="结束时间">
              <el-date-picker
                v-model="form.endAt"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="不限制"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">内容选择</el-divider>

        <div v-if="showManual" class="manual-section">
          <div class="manual-header">
            <span class="section-label">已选列表</span>
            <el-button type="primary" plain @click="pickerVisible = true">从现有内容选择</el-button>
          </div>
          <div class="manual-hint">拖拽排序，点击删除移除内容。</div>
          <div v-if="!form.manualItems.length" class="empty">暂无已选内容</div>
          <div v-else ref="sortableRef" class="manual-list">
            <div
              v-for="(item, idx) in form.manualItems"
              :key="`${item.type}-${item.id}-${idx}`"
              class="manual-item"
            >
              <div class="drag-handle">☰</div>
              <el-image
                v-if="item.cover"
                :src="item.cover"
                fit="cover"
                class="manual-cover"
              />
              <div class="manual-meta">
                <div class="manual-title">{{ item.title || `内容 #${item.id}` }}</div>
                <div class="manual-tags">
                  <el-tag size="small" type="info">{{ typeLabels[item.type] || item.type }}</el-tag>
                  <span class="manual-id">ID: {{ item.id }}</span>
                </div>
              </div>
              <el-button type="danger" link @click="removeManual(idx)">删除</el-button>
            </div>
          </div>
        </div>

        <div v-if="showAuto" class="auto-section">
          <el-divider content-position="left">自动规则</el-divider>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="排序字段">
                <el-select v-model="form.autoQuery.sortKey" placeholder="选择排序字段">
                  <el-option label="更新时间" value="updatedAt" />
                  <el-option label="热度" value="hotScore" />
                  <el-option label="浏览量" value="viewCount" />
                  <el-option label="收藏量" value="favoriteCount" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="时间窗口(天)">
                <el-input-number v-model="form.autoQuery.windowDays" :min="1" :max="365" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="状态筛选">
                <el-select v-model="form.autoQuery.filters.status" placeholder="全部">
                  <el-option label="全部" :value="null" />
                  <el-option label="上架" :value="1" />
                  <el-option label="下架" :value="0" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="分类">
                <el-input v-model="form.autoQuery.filters.category" placeholder="分类/专区" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="标签">
                <el-input v-model="form.autoQuery.filters.tag" placeholder="标签关键词" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </el-form>
    </el-card>

    <ContentPickerDialog v-model="pickerVisible" @confirm="handlePickerConfirm" />

    <el-dialog v-model="previewVisible" title="首页预览数据" width="720px" destroy-on-close>
      <pre class="preview-json">{{ previewText }}</pre>
      <template #footer>
        <el-button @click="previewVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from "vue";
import { ElMessage } from "element-plus";
import Sortable from "sortablejs";
import ContentPickerDialog from "@/components/admin/ContentPickerDialog.vue";
import { fetchHomeConfig, saveHomeConfig, previewHomeConfig } from "@/api/admin/homeConfig.js";
import "@/assets/styles/admin-card.css";

const props = defineProps({
  title: {
    type: String,
    required: true,
  },
  configKey: {
    type: String,
    required: true,
  },
});

const defaultConfig = () => ({
  enable: true,
  mode: "manual",
  limit: 6,
  startAt: "",
  endAt: "",
  manualItems: [],
  autoQuery: {
    sortKey: "updatedAt",
    windowDays: 7,
    filters: {
      status: null,
      category: "",
      tag: "",
    },
  },
});

const loading = ref(false);
const saving = ref(false);
const pickerVisible = ref(false);
const previewVisible = ref(false);
const previewText = ref("");
const sortableRef = ref(null);
let sortableInstance = null;

const form = reactive(defaultConfig());
const originConfig = ref(null);

const typeLabels = {
  anime: "动画",
  comic: "漫画",
  novel: "小说",
  game: "游戏",
  album: "音乐专辑",
  music: "音乐",
  news: "资讯",
};

const showManual = computed(() => ["manual", "mix"].includes(form.mode));
const showAuto = computed(() => ["auto", "mix"].includes(form.mode));

const loadConfig = async () => {
  loading.value = true;
  try {
    const res = await fetchHomeConfig(props.configKey);
    const data = res?.data ?? res;
    const normalized = normalizeConfig(data);
    applyConfig(normalized);
    originConfig.value = JSON.parse(JSON.stringify(normalized));
  } catch (error) {
    console.error("加载配置失败", error);
    ElMessage.error("加载配置失败");
    const fallback = defaultConfig();
    applyConfig(fallback);
    originConfig.value = JSON.parse(JSON.stringify(fallback));
  } finally {
    loading.value = false;
  }
};

const normalizeConfig = (config) => {
  const base = defaultConfig();
  const payload = config && typeof config === "object" ? config : {};
  return {
    ...base,
    ...payload,
    manualItems: Array.isArray(payload.manualItems) ? payload.manualItems : [],
    autoQuery: {
      ...base.autoQuery,
      ...(payload.autoQuery || {}),
      filters: {
        ...base.autoQuery.filters,
        ...((payload.autoQuery || {}).filters || {}),
      },
    },
  };
};

const applyConfig = (config) => {
  Object.assign(form, config);
};

const resetConfig = () => {
  if (originConfig.value) {
    applyConfig(JSON.parse(JSON.stringify(originConfig.value)));
  }
};

const restoreDefault = () => {
  const fallback = defaultConfig();
  applyConfig(fallback);
};

const handlePickerConfirm = (items) => {
  if (!Array.isArray(items) || !items.length) return;
  const existed = new Set(form.manualItems.map((item) => `${item.type}-${item.id}`));
  items.forEach((item) => {
    const key = `${item.type}-${item.id}`;
    if (existed.has(key)) return;
    existed.add(key);
    form.manualItems.push({
      type: item.type,
      id: item.id,
      title: item.title || "",
      cover: item.cover || "",
    });
  });
};

const removeManual = (index) => {
  form.manualItems.splice(index, 1);
};

const saveConfig = async () => {
  saving.value = true;
  try {
    const payload = {
      ...form,
      manualItems: form.manualItems.map((item) => ({
        type: item.type,
        id: item.id,
        title: item.title || "",
        cover: item.cover || "",
      })),
    };
    await saveHomeConfig(props.configKey, payload);
    ElMessage.success("保存成功");
    originConfig.value = JSON.parse(JSON.stringify(payload));
  } catch (error) {
    console.error("保存失败", error);
    ElMessage.error("保存失败，请稍后重试");
  } finally {
    saving.value = false;
  }
};

const openPreview = async () => {
  try {
    const res = await previewHomeConfig();
    const data = res?.data ?? res;
    previewText.value = JSON.stringify(data, null, 2);
    previewVisible.value = true;
  } catch (error) {
    console.error("预览加载失败", error);
    ElMessage.error("预览加载失败");
  }
};

const initSortable = () => {
  nextTick(() => {
    if (!sortableRef.value) return;
    if (sortableInstance) {
      sortableInstance.destroy();
      sortableInstance = null;
    }
    sortableInstance = Sortable.create(sortableRef.value, {
      animation: 150,
      handle: ".drag-handle",
      onEnd: (evt) => {
        const { oldIndex, newIndex } = evt;
        if (oldIndex === newIndex || oldIndex == null || newIndex == null) return;
        const list = form.manualItems;
        const moved = list.splice(oldIndex, 1)[0];
        list.splice(newIndex, 0, moved);
      },
    });
  });
};

watch(
  () => form.manualItems.length,
  () => initSortable(),
);

watch(
  () => form.mode,
  () => initSortable(),
);

onMounted(() => {
  loadConfig();
  initSortable();
});

onBeforeUnmount(() => {
  if (sortableInstance) {
    sortableInstance.destroy();
    sortableInstance = null;
  }
});
</script>

<style scoped>
.home-section-manage .card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.card-actions {
  display: flex;
  gap: 8px;
}

.section-form {
  margin-top: 12px;
}

.manual-section {
  margin-top: 8px;
}

.manual-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.manual-hint {
  font-size: 12px;
  color: #909399;
  margin-bottom: 12px;
}

.manual-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.manual-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fafafa;
}

.drag-handle {
  cursor: grab;
  font-size: 16px;
  color: #909399;
}

.manual-cover {
  width: 72px;
  height: 54px;
  border-radius: 6px;
}

.manual-meta {
  flex: 1;
  min-width: 0;
}

.manual-title {
  font-weight: 600;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.manual-tags {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #909399;
}

.manual-id {
  color: #909399;
}

.empty {
  color: #c0c4cc;
  padding: 20px 0;
  text-align: center;
}

.preview-json {
  background: #0f172a;
  color: #e2e8f0;
  padding: 16px;
  border-radius: 8px;
  max-height: 480px;
  overflow: auto;
}
</style>
