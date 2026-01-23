import request from "@/api/request";
import { toIdString } from "@/js/id";

type IdLike = string | number | bigint | null | undefined;

export function fetchNovelInteraction(contentId: IdLike) {
  return request.get(`/novel/${toIdString(contentId)}/interaction`);
}

export function toggleNovelLike(contentId: IdLike) {
  return request.post(`/novel/${toIdString(contentId)}/like`);
}

export function toggleNovelDislike(contentId: IdLike) {
  return request.post(`/novel/${toIdString(contentId)}/dislike`);
}

export function toggleNovelFavorite(contentId: IdLike) {
  return request.post(`/novel/${toIdString(contentId)}/favorite`);
}

export function toggleNovelSubscribe(contentId: IdLike) {
  return request.post(`/novel/${toIdString(contentId)}/subscribe`);
}

export function toggleNovelChapterFavorite(
  contentId: IdLike,
  chapterId: IdLike,
  chapterIndex: number
) {
  return request.post(
    `/novel/${toIdString(contentId)}/chapters/${toIdString(chapterId)}/favorite`,
    null,
    { params: { index: chapterIndex } }
  );
}

export function saveNovelChapterProgress(
  contentId: IdLike,
  chapterId: IdLike,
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
