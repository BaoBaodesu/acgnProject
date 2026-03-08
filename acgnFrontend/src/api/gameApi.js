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

  fetchPlatformsForUser() {
    return request.get('/user/library/games/platforms').then((res) => {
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

  fetchMyGames(params = {}) {
    const normalizedParams = { ...params };
    if (normalizedParams.status === 'all') {
      delete normalizedParams.status;
    }
    if (normalizedParams.platformCode && !normalizedParams.platform) {
      normalizedParams.platform = normalizedParams.platformCode;
    }
    delete normalizedParams.platformCode;
    delete normalizedParams.sort;
    return request.get('/user/library/games', { params: normalizedParams }).then((res) => {
      const data = unwrapData(res, { items: [] });
      return Array.isArray(data.items) ? data.items : [];
    });
  },

  fetchMyLibrary(params = {}) {
    return this.fetchMyGames(params);
  },

  fetchUserFavoritesIds() {
    return request.get('/game/my/library', { params: { pageNo: 1, pageSize: 200 } }).then((res) => {
      const data = unwrapData(res, { items: [] });
      return Array.isArray(data.items) ? data.items.map((item) => item.contentId) : [];
    }).catch(() => []);
  },

  updateGameStatus(id, status) {
    return request.post(`/game/${id}/status`, { status });
  },

  removeFromLibrary(id) {
    return request.delete(`/user/library/games/${id}`);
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

  fetchUpcomingGames() {
    return request.get('/game/upcoming').then((res) => unwrapData(res, []));
  },

  fetchRecentGames() {
    return request.get('/game/recent').then((res) => unwrapData(res, []));
  },

  fetchGamesListMock(mode = 'popular') {
    if (mode === 'upcoming') {
      return this.fetchUpcomingGames();
    }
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
