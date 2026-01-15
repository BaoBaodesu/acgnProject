<template>
  <div>
    <el-form label-width="120px">
      <el-form-item label="启用">
        <el-switch v-model="config.enabled" />
      </el-form-item>
    </el-form>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="热门发售" name="hot">
        <game-section-editor
          :section="config.hot"
          :picker-types="[5]"
          @open-picker="openPicker('hot')"
          @remove="removeItem('hot', $event)"
          @move="moveItem('hot', $event)"
        />
      </el-tab-pane>
      <el-tab-pane label="即将发售" name="upcoming">
        <game-section-editor
          :section="config.upcoming"
          :picker-types="[5]"
          @open-picker="openPicker('upcoming')"
          @remove="removeItem('upcoming', $event)"
          @move="moveItem('upcoming', $event)"
        />
      </el-tab-pane>
    </el-tabs>

    <content-picker-dialog ref="pickerRef" :content-types="[5]" @confirm="handlePickerConfirm" />
  </div>
</template>

<script setup>
import { defineComponent, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useHomeManageConfig } from '../useHomeManageConfig'
import ContentPickerDialog from '@/components/admin/homeManage/ContentPickerDialog.vue'

const GameSectionEditor = defineComponent({
  name: 'GameSectionEditor',
  props: {
    section: {
      type: Object,
      required: true
    },
    pickerTypes: {
      type: Array,
      default: () => [5]
    }
  },
  emits: ['open-picker', 'remove', 'move'],
  template: `
    <div>
      <el-form label-width="120px">
        <el-form-item label="模式">
          <el-select v-model="section.mode" style="width: 200px">
            <el-option label="手动" value="manual" />
            <el-option label="自动" value="auto" />
            <el-option label="混合" value="mix" />
          </el-select>
        </el-form-item>
      </el-form>
      <div class="section">
        <div class="section-title">
          <span>内容项</span>
          <el-button size="small" type="primary" @click="$emit('open-picker')">选择内容</el-button>
        </div>
        <el-table :data="section.items" style="width: 100%">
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
          <el-table-column label="标题" min-width="160">
            <template #default="scope">
              <el-input v-model="scope.row.titleOverride" placeholder="标题覆盖" />
            </template>
          </el-table-column>
          <el-table-column label="跳转链接" min-width="200">
            <template #default="scope">
              <el-input v-model="scope.row.linkOverride" placeholder="路由/外链" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160">
            <template #default="scope">
              <el-button text type="primary" @click="$emit('move', { index: scope.$index, offset: -1 })" :disabled="scope.$index === 0">上移</el-button>
              <el-button text type="primary" @click="$emit('move', { index: scope.$index, offset: 1 })" :disabled="scope.$index === section.items.length - 1">下移</el-button>
              <el-button text type="danger" @click="$emit('remove', scope.$index)">移除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div v-if="section.mode !== 'manual'" class="section">
        <div class="section-title">自动规则</div>
        <el-form label-width="120px">
          <el-form-item label="补位数量">
            <el-input-number v-model="section.rule.size" :min="1" />
          </el-form-item>
          <el-form-item label="排序规则">
            <el-select v-model="section.rule.orderBy" style="width: 200px">
              <el-option label="更新时间" value="updateTime" />
              <el-option label="播放量" value="viewCount" />
              <el-option label="收藏数" value="collectCount" />
            </el-select>
          </el-form-item>
        </el-form>
      </div>
    </div>
  `
})

const activeTab = ref('hot')
const pickerRef = ref(null)
const pendingTarget = ref('hot')

const defaultConfig = {
  enabled: true,
  hot: {
    mode: 'mix',
    items: [],
    rule: {
      contentTypes: [5],
      size: 6,
      orderBy: 'viewCount'
    }
  },
  upcoming: {
    mode: 'mix',
    items: [],
    rule: {
      contentTypes: [5],
      size: 6,
      orderBy: 'updateTime'
    }
  }
}

const { config, loadConfig, persistConfig, resetConfig } = useHomeManageConfig('home.game_center', defaultConfig)

const openPicker = (target) => {
  pendingTarget.value = target
  pickerRef.value?.open()
}

const handlePickerConfirm = (payload) => {
  const target = pendingTarget.value
  const section = config[target]
  if (!section) return
  section.items.push({
    refType: 'content',
    refId: payload.id,
    titleOverride: payload.title || '',
    coverOverride: payload.coverUrl || '',
    linkOverride: ''
  })
}

const removeItem = (target, index) => {
  const section = config[target]
  if (!section) return
  section.items.splice(index, 1)
}

const moveItem = (target, { index, offset }) => {
  const section = config[target]
  if (!section) return
  const next = index + offset
  if (next < 0 || next >= section.items.length) return
  const item = section.items.splice(index, 1)[0]
  section.items.splice(next, 0, item)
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
