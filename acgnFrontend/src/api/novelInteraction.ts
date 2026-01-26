import request from "@/api/request";
import { toIdString } from "@/js/id";

export function fetchNovelInteraction(contentId: string) {
  return request.get(`/novel/${toIdString(contentId)}/interaction`);
}

export function toggleNovelLike(contentId: string) {
  return request.post(`/novel/${toIdString(contentId)}/like`);
}

export function toggleNovelDislike(contentId: string) {
  return request.post(`/novel/${toIdString(contentId)}/dislike`);
}

export function toggleNovelFavorite(contentId: string) {
  return request.post(`/novel/${toIdString(contentId)}/favorite`);
}

export function toggleNovelSubscribe(contentId: string) {
  return request.post(`/novel/${toIdString(contentId)}/subscribe`);
}

export function toggleNovelChapterFavorite(
  contentId: string,
  chapterId: string,
  chapterIndex: number
) {
  return request.post(
    `/novel/${toIdString(contentId)}/chapters/${toIdString(chapterId)}/favorite`,
    null,
    { params: { index: chapterIndex } }
  );
}

export function saveNovelChapterProgress(
  contentId: string,
  chapterId: string,
  chapterIndex: number,
  percent: number
) {
  return request.post(
    `/novel/${toIdString(contentId)}/chapters/${toIdString(chapterId)}/progress`,
    null,
    { params: { index: chapterIndex, percent } }
  );
}

export function fetchMyFollowNovel(pageNo = 1, pageSize = 20) {
  return request.get("/novel/my/follow", { params: { pageNo, pageSize } });
}

export function fetchMyFavoriteNovel(pageNo = 1, pageSize = 20) {
  return request.get("/novel/my/favorites", { params: { pageNo, pageSize } });
}
