import request from "@/api/request";

export function toggleAnimeLike(contentId: number) {
  return request.post(`/anime/${contentId}/like`);
}

export function toggleAnimeDislike(contentId: number) {
  return request.post(`/anime/${contentId}/dislike`);
}

export function toggleAnimeFavorite(contentId: number) {
  return request.post(`/anime/${contentId}/favorite`);
}

export function toggleAnimeFollow(contentId: number) {
  return request.post(`/anime/${contentId}/follow`);
}

export function toggleEpisodeFavorite(contentId: number, episodeId: number, epNo: number) {
  return request.post(`/anime/${contentId}/episodes/${episodeId}/favorite`, null, {
    params: { epNo }
  });
}

export function saveEpisodeProgress(
  contentId: number,
  episodeId: number,
  epNo: number,
  position: number
) {
  return request.post(`/anime/${contentId}/episodes/${episodeId}/progress`, null, {
    params: { epNo, position }
  });
}

export function fetchAnimeInteraction(contentId: number) {
  return request.get(`/anime/${contentId}/interaction`);
}

export function fetchMyFollowAnime(pageNo = 1, pageSize = 20) {
  return request.get("/anime/my/follow", { params: { pageNo, pageSize } });
}
