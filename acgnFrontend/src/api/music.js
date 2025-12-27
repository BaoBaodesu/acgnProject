import request from '@/api/request';

export function fetchMusicHome() {
  return request.get('/music');
}

export function fetchPlaylistDetail(id) {
  return request.get(`/music/playlists/${id}`);
}

export function fetchTrackDetail(id) {
  return request.get(`/music/tracks/${id}`);
}

export function fetchAlbumDetail(id) {
  return request.get(`/music/albums/${id}`);
}

export function fetchArtistDetail(id) {
  return request.get(`/music/artists/${id}`);
}

export function searchMusic(keyword) {
  return request.get('/music/search', { params: { keyword } });
}

export function recordMusicPlay(id, positionSeconds) {
  return request.post(`/music/play/${id}`, null, { params: { pos: positionSeconds } });
}

export function recordPlayProgress(contentId, positionSeconds) {
  return request.post('/music/play/progress', null, { params: { contentId, pos: positionSeconds } });
}
