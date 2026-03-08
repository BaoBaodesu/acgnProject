import { defineStore } from 'pinia';

const STORAGE_KEY = 'userSettings';

function loadFromStorage() {
    try {
        const raw = localStorage.getItem(STORAGE_KEY);
        if (raw) {
            const data = JSON.parse(raw);
            return {
                showNavbarPlayer: data.showNavbarPlayer !== false,
                recordViewHistory: data.recordViewHistory !== false,
            };
        }
    } catch (e) {
        // ignore
    }
    return { showNavbarPlayer: true, recordViewHistory: true };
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
            saveToStorage({ showNavbarPlayer: this.showNavbarPlayer, recordViewHistory: this.recordViewHistory });
        },
        setShowNavbarPlayer(value) {
            this.showNavbarPlayer = !!value;
            saveToStorage({ showNavbarPlayer: this.showNavbarPlayer, recordViewHistory: this.recordViewHistory });
        },
        setRecordViewHistory(value) {
            this.recordViewHistory = !!value;
            saveToStorage({ showNavbarPlayer: this.showNavbarPlayer, recordViewHistory: this.recordViewHistory });
        }
    }
});
