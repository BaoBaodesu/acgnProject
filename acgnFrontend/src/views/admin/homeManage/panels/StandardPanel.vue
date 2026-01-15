<template>
  <div>
    <el-form label-width="120px">
      <el-form-item label="启用">
        <el-switch v-model="config.enabled" />
      </el-form-item>
      <el-form-item label="模式">
        <el-select v-model="config.mode" style="width: 200px">
          <el-option label="手动" value="manual" />
          <el-option label="自动" value="auto" />
          <el-option label="混合" value="mix" />
        </el-select>
      </el-form-item>
    </el-form>

    <div class="section">
      <div class="section-title">
        <span>内容项</span>
        <el-button type="primary" size="small" @click="openPicker">选择内容</el-button>
      </div>
      <el-table :data="config.items" style="width: 100%">
        <el-table-column label="#" type="index" width="50" />
        <el-table-column label="封面" width="100">
          <template #default="scope">
            <el-image
              v-if="scope.row.coverOverride"
              :src="scope.row.coverOverride"
              fit="cover"
              style="width: 70px; height: 70px; border-radius: 6px;"
            />
            <span v-else class="text-muted">未设置</span>
          </template>
        </el-table-column>
        <el-table-column label="标题" min-width="180">
          <template #default="scope">
            <el-input v-model="scope.row.titleOverride" placeholder="标题覆盖" />
          </template>
        </el-table-column>
        <el-table-column v-if="showSummary" label="文案" min-width="160">
          <template #default="scope">
            <el-input v-model="scope.row.summaryOverride" placeholder="轮播文案" />
          </template>
        </el-table-column>
        <el-table-column label="跳转链接" min-width="200">
          <template #default="scope">
            <el-input v-model="scope.row.linkOverride" placeholder="路由/外链" />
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

    <div v-if="config.mode !== 'manual'" class="section">
      <div class="section-title">自动规则</div>
      <el-form label-width="120px">
        <el-form-item label="内容类型">
          <el-checkbox-group v-model="config.rule.contentTypes">
            <el-checkbox v-for="option in contentTypeOptions" :key="option.value" :label="option.value">{{ option.label }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="补位数量">
          <el-input-number v-model="config.rule.size" :min="1" />
        </el-form-item>
        <el-form-item label="排序规则">
          <el-select v-model="config.rule.orderBy" style="width: 200px">
            <el-option label="更新时间" value="updateTime" />
            <el-option label="播放量" value="viewCount" />
            <el-option label="收藏数" value="collectCount" />
          </el-select>
        </el-form-item>
      </el-form>
    </div>

    <content-picker-dialog ref="pickerRef" :content-types="pickerTypes" @confirm="handlePickerConfirm" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useHomeManageConfig } from '../useHomeManageConfig'
import ContentPickerDialog from '@/components/admin/homeManage/ContentPickerDialog.vue'

const props = defineProps({
  configKey: {
    type: String,
    required: true
  },
  defaultConfig: {
    type: Object,
    required: true
  },
  pickerTypes: {
    type: Array,
    default: () => ['all', 1, 3, 4, 5, 6, 2]
  },
  maxItems: {
    type: Number,
    default: 0
  },
  showSummary: {
    type: Boolean,
    default: false
  }
})

const contentTypeOptions = [
  { label: '番剧', value: 1 },
  { label: '视频', value: 2 },
  { label: '漫画', value: 3 },
  { label: '小说', value: 4 },
  { label: '游戏', value: 5 },
  { label: '音乐', value: 6 }
]

const pickerRef = ref(null)

const { config, loadConfig, persistConfig, resetConfig } = useHomeManageConfig(props.configKey, props.defaultConfig)

const openPicker = () => {
  pickerRef.value?.open()
}

const handlePickerConfirm = (payload) => {
  if (props.maxItems > 0 && config.items.length >= props.maxItems) {
    ElMessage.warning(`最多选择 ${props.maxItems} 项`) 
    return
  }
  config.items.push({
    refType: payload.type === 'album' ? 'album' : 'content',
    refId: payload.id,
    titleOverride: payload.title || '',
    coverOverride: payload.coverUrl || '',
    linkOverride: '',
    summaryOverride: ''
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

const preview = () => {
  ElMessage.info('预览功能待接入前台展示')
}

onMounted(() => {
  loadConfig()
})

defineExpose({
  save: persistConfig,
  reload: loadConfig,
  reset: resetConfig,
  preview,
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

.text-muted {
  color: #aaa;
}
</style>
