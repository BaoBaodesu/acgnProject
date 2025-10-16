// src/js/animeApi.js
// 统一模拟接口，后续把这里的 Promise 改成 axios 请求你的后端即可。
// =================== 测试数据部分 ===================

// 动漫卡片数据（首页新番用）
export const animeListData = [
    { id: 1, tag: "新作", tagClass: "tag-new", title: "雨と君と", date: "2025年7月放送予定", cover: "https://placehold.co/300x160", desc: "温馨的狗狗与少年的夏日物语。" },
    { id: 2, tag: "新作", tagClass: "tag-new", title: "異世界転生したらドゲンジャーズだった件", date: "2025年7月放送予定", cover: "https://placehold.co/300x160", desc: "异世界的英雄们展开冒险。" },
    { id: 3, tag: "续作", tagClass: "tag-continue", title: "ウィッチウォッチ", date: "2025年4月放送予定", cover: "https://placehold.co/300x160", desc: "魔女与守护者的奇妙日常。" },
    { id: 4, tag: "新作", tagClass: "tag-new", title: "マイノグーラ～破滅の文明～", date: "2025年7月放送予定", cover: "https://placehold.co/300x160", desc: "从破灭的文明中重建的故事。" },
    { id: 5, tag: "新作", tagClass: "tag-new", title: "未来探偵団", date: "2025年7月放送予定", cover: "https://placehold.co/300x160", desc: "一群年轻的侦探在未来都市解谜冒险。" },
    { id: 6, tag: "续作", tagClass: "tag-continue", title: "勇者再臨", date: "2025年7月放送予定", cover: "https://placehold.co/300x160", desc: "经典勇者故事的续章。" },
    { id: 7, tag: "新作", tagClass: "tag-new", title: "異能学園クロニクル", date: "2025年7月放送予定", cover: "https://placehold.co/300x160", desc: "超能力学生们的校园战斗故事。" },
    { id: 8, tag: "续作", tagClass: "tag-continue", title: "サイバーレボリューション", date: "2025年7月放送予定", cover: "https://placehold.co/300x160", desc: "赛博世界的革命与希望。" }
];

// 每周更新表
export const scheduleListData = [
    { id: 1, day: "周一", title: "异能学园クロニクル", cover: "https://placehold.co/120x160" },
    { id: 2, day: "周二", title: "勇者再臨", cover: "https://placehold.co/120x160" },
    { id: 3, day: "周三", title: "サイバーレボリューション", cover: "https://placehold.co/120x160" },
    { id: 4, day: "周四", title: "マイノグーラ", cover: "https://placehold.co/120x160" },
    { id: 5, day: "周五", title: "異世界転生したらドゲンジャーズだった件", cover: "https://placehold.co/120x160" },
    { id: 6, day: "周六", title: "未来探偵団", cover: "https://placehold.co/120x160" },
    { id: 7, day: "周日", title: "雨と君と", cover: "https://placehold.co/120x160" }
];

// 新番排行榜
export const newRankData = [
    { id: 1, title: "雨と君と", extra: "播放量 120万", cover: "https://placehold.co/80x45" },
    { id: 2, title: "異能学園クロニクル", extra: "播放量 98万", cover: "https://placehold.co/80x45" },
    { id: 3, title: "未来探偵団", extra: "播放量 85万", cover: "https://placehold.co/80x45" },
    { id: 4, title: "サイバーレボリューション", extra: "播放量 72万", cover: "https://placehold.co/80x45" },
    { id: 5, title: "勇者再臨", extra: "播放量 60万", cover: "https://placehold.co/80x45" }
];

// 热门番剧榜
export const hotRankData = [
    { id: 1, title: "進撃の巨人", extra: "收藏 200万", cover: "https://placehold.co/80x45" },
    { id: 2, title: "鬼滅の刃", extra: "收藏 180万", cover: "https://placehold.co/80x45" },
    { id: 3, title: "呪術廻戦", extra: "收藏 150万", cover: "https://placehold.co/80x45" },
    { id: 4, title: "ワンピース", extra: "收藏 140万", cover: "https://placehold.co/80x45" },
    { id: 5, title: "NARUTO -ナルト-", extra: "收藏 130万", cover: "https://placehold.co/80x45" }
];

// 我的追番
export const myFollowData = [
    { id: 1, title: "雨と君と", cover: "https://placehold.co/160x90" },
    { id: 2, title: "異世界転生したらドゲンジャーズだった件", cover: "https://placehold.co/160x90" },
    { id: 3, title: "ウィッチウォッチ", cover: "https://placehold.co/160x90" },
    { id: 4, title: "未来探偵団", cover: "https://placehold.co/160x90" },
    { id: 5, title: "異能学園クロニクル", cover: "https://placehold.co/160x90" },
    { id: 6, title: "サイバーレボリューション", cover: "https://placehold.co/160x90" },
    { id: 7, title: "勇者再臨", cover: "https://placehold.co/160x90" }
];

