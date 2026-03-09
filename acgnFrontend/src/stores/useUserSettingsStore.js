import { defineStore } from 'pinia';

const STORAGE_KEY = 'userSettings';

const DEFAULT_RECOMMEND_CONFIG = {
    animeMin: 2,
    comicMin: 2,
    novelMin: 2,
    gameMin: 2
};

function loadFromStorage() {
    try {
        const raw = localStorage.getItem(STORAGE_KEY);
        if (raw) {
            const data = JSON.parse(raw);
            const recommendConfig = data.recommendConfig && typeof data.recommendConfig === 'object'
                ? { ...DEFAULT_RECOMMEND_CONFIG, ...data.recommendConfig }
                : { ...DEFAULT_RECOMMEND_CONFIG };
            return {
                showNavbarPlayer: data.showNavbarPlayer !== false,
                recordViewHistory: data.recordViewHistory !== false,
                recommendConfig
            };
        }
    } catch (e) {
        // ignore
    }
    return {
        showNavbarPlayer: true,
        recordViewHistory: true,
        recommendConfig: { ...DEFAULT_RECOMMEND_CONFIG }
    };
}

function saveToStorage(data) {
    try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
    } catch (e) {
        // ignore
    }
}

export const useUserSettingsStore = defineStore('userSettings', {
    state: () => loadFromStorage(),
    actions: {
        toggleNavbarPlayer() {
            this.showNavbarPlayer = !this.showNavbarPlayer;
            this._persist();
        },
        setShowNavbarPlayer(value) {
            this.showNavbarPlayer = !!value;
            this._persist();
        },
        setRecordViewHistory(value) {
            this.recordViewHistory = !!value;
            this._persist();
        },
        setRecommendConfig(config) {
            if (config && typeof config === 'object') {
                this.recommendConfig = { ...DEFAULT_RECOMMEND_CONFIG, ...this.recommendConfig, ...config };
            }
            this._persist();
        },
        setRecommendConfigByKey(key, value) {
            if (key in this.recommendConfig) {
                const v = Number(value);
                this.recommendConfig[key] = Number.isNaN(v) ? 2 : Math.min(8, Math.max(0, v));
            }
            this._persist();
        },
        _persist() {
            saveToStorage({
                showNavbarPlayer: this.showNavbarPlayer,
                recordViewHistory: this.recordViewHistory,
                recommendConfig: this.recommendConfig
            });
        }
    }
});
