<template>
  <div class="admin-settings">
    <h2>后台偏好设置</h2>

    <el-card class="setting-card">
      <h3>操作按钮显示方式</h3>
      <el-radio-group v-model="actionButtonMode" @change="updateActionButtonMode">
        <el-radio label="hover">鼠标悬停时显示</el-radio>
        <el-radio label="always">始终显示</el-radio>
      </el-radio-group>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useAdminSettings } from '@/utils/adminSettings.js'

const { getSettings, setActionButtonMode } = useAdminSettings()
const actionButtonMode = ref(getSettings().actionButtonMode)

function updateActionButtonMode(mode) {
  setActionButtonMode(mode)
}
</script>

<style scoped>
.admin-settings {
  padding: 20px;
}
.setting-card {
  margin-top: 16px;
}
</style>
