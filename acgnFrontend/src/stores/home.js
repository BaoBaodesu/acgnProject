import { defineStore } from 'pinia'
import request from '@/api/request'

// 抽签文案池，放在模块顶层避免每次调用重新创建数组
const fortunePool = [
    '大吉：今日欧气爆棚！',
    '中吉：有小惊喜',
    '小吉：一切平顺',
    '凶：小心网购剁手',
    '大凶：宜宅家补番',
]

export const useHomeStore = defineStore('home', {
    state: () => ({
        activeTab: 'hot',
        fortune: '点击抽签获取今日运势~',
        fortunePool: [...fortunePool],
        date: new Date().toLocaleDateString(),

        carouselItems: [
            { id: 1, image: 'src/assets/images/ave mujica2233.png', link: '/detail/1', summary: 'Ave Mujica 2233 - 精彩演出' },
            { id: 2, image: 'src/assets/images/mygo!!!!.png', link: '/detail/2', summary: 'Mygo!!!!!' },
            { id: 3, image: 'src/assets/images/AveMujica123.png', link: '/detail/3', summary: 'Ave Mujica 123 - 演唱会预告' },
        ],

        todayAlbum: {
            title: '孤独摇滚！专辑 - Kessoku Band',
            type: '音乐专辑',
            cover: 'src/assets/images/guduyaogun.jpg',
        },

        recommendList: [
            { id: 1, title: '初音未来演唱会', type: '音乐', cover: 'https://placehold.co/400x225' },
            { id: 2, title: 'Re:从零开始的异世界生活 第二季', type: '动画', cover: 'https://placehold.co/400x225' },
            { id: 3, title: '鬼灭之刃 无限列车篇', type: '漫画', cover: 'https://placehold.co/400x225' },
            { id: 4, title: '原神 须弥新版本', type: '游戏', cover: 'https://placehold.co/400x225' },
            { id: 5, title: '刀剑神域 Alicization', type: '小说', cover: 'https://placehold.co/400x225' },
            { id: 6, title: 'JOJO的奇妙冒险 石之海', type: '漫画', cover: 'https://placehold.co/400x225' },
            { id: 7, title: '孤独摇滚！全新专辑', type: '音乐', cover: 'https://placehold.co/400x225' },
            { id: 8, title: '最终幻想16', type: '游戏', cover: 'https://placehold.co/400x225' },
        ],

        latestList: [
            { id: 1, title: '咒术回战 - 第 25 话', type: '漫画', cover: 'https://placehold.co/300x180' },
            { id: 2, title: '链锯人 - 第 102 话', type: '漫画', cover: 'https://placehold.co/300x180' },
            { id: 3, title: '孤独摇滚 - 最新专辑', type: '音乐', cover: 'https://placehold.co/300x180' },
            { id: 4, title: '鬼灭之刃 特别篇', type: '动画', cover: 'https://placehold.co/300x180' },
            { id: 5, title: '原神 须弥新剧情', type: '游戏', cover: 'https://placehold.co/300x180' },
            { id: 6, title: 'JOJO的奇妙冒险 石之海', type: '漫画', cover: 'https://placehold.co/300x180' },
        ],

        animeList: [
            { id: 1, title: '鬼灭之刃 锻刀村篇', type: '动画', cover: 'https://placehold.co/300x180' },
            { id: 2, title: '咒术回战 第二季', type: '动画', cover: 'https://placehold.co/300x180' },
            { id: 3, title: '孤独摇滚 特典', type: '动画', cover: 'https://placehold.co/300x180' },
            { id: 4, title: '我的英雄学院 第六季', type: '动画', cover: 'https://placehold.co/300x180' },
            { id: 5, title: '新世纪福音战士', type: '动画', cover: 'https://placehold.co/300x180' },
            { id: 6, title: '进击的巨人 完结篇', type: '动画', cover: 'https://placehold.co/300x180' },
        ],

        comicsList: [
            { id: 1, title: '鬼灭之刃', type: '漫画', cover: 'https://placehold.co/180x300' },
            { id: 2, title: '咒术回战', type: '漫画', cover: 'https://placehold.co/180x300' },
            { id: 3, title: '孤独摇滚', type: '漫画', cover: 'https://placehold.co/180x300' },
            { id: 4, title: '我的英雄学', type: '漫画', cover: 'https://placehold.co/180x300' },
        ],

        novelsList: [
            { id: 1, title: '魔法禁书目录', type: '小说', cover: 'https://placehold.co/180x300' },
            { id: 2, title: '刀剑神域', type: '小说', cover: 'https://placehold.co/180x300' },
        ],

        hotGames: [
            { id: 1, title: '黑神话：悟空', type: 'ARPG', cover: 'src/images/Black_Myth_Wukong_cover_art.jpg', releaseDate: '2024-08-20' },
            { id: 2, title: '艾尔登法环', type: 'ARPG', cover: '/img/game2.jpg', releaseDate: '2022-02-25' },
            { id: 3, title: '只狼', type: 'ARPG', cover: '/img/game3.jpg', releaseDate: '2019-03-22' },
            { id: 4, title: '巫师3', type: 'ARPG', cover: '/img/game4.jpg', releaseDate: '2015-05-19' },
            { id: 5, title: '赛博朋克2077', type: 'ARPG', cover: '/img/game5.jpg', releaseDate: '2020-12-10' },
            { id: 6, title: '原神', type: 'RPG', cover: '/img/game11.jpg', releaseDate: '2020-09-28' },
        ],

        upcomingGames: [
            { id: 6, title: 'GTA 6', type: 'ARPG', cover: '/img/game6.jpg', releaseDate: '2025-10-01' },
            { id: 7, title: '死亡搁浅2', type: 'ARPG', cover: 'src/images/Death_Stranding_2_Icon.jpg', releaseDate: '2025-06-12' },
            { id: 8, title: '寂静岭 新作', type: 'ARPG', cover: '/img/game8.jpg', releaseDate: '2025-09-20' },
            { id: 9, title: '如龙9', type: 'ARPG', cover: '/img/game9.jpg', releaseDate: '2025-11-30' },
            { id: 10, title: '生化危机9', type: 'ARPG', cover: '/img/game10.jpg', releaseDate: '2026-01-15' },
            { id: 11, title: '怪物猎人荒野', type: 'ACT', cover: '/img/game12.jpg', releaseDate: '2025-02-28' },
        ],

        gameNews: [
            { id: 1, title: 'GTA 6 确认 2025 年发售', date: '2025-09-10' },
            { id: 2, title: '《黑神话：悟空》销量突破 1000 万', date: '2025-09-05' },
            { id: 3, title: '索尼公布新一代主机消息', date: '2025-09-01' },
            { id: 4, title: '任天堂直面会新作汇总', date: '2025-08-28' },
            { id: 5, title: 'Steam 秋季特惠开启', date: '2025-08-20' },
            { id: 6, title: '《赛博朋克2077》资料片新预告公开', date: '2025-08-15' },
            { id: 7, title: '《艾尔登法环》DLC 发售日公布', date: '2025-08-10' },
            { id: 8, title: '育碧确认《刺客信条》新作开发中', date: '2025-08-01' },
        ],

        rankingList: [
            { id: 1, title: '刀剑神域' },
            { id: 2, title: 'JOJO的奇妙冒险' },
            { id: 3, title: '进击的巨人' },
            { id: 4, title: '海贼王' },
            { id: 5, title: '葬送的芙莉莲' },
        ],
    }),

    getters: {
        showGames: (state) =>
            state.activeTab === 'hot'
                ? state.hotGames
                : state.upcomingGames,
    },

    actions: {
        setActiveTab(tab) {
            this.activeTab = tab
        },
        async fetchHomeData() {
            try {
                const res = await request.get('/portal/home')
                if (res?.code !== 200 || !res.data) return
                const data = res.data
                this.carouselItems = data.carouselItems || []
                this.todayAlbum = data.todayAlbum || this.todayAlbum
                this.recommendList = data.recommendList || []
                this.latestList = data.latestList || []
                this.animeList = data.animeList || []
                this.comicsList = data.comicsList || []
                this.novelsList = data.novelsList || []
                this.hotGames = data.hotGames || []
                this.upcomingGames = data.upcomingGames || []
                this.gameNews = data.gameNews || []
                this.rankingList = data.rankingList || []
                this.fortune = data.fortune || this.fortune
                this.date = data.date || this.date
                if (Array.isArray(data.fortunePool) && data.fortunePool.length) {
                    this.fortunePool = data.fortunePool
                }
            } catch (error) {
                console.warn('首页数据加载失败', error)
            }
        },
        drawFortune() {
            const pool = this.fortunePool.length ? this.fortunePool : fortunePool
            const index = Math.floor(Math.random() * pool.length)
            this.fortune = pool[index]
        },
        shuffleRecommend() {
            // 返回一个新数组，避免原地 sort 带来的潜在副作用
            this.recommendList = [...this.recommendList].sort(
                () => Math.random() - 0.5,
            )
        },
    },
})
