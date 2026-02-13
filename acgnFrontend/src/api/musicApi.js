import request from '@/api/request';

export function fetchMyFavoritePlaylists(pageNo = 1, pageSize = 20) {
  return request.get('/music/my/favorites', { params: { pageNo, pageSize } });
}

export function togglePlaylistFavorite(playlistId, favorite) {
  return request.post(`/music/playlists/${playlistId}/favorite`, { favorite });
}

export function fetchTrackDetail(trackId) {
  return request.get(`/music/tracks/${trackId}`);
}

export function fetchMusicHome() {
  return request.get('/music');
}

// 系统全量专辑分页
export function getAllAlbumsPage(params) {
  return request.get('/music/albums', { params });
}

// 用户资料库
export function getMyLibrarySummary() {
  return request.get('/music/library/summary');
}

export function getMyLibrary(params) {
  return request.get('/music/library', { params });
}

export function toggleLibraryCollect(data) {
  return request.post('/music/library/collect', data);
}

export function fetchMusicLibrary() {
  return getMyLibrary({ tab: 'recent', page: 1, size: 12 });
}

export function fetchPlaylistDetail(id) {
  return request.get(`/music/playlists/${id}`);
}


export function getAlbumDetail(id) {
  return request.get(`/music/albums/${id}`);
}
export function fetchAlbumDetail(id) {
  return request.get(`/music/albums/${id}`);
}

export function fetchArtistDetail(id) {
  return request.get(`/music/artists/${id}`);
}

export function fetchArtistAlbums(id) {
  return request.get(`/music/artists/${id}/albums`);
}

export function fetchArtistTracks(id) {
  return request.get(`/music/artists/${id}/tracks`);
}

export function searchMusic(params) {
  return request.get('/music/search', { params });
}

export function recordPlay(id, pos) {
  return request.post(`/music/play/${id}`, null, { params: { pos } });
}

export function recordPlayProgress(contentId, pos) {
  return request.post('/music/play/progress', null, { params: { contentId, pos } });
}

/**
 * 获取歌曲歌词
 * @param {string|number} trackId - 歌曲ID
 * @returns {Promise} 歌词数据
 */
export function fetchTrackLyrics(trackId) {
    return request.get(`/music/tracks/${trackId}/lyrics`);
}

// 新增：我的歌单（用于“添加到歌单”的选择）
export const fetchMyPlaylists = () => request.get('/music/playlists/my')
export const createMyPlaylist = (data) => request.post('/music/playlists/my', data)
export const addTracksToPlaylist = (playlistId, ids) =>
    request.post(`/music/playlists/${playlistId}/tracks`, { ids })
export const removeTracksFromPlaylist = (playlistId, ids) =>
  request.delete(`/music/playlists/${playlistId}/tracks`, { data: { ids } })

// 新增：资料库/喜爱
export const addTracksToLibrary = (ids) => request.post('/music/library/tracks', { ids })
export const favoriteTracks = (ids) => request.post('/music/tracks/favorite', { ids })

export const uploadPlaylistCover = (file) => {
  const formData = new FormData();
  formData.append('file', file);
  return request.post('/music/playlist/cover', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  });
};
