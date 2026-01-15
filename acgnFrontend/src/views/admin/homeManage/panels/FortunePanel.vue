<template>
  <div>
    <el-form label-width="120px">
      <el-form-item label="启用">
        <el-switch v-model="config.enabled" />
      </el-form-item>
      <el-form-item label="规则">
        <el-select v-model="config.mode" style="width: 200px">
          <el-option label="随机" value="random" />
          <el-option label="按日期" value="date" />
        </el-select>
      </el-form-item>
    </el-form>

    <div class="section">
      <div class="section-title">
        <span>文案池</span>
        <el-button size="small" type="primary" @click="addFortune">新增文案</el-button>
      </div>
      <el-table :data="config.items" style="width: 100%">
        <el-table-column type="index" width="60" />
        <el-table-column label="文案">
          <template #default="scope">
            <el-input v-model="scope.row.text" placeholder="输入运势文案" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="scope">
            <el-button text type="danger" @click="removeFortune(scope.$index)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useHomeManageConfig } from '../useHomeManageConfig'

const defaultConfig = {
  enabled: true,
  mode: 'random',
  items: [
    { text: '大吉：今日欧气爆棚！' },
    { text: '中吉：有小惊喜' },
    { text: '小吉：一切平顺' },
    { text: '凶：小心网购剁手' }
  ],
  rule: {}
}

const { config, loadConfig, persistConfig, resetConfig } = useHomeManageConfig('home.fortune', defaultConfig)

const addFortune = () => {
  config.items.push({ text: '' })
}

const removeFortune = (index) => {
  config.items.splice(index, 1)
}

const preview = () => {
  // no-op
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
