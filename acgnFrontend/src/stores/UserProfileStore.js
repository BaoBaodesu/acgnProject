import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import { ElMessage } from 'element-plus';
import request from '@/api/request';

export const useUserProfileStore = defineStore('userProfile', () => {
    // --- State ---
    const user = ref(null);
    const userLoading = ref(false);
    const userLoaded = ref(false);
    const userError = ref(null);
    const contentList = ref([]);
    const contentLoading = ref(false);
    const contentError = ref(null);

    // 导航状态
    const activeTab = ref('dynamic');
    const activeSubTab = ref('all');

    // --- Getters ---
    const genderText = computed(() => {
        if (!user.value) return '未知';
        return user.value.gender === 1 ? '男' : user.value.gender === 0 ? '女' : '未知';
    });

    const isVip = computed(() => user.value?.vip === 1);

    // 选项卡配置
    const tabs = [
        { key: 'dynamic', label: '动态', icon: 'SparklesIcon' },
        { key: 'favorite', label: '收藏夹', icon: 'HeartIcon' },
        { key: 'history', label: '观看历史', icon: 'ClockIcon' },
        { key: 'settings', label: '页面设置', icon: 'Cog6ToothIcon' },
    ];

    const delay = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

    const subTabsMap = {
        dynamic: [
            { key: 'all', label: '全部' },
            { key: 'anime', label: '番剧' },
            { key: 'comic', label: '漫画' },
            { key: 'novel', label: '小说' },
            { key: 'game', label: '游戏资讯' },
        ],
        favorite: [
            { key: 'all', label: '全部收藏' },
            { key: 'anime', label: '番剧收藏' },
            { key: 'game-library', label: '游戏库' },
            { key: 'game-wishlist', label: '愿望单' },
        ],
        history: [{ key: 'all', label: '全部记录' }],
        settings: [{ key: 'all', label: '通用设置' }],
    };

    const currentSubTabs = computed(() => subTabsMap[activeTab.value] || []);

    // --- Actions ---

    // 加载用户信息
    const fetchUser = async (uid) => {
        if (!uid) {
            userError.value = '缺少用户ID';
            return;
        }
        userLoading.value = true;
        userError.value = null;
        userLoaded.value = false;
        try {
            const res = await request.get(`/user/${uid}`);
            if (res.code === 200) {
                user.value = res.data;
                userLoaded.value = true;
            } else {
                throw new Error(res.message || '获取用户信息失败');
            }
        } catch (e) {
            userError.value = e?.message || '获取用户信息失败';
            user.value = null;
            userLoaded.value = true;
            ElMessage.error(userError.value);
        } finally {
            userLoading.value = false;
        }
    };

    // 加载内容列表
    const fetchContent = async () => {
        contentLoading.value = true;
        contentError.value = null;
        contentList.value = [];

        try {
            await delay(600);

            // 生成测试数据逻辑
            const baseList = Array.from({ length: 6 }).map((_, index) => ({
                id: Date.now() + index,
                title: `${tabs.find(t=>t.key === activeTab.value)?.label} - ${currentSubTabs.value.find(s=>s.key === activeSubTab.value)?.label} 测试数据 ${index + 1}`,
                cover: `https://picsum.photos/300/170?random=${index + Math.random()}`, // 随机图片
                type: activeSubTab.value === 'all' ? '综合' : activeSubTab.value,
                episodes: Math.floor(Math.random() * 24),
                updateTime: new Date().toISOString().split('T')[0],
                descr: '这是一段关于内容的详细描述，用于测试多行文本溢出省略的效果是否正常。Tailwind CSS 的 line-clamp 插件非常好用。',
            }));

            contentList.value = baseList;
        } catch (e) {
            contentError.value = '加载失败，请重试';
            ElMessage.error('数据加载出错');
        } finally {
            contentLoading.value = false;
        }
    };

    const setActiveTab = (tab) => {
        activeTab.value = tab;
        // 重置子标签为第一个
        activeSubTab.value = subTabsMap[tab]?.[0]?.key || 'all';
        fetchContent();
    };

    const setSubTab = (subKey) => {
        activeSubTab.value = subKey;
        fetchContent();
    };

    return {
        user,
        userLoading,
        userLoaded,
        userError,
        contentLoading,
        contentError,
        contentList,
        activeTab,
        activeSubTab,
        genderText,
        isVip,
        tabs,
        currentSubTabs,
        fetchUser,
        fetchContent,
        setActiveTab,
        setSubTab
    };
});
