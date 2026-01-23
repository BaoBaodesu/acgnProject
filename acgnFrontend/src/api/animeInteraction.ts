import request from "@/api/request";
import { toIdString } from "@/js/id";

type IdLike = string | number | bigint | null | undefined;

export function toggleAnimeLike(contentId: IdLike) {
  return request.post(`/anime/${toIdString(contentId)}/like`);
}

export function toggleAnimeDislike(contentId: IdLike) {
  return request.post(`/anime/${toIdString(contentId)}/dislike`);
}

export function toggleAnimeFavorite(contentId: IdLike) {
  return request.post(`/anime/${toIdString(contentId)}/favorite`);
}

export function toggleAnimeFollow(contentId: IdLike) {
  return request.post(`/anime/${toIdString(contentId)}/follow`);
}

export function toggleEpisodeFavorite(contentId: IdLike, episodeId: IdLike, epNo: number) {
  return request.post(`/anime/${toIdString(contentId)}/episodes/${toIdString(episodeId)}/favorite`, null, {
    params: { epNo }
  });
}

export function saveEpisodeProgress(
  contentId: IdLike,
  episodeId: IdLike,
  epNo: number,
  position: number
) {
  return request.post(`/anime/${toIdString(contentId)}/episodes/${toIdString(episodeId)}/progress`, null, {
    params: { epNo, position }
  });
}

export function fetchAnimeInteraction(contentId: IdLike) {
  return request.get(`/anime/${toIdString(contentId)}/interaction`);
}

export function fetchMyFollowAnime(pageNo = 1, pageSize = 20) {
  return request.get("/anime/my/follow", { params: { pageNo, pageSize } });
}
