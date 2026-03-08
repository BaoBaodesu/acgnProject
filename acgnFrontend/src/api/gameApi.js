import request from '@/api/request';

const unwrapData = (res, fallback) => (res?.data ?? res ?? fallback);

const gameApi = {
  searchGames(params = {}) {
    return request.get('/game/search', { params }).then((res) =>
      unwrapData(res, { items: [], total: 0, page: 1, pageSize: 20 }),
    );
  },

  fetchTopNews(category = 'all') {
    return request.get('/game/news/top', { params: { category } }).then((res) =>
      unwrapData(res, []),
    );
  },

  fetchNews(params = {}) {
    return request.get('/game/news', { params }).then((res) =>
      unwrapData(res, { items: [], total: 0, page: 1, pageSize: 10 }),
    );
  },

  fetchHotTopics() {
    return request.get('/game/news/hot').then((res) => unwrapData(res, []));
  },

  fetchNewsDetail(id) {
    return request.get(`/game/news/${id}`).then((res) => unwrapData(res, null));
  },

  searchGamesForSelect(keyword) {
    return request
      .get('/game/search/options', { params: { keyword } })
      .then((res) => unwrapData(res, []));
  },

  fetchPlatforms() {
    return request.get('/game/platform/list').then((res) => {
      const data = unwrapData(res, []);
      return Array.isArray(data) ? data : [];
    });
  },

  /** 用户端可用平台列表（与 /game/platform/list 一致，原“我的游戏库”已移除） */
  fetchPlatformsForUser() {
    return request.get('/game/platform/list').then((res) => {
      const data = unwrapData(res, []);
      return Array.isArray(data) ? data : [];
    });
  },

  fetchGameTags() {
    return request.get('/tag/list', { params: { contentType: 5 } })
      .then((res) => {
        const data = unwrapData(res, []);
        return Array.isArray(data) ? data : [];
      })
      .catch(() => []);
  },

  /** “我的游戏库”已移除，保留空实现避免调用处报错 */
  fetchMyGames() {
    return Promise.resolve([]);
  },

  fetchMyLibrary(params = {}) {
    return this.fetchMyGames(params);
  },

  /** “我的游戏库”已移除，保留空实现 */
  fetchUserFavoritesIds() {
    return Promise.resolve([]);
  },

  updateGameStatus(id, status) {
    return request.post(`/game/${id}/status`, { status });
  },

  /** “我的游戏库”已移除，保留空实现避免调用处报错 */
  removeFromLibrary() {
    return Promise.resolve();
  },

  toggleFavoriteGame(id, favorite = true) {
    return request.post(`/game/${id}/favorite`, { favorite });
  },

  toggleFavorite(id) {
    return this.toggleFavoriteGame(id, true);
  },

  fetchFeaturedBanners() {
    return request.get('/game/featured-banners').then((res) => unwrapData(res, []));
  },

  fetchMonthlyHighlight() {
    return request.get('/game/monthly-highlight').then((res) => unwrapData(res, null));
  },

  fetchRecentNews(params) {
    return request.get('/game/news', { params }).then((res) => {
      const data = unwrapData(res, { items: [] });
      return Array.isArray(data.items) ? data.items : [];
    });
  },

  fetchPopularGames() {
    return request.get('/game/popular').then((res) => unwrapData(res, []));
  },

  fetchRecentGames() {
    return request.get('/game/recent').then((res) => unwrapData(res, []));
  },

  fetchGamesListMock(mode = 'popular') {
    if (mode === 'recent') {
      return this.fetchRecentGames();
    }
    return this.fetchPopularGames();
  },

  fetchGameDetail(id) {
    return request.get(`/game/${id}`).then((res) => unwrapData(res, null));
  },

  /** 记录游戏详情页观看（不鉴权，用于观看数+1） */
  recordGameView(id) {
    if (!id) return Promise.resolve()
    return request.post(`/game/${id}/view`).catch(() => {})
  },

  fetchGameNews(id) {
    return request.get(`/game/${id}/news`).then((res) => unwrapData(res, []));
  },
};

export default gameApi;
