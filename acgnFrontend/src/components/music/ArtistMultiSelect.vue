<template>
  <div class="artist-multi-select">
    <div class="selected-artists">
      <el-tag
        v-for="artist in selectedArtists"
        :key="artist.id"
        closable
        @close="removeArtist(artist.id)"
        class="mr-2 mb-2"
      >
        {{ artist.name }}
      </el-tag>
      <el-button size="small" @click="openDialog">选择艺人</el-button>
    </div>

    <el-dialog
      v-model="dialogVisible"
      title="选择艺人"
      width="680px"
      destroy-on-close
    >
      <div class="search-bar">
        <el-input
          v-model="keyword"
          placeholder="搜索艺人名称"
          clearable
          @keyup.enter="searchArtists"
        />
        <el-button type="primary" @click="searchArtists" class="ml-2">搜索</el-button>
      </div>

      <div class="artist-list" v-loading="loading">
        <el-checkbox-group
          v-model="tempSelectedIds"
          :max="max"
          @change="handleGroupChange"
        >
          <div
            v-for="artist in artistList"
            :key="artist.id"
            class="artist-item"
          >
            <el-checkbox :label="artist.id">
              <div class="flex items-center">
                <img
                  v-if="artist.avatarUrl"
                  :src="toAbsoluteUrl(artist.avatarUrl)"
                  class="w-10 h-10 rounded-full mr-3"
                  alt=""
                />
                <div>
                  <div class="font-medium">{{ artist.name }}</div>
                  <div class="text-xs text-gray-500">{{ artist.description }}</div>
                </div>
              </div>
            </el-checkbox>
          </div>
        </el-checkbox-group>

        <div v-if="!loading && artistList.length === 0" class="empty">
          暂无匹配艺人
        </div>
      </div>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmSelect">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, ref, watch } from 'vue';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import { searchArtists as searchArtistsApi } from '@/api/adminMusicApi';

const props = defineProps({
  modelValue: { type: Array, default: () => [] },
  max: { type: Number, default: 5 },
  initialArtists: { type: Array, default: () => [] }
});

const emit = defineEmits(['update:modelValue', 'change']);

const dialogVisible = ref(false);
const keyword = ref('');
const artistList = ref([]);
const loading = ref(false);
const tempSelectedIds = ref([]);
const selectionOrder = ref([]);
const selectedArtists = ref([]);

const selectedIds = computed({
  get: () => props.modelValue || [],
  set: (val) => emit('update:modelValue', val)
});

watch(
  () => props.initialArtists,
  (artists) => {
    selectedArtists.value = (artists || []).filter(item => item && item.id != null);
  },
  { immediate: true }
);

watch(
  () => props.modelValue,
  (newIds) => {
    if (!newIds || newIds.length === 0) {
      selectedArtists.value = [];
      return;
    }
    selectedArtists.value = selectedArtists.value.filter(a => newIds.includes(a.id));
  }
);

function collectBoundIds() {
  const fromModel = selectedIds.value || [];
  const fromInitial = (props.initialArtists || []).map(a => a.id).filter(id => id != null && id !== '');
  const combined = [...fromModel];
  fromInitial.forEach(id => {
    const same = combined.some(x => x === id || String(x) === String(id));
    if (!same) combined.push(id);
  });
  return combined;
}

const openDialog = async () => {
  const ids = collectBoundIds();
  tempSelectedIds.value = ids.length ? [...ids] : [];
  selectionOrder.value = ids.length ? [...ids] : [];
  dialogVisible.value = true;
  await searchArtists();
  if (ids.length && artistList.value.length) {
    const list = artistList.value;
    const useListId = (id) => {
      const a = list.find(x => x.id === id || String(x.id) === String(id));
      return a != null ? a.id : id;
    };
    const normalized = ids
      .map(useListId)
      .filter((id, idx, arr) => arr.findIndex(x => x === id || String(x) === String(id)) === idx);
    await nextTick();
    tempSelectedIds.value = normalized.length ? [...normalized] : [];
    selectionOrder.value = normalized.length ? [...normalized] : [];
  }
};

const searchArtists = async () => {
  loading.value = true;
  try {
    const { items } = await searchArtistsApi(keyword.value);
    artistList.value = (items || []).map(item => ({
      id: item.id,
      name: item.name,
      avatarUrl: item.avatarUrl,
      description: item.description
    }));
  } catch (e) {
    artistList.value = [];
  } finally {
    loading.value = false;
  }
};

const handleGroupChange = (value) => {
  const newIds = Array.isArray(value) ? [...value] : [];
  const prevOrder = selectionOrder.value.slice();

  // 新勾选的放到末尾，保持第一次点击的顺序
  newIds.forEach((id) => {
    const exists = prevOrder.some(x => x === id || String(x) === String(id));
    if (!exists) {
      prevOrder.push(id);
    }
  });

  // 已取消勾选的从顺序里移除
  const filteredOrder = prevOrder.filter(id =>
    newIds.some(x => x === id || String(x) === String(id))
  );

  selectionOrder.value = filteredOrder;
  tempSelectedIds.value = [...filteredOrder];
};

const confirmSelect = () => {
  const ids = tempSelectedIds.value || [];
  const selected = ids
    .map(id => artistList.value.find(a => a.id === id || String(a.id) === String(id)))
    .filter(Boolean);
  selectedArtists.value = selected;
  selectedIds.value = ids;
  emit('change', selected);
  dialogVisible.value = false;
};

const removeArtist = (id) => {
  selectedArtists.value = selectedArtists.value.filter(a => a.id !== id);
  selectedIds.value = selectedIds.value.filter(i => i !== id);
  emit('change', selectedArtists.value);
};
</script>

<style scoped>
.selected-artists { display: flex; flex-wrap: wrap; align-items: center; min-height: 32px; }
.search-bar { display: flex; margin-bottom: 16px; }
.artist-list { max-height: 400px; overflow-y: auto; }
.artist-item { padding: 12px; border-bottom: 1px solid #eee; }
.artist-item:hover { background: #f5f5f5; }
.empty { padding: 40px; text-align: center; color: #999; }
</style>
