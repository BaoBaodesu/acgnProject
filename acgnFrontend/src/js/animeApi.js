// src/js/animeApi.js
// 统一模拟接口，后续把这里的 Promise 改成 axios 请求你的后端即可。
const sleep = (ms) => new Promise(r => setTimeout(r, ms));

const mockAnimes = Array.from({ length: 48 }).map((_, i) => ({
    id: i + 1,
    title: `示例番剧 ${i + 1}`,
    originalTitle: `Original Title ${i + 1}`,
    cover: '/src/assets/placeholder.png', // 放一张占位图
    seasonYear: 2025 - (i % 3),
    seasonQuarter: ['Q1','Q2','Q3','Q4'][i % 4],
    region: ['JP','CN','US'][i % 3],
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
