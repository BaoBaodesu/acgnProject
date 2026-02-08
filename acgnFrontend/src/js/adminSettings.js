// 用 localStorage 保存后台偏好
const STORAGE_KEY = 'admin_settings'

export function useAdminSettings() {
    function getSettings() {
        const saved = localStorage.getItem(STORAGE_KEY)
        if (!saved) {
            return { actionButtonMode: 'hover' }
        }
        try {
            const parsed = JSON.parse(saved)
            return { actionButtonMode: 'hover', ...parsed }
        } catch (error) {
            return { actionButtonMode: 'hover' }
        }
    }

    function saveSettings(settings) {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(settings))
    }

    function setActionButtonMode(mode) {
        const settings = getSettings()
        settings.actionButtonMode = mode
        saveSettings(settings)
    }

    return {
        getSettings,
        setActionButtonMode
    }
}
