import request from "@/api/request";

export function fetchNovelInteraction(contentId: number) {
  return request.get(`/novel/${contentId}/interaction`);
}

export function toggleNovelLike(contentId: number) {
  return request.post(`/novel/${contentId}/like`);
}

export function toggleNovelDislike(contentId: number) {
  return request.post(`/novel/${contentId}/dislike`);
}

export function toggleNovelFavorite(contentId: number) {
  return request.post(`/novel/${contentId}/favorite`);
}

export function toggleNovelSubscribe(contentId: number) {
  return request.post(`/novel/${contentId}/subscribe`);
}

export function toggleNovelChapterFavorite(
  contentId: number,
  chapterId: number,
  chapterIndex: number
) {
  return request.post(
    `/novel/${contentId}/chapters/${chapterId}/favorite`,
    null,
    { params: { index: chapterIndex } }
  );
}

export function saveNovelChapterProgress(
  contentId: number,
  chapterId: number,
  chapterIndex: number,
  percent: number
) {
  return request.post(
    `/novel/${contentId}/chapters/${chapterId}/progress`,
    null,
    { params: { index: chapterIndex, percent } }
  );
}

export function fetchMyFollowNovel(pageNo = 1, pageSize = 20) {
  return request.get("/novel/my/follow", { params: { pageNo, pageSize } });
}
