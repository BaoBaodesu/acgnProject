import request from "@/api/request";
import { toIdString } from "@/js/id";

export function toggleAnimeLike(contentId: string) {
  return request.post(`/anime/${toIdString(contentId)}/like`);
}

export function toggleAnimeDislike(contentId: string) {
  return request.post(`/anime/${toIdString(contentId)}/dislike`);
}

export function toggleAnimeFavorite(contentId: string) {
  return request.post(`/anime/${toIdString(contentId)}/favorite`);
}

export function toggleAnimeFollow(contentId: string) {
  return request.post(`/anime/${toIdString(contentId)}/follow`);
}

export function toggleEpisodeFavorite(contentId: string, episodeId: string, epNo: number) {
  return request.post(`/anime/${toIdString(contentId)}/episodes/${toIdString(episodeId)}/favorite`, null, {
    params: { epNo }
  });
}

export function saveEpisodeProgress(
  contentId: string,
  episodeId: string,
  epNo: number,
  position: number
) {
  return request.post(`/anime/${toIdString(contentId)}/episodes/${toIdString(episodeId)}/progress`, null, {
    params: { epNo, position }
  });
}

export function fetchAnimeInteraction(contentId: string) {
  return request.get(`/anime/${toIdString(contentId)}/interaction`);
}

export function fetchMyFollowAnime(pageNo = 1, pageSize = 20) {
  return request.get("/anime/my/follow", { params: { pageNo, pageSize } });
}

export function fetchMyFavoriteAnime(pageNo = 1, pageSize = 20) {
  return request.get("/anime/my/favorites", { params: { pageNo, pageSize } });
}