// 所有番剧数据
export const allAnimeData = [
    { id: 1, title: "未来探偵団", desc: "未来都市里的冒险故事", date: "2025-07-01", cover: "https://placehold.co/300x160", tag: "冒险", region: "日本", hot: 95, views: 1200000 },
    { id: 2, title: "異能学園クロニクル", desc: "超能力学生的日常", date: "2025-07-02", cover: "https://placehold.co/300x160", tag: "校园", region: "中国", hot: 88, views: 950000 },
    { id: 3, title: "サイバーレボリューション", desc: "赛博世界的革命", date: "2025-07-03", cover: "https://placehold.co/300x160", tag: "奇幻", region: "日本", hot: 99, views: 2100000 },
    { id: 4, title: "恋の旋律", desc: "青春校园恋爱故事", date: "2025-07-04", cover: "https://placehold.co/300x160", tag: "恋爱", region: "欧美", hot: 70, views: 520000 }
];

// =====================================================

const sleep = (ms) => new Promise(r => setTimeout(r, ms));

const mockAnimes = Array.from({ length: 48 }).map((_, i) => ({
    id: i + 1,
    title: `示例番剧 ${i + 1}`,
    originalTitle: `Original Title ${i + 1}`,
    cover: 'https://placehold.co/300x160?text=Anime',
    seasonYear: 2025 - (i % 3),
    seasonQuarter: ['Q1','Q2','Q3','Q4'][i % 4],
    region: ['JP','CN','US'][i % 3],
    type: ['TV','OVA','剧场版','短篇'][i % 4],
    tags: ['热血','搞笑','日常','奇幻','科幻','校园'].slice(0, (i % 6) + 1),
    status: ['连载','完结'][i % 2],
    score: (Math.random() * 3 + 7).toFixed(1),
    stats: { play: 15000 + i * 271, follow: 600 + i * 9, like: 350 + i * 7, comment: 80 + i * 2 },
    updatedAt: Date.now() - i * 86400000
}));

const makeEpisodes = (animeId) =>
    Array.from({ length: 12 }).map((_, i) => ({
        id: animeId * 1000 + i + 1,
        epNo: i + 1,
        title: `第 ${i + 1} 话`,
        duration: 24 * 60,
        sources: [
            { quality: '1080P', url: `https://test.example.com/${animeId}/${i + 1}/index.m3u8` },
            { quality: '720P', url: `https://test.example.com/${animeId}/${i + 1}/720.m3u8` }
        ],
        subtitles: [{ lang: 'zh-CN', url: `https://test.example.com/${animeId}/${i + 1}/sub.vtt` }]
    }));

export async function getAnimeList(params = {}) {
    await sleep(200);
    let data = [...mockAnimes];
    const { kw, season, region, tag, order = 'trending', page = 1, pageSize = 12 } = params;
    if (kw) data = data.filter(d => d.title.includes(kw) || d.originalTitle.includes(kw));
    if (season) data = data.filter(d => `${d.seasonYear}${d.seasonQuarter}` === season);
    if (region) data = data.filter(d => d.region === region);
    if (tag) data = data.filter(d => d.tags.includes(tag));
    if (order === 'trending') data.sort((a,b) => (b.stats.play + b.stats.follow) - (a.stats.play + a.stats.follow));
    if (order === 'score') data.sort((a,b) => b.score - a.score);
    const total = data.length;
    const start = (page - 1) * pageSize;
    const items = data.slice(start, start + pageSize);
    return { items, total, page, pageSize };
}

export async function getAnimeDetail(id) {
    await sleep(160);
    const base = mockAnimes.find(a => a.id === Number(id));
    if (!base) throw new Error('Not found');
    return {
        ...base,
        summary: '这里是番剧简介示例文本。后端可返回富文本，前端做展开/收起。',
        staff: [
            { role: '导演', name: '山田太郎' },
            { role: '编剧', name: '佐藤花子' },
            { role: '制作', name: 'Studio X' },
            { role: 'CV', name: '长门有希' }
        ],
        companies: ['Studio X', 'Company Y']
    };
}

export async function getAnimeEpisodes(id) {
    await sleep(140);
    return makeEpisodes(Number(id));
}

export async function getRelatedAnimes(id) {
    await sleep(120);
    const idx = mockAnimes.findIndex(a => a.id === Number(id));
    return mockAnimes.slice(Math.max(0, idx - 4), idx + 5).filter(a => a.id !== Number(id)).slice(0, 8);
}

export async function likeAnime() { await sleep(80); return { ok: true }; }
export async function followAnime(id, follow = true) { await sleep(80); return { ok: true, followed: follow }; }
export async function reportPlayProgress(epId, seconds) { await sleep(40); return { ok: true }; }
