import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getConfig, saveConfig } from '@/api/admin/homeManage'

const clone = (value) => JSON.parse(JSON.stringify(value))

export const useHomeManageConfig = (configKey, defaultConfig) => {
  const loading = ref(false)
  const saving = ref(false)
  const config = reactive(clone(defaultConfig))

  const applyConfig = (payload) => {
    const next = clone(defaultConfig)
    if (payload && typeof payload === 'object') {
      Object.assign(next, payload)
      if (payload.rule && next.rule) {
        Object.assign(next.rule, payload.rule)
      }
    }
    Object.keys(config).forEach((key) => delete config[key])
    Object.assign(config, next)
  }

  const loadConfig = async () => {
    loading.value = true
    try {
      const res = await getConfig(configKey)
      const rawValue = res?.data?.value ?? res?.data ?? ''
      if (!rawValue) {
        applyConfig(defaultConfig)
        return
      }
      const parsed = typeof rawValue === 'string' ? JSON.parse(rawValue) : rawValue
      applyConfig(parsed)
    } catch (error) {
      console.error('加载首页配置失败', error)
      ElMessage.error('加载配置失败')
      applyConfig(defaultConfig)
    } finally {
      loading.value = false
    }
  }

  const persistConfig = async () => {
    saving.value = true
    try {
      await saveConfig(configKey, clone(config))
      ElMessage.success('配置已保存')
    } catch (error) {
      console.error('保存首页配置失败', error)
      ElMessage.error('保存配置失败')
    } finally {
      saving.value = false
    }
  }

  const resetConfig = () => {
    applyConfig(defaultConfig)
  }

  return {
    config,
    loading,
    saving,
    loadConfig,
    persistConfig,
    resetConfig,
  }
}
