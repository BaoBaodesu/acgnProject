<template>
  <div>
    <el-form label-width="120px">
      <el-form-item label="启用">
        <el-switch v-model="config.enabled" />
      </el-form-item>
      <el-form-item label="模式">
        <el-select v-model="config.mode" style="width: 200px">
          <el-option label="自动" value="auto" />
          <el-option label="混合" value="mix" />
          <el-option label="手动" value="manual" />
        </el-select>
      </el-form-item>
    </el-form>

    <div v-if="config.mode !== 'auto'" class="section">
      <div class="section-title">
        <span>置顶内容</span>
        <el-button size="small" type="primary" @click="openPicker">选择内容</el-button>
      </div>
      <el-table :data="config.items" style="width: 100%">
        <el-table-column type="index" width="60" />
        <el-table-column label="封面" width="100">
          <template #default="scope">
            <el-image
              v-if="scope.row.coverOverride"
              :src="scope.row.coverOverride"
              fit="cover"
              style="width: 70px; height: 70px; border-radius: 6px;"
            />
          </template>
        </el-table-column>
        <el-table-column label="标题" min-width="180">
          <template #default="scope">
            <el-input v-model="scope.row.titleOverride" placeholder="标题覆盖" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160">
          <template #default="scope">
            <el-button text type="primary" @click="moveItem(scope.$index, -1)" :disabled="scope.$index === 0">上移</el-button>
            <el-button text type="primary" @click="moveItem(scope.$index, 1)" :disabled="scope.$index === config.items.length - 1">下移</el-button>
            <el-button text type="danger" @click="removeItem(scope.$index)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="section">
      <div class="section-title">榜单规则</div>
      <el-form label-width="120px">
        <el-form-item label="统计口径">
          <el-select v-model="config.rule.metric" style="width: 200px">
            <el-option label="播放量" value="viewCount" />
            <el-option label="收藏数" value="collectCount" />
            <el-option label="点赞数" value="likeCount" />
          </el-select>
        </el-form-item>
        <el-form-item label="榜单范围">
          <el-checkbox-group v-model="config.rule.contentTypes">
            <el-checkbox v-for="option in contentTypeOptions" :key="option.value" :label="option.value">{{ option.label }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="数量">
          <el-input-number v-model="config.rule.size" :min="1" />
        </el-form-item>
      </el-form>
    </div>

    <content-picker-dialog ref="pickerRef" :content-types="pickerTypes" @confirm="handlePickerConfirm" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useHomeManageConfig } from '../useHomeManageConfig'
import ContentPickerDialog from '@/components/admin/homeManage/ContentPickerDialog.vue'

const pickerRef = ref(null)

const contentTypeOptions = [
  { label: '番剧', value: 1 },
  { label: '视频', value: 2 },
  { label: '漫画', value: 3 },
  { label: '小说', value: 4 },
  { label: '游戏', value: 5 },
  { label: '音乐', value: 6 }
]

const pickerTypes = ['all', 1, 2, 3, 4, 5, 6]

const defaultConfig = {
  enabled: true,
  mode: 'auto',
  items: [],
  rule: {
    contentTypes: [],
    metric: 'viewCount',
    size: 10
  }
}

const { config, loadConfig, persistConfig, resetConfig } = useHomeManageConfig('home.ranking', defaultConfig)

const openPicker = () => {
  pickerRef.value?.open()
}

const handlePickerConfirm = (payload) => {
  config.items.push({
    refType: 'content',
    refId: payload.id,
    titleOverride: payload.title || '',
    coverOverride: payload.coverUrl || '',
    linkOverride: ''
  })
}

const removeItem = (index) => {
  config.items.splice(index, 1)
}

const moveItem = (index, offset) => {
  const next = index + offset
  if (next < 0 || next >= config.items.length) return
  const item = config.items.splice(index, 1)[0]
  config.items.splice(next, 0, item)
}

const preview = () => {}

onMounted(() => {
  loadConfig()
})

defineExpose({
  save: persistConfig,
  reload: loadConfig,
  reset: resetConfig,
  preview
})
</script>

<style scoped>
.section {
  margin-top: 20px;
}

.section-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-weight: 600;
  margin-bottom: 12px;
}
</style>
