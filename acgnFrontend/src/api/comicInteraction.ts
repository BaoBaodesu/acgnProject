import request from "@/api/request";
import { toIdString } from "@/js/id";

export function fetchComicInteraction(contentId: string) {
  return request.get(`/comic/${toIdString(contentId)}/interaction`);
}

export function toggleComicLike(contentId: string) {
  return request.post(`/comic/${toIdString(contentId)}/like`);
}

export function toggleComicDislike(contentId: string) {
  return request.post(`/comic/${toIdString(contentId)}/dislike`);
}

export function toggleComicFavorite(contentId: string) {
  return request.post(`/comic/${toIdString(contentId)}/favorite`);
}

export function toggleComicFollow(contentId: string) {
  return request.post(`/comic/${toIdString(contentId)}/follow`);
}

export function toggleComicChapterFavorite(
  contentId: string,
  chapterId: string,
  chapterIndex: number
) {
  return request.post(
    `/comic/${toIdString(contentId)}/chapters/${toIdString(chapterId)}/favorite`,
    null,
    { params: { index: chapterIndex } }
  );
}

export function saveComicChapterProgress(
  contentId: string,
  chapterId: string,
  chapterIndex: number
) {
  return request.post(
    `/comic/${toIdString(contentId)}/chapters/${toIdString(chapterId)}/progress`,
    null,
    { params: { index: chapterIndex } }
  );
}

export function fetchMyFollowComic(pageNo = 1, pageSize = 20) {
  return request.get("/comic/my/follow", { params: { pageNo, pageSize } });
}

export function fetchMyFavoriteComic(pageNo = 1, pageSize = 20) {
  return request.get("/comic/my/favorites", { params: { pageNo, pageSize } });
}
