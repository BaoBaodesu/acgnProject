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
