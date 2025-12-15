import request from "@/api/request";

export function fetchComicInteraction(contentId: number) {
  return request.get(`/comic/${contentId}/interaction`);
}

export function toggleComicLike(contentId: number) {
  return request.post(`/comic/${contentId}/like`);
}

export function toggleComicDislike(contentId: number) {
  return request.post(`/comic/${contentId}/dislike`);
}

export function toggleComicFavorite(contentId: number) {
  return request.post(`/comic/${contentId}/favorite`);
}

export function toggleComicFollow(contentId: number) {
  return request.post(`/comic/${contentId}/follow`);
}

export function toggleComicChapterFavorite(
  contentId: number,
  chapterId: number,
  chapterIndex: number
) {
  return request.post(
    `/comic/${contentId}/chapters/${chapterId}/favorite`,
    null,
    { params: { index: chapterIndex } }
  );
}

export function saveComicChapterProgress(
  contentId: number,
  chapterId: number,
  chapterIndex: number
) {
  return request.post(
    `/comic/${contentId}/chapters/${chapterId}/progress`,
    null,
    { params: { index: chapterIndex } }
  );
}

export function fetchMyFollowComic(pageNo = 1, pageSize = 20) {
  return request.get("/comic/my/follow", { params: { pageNo, pageSize } });
}
