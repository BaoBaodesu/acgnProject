import request from "@/api/request";

export const CommentTargetType = {
  EPISODE: 1,
  ANIME: 2,
  COMIC: 3,
  COMIC_CHAPTER: 4,
  NOVEL: 5,
  NOVEL_CHAPTER: 6,
  GAME: 7,
} as const;

export function fetchComments(params: {
  targetType: number;
  targetId: number;
  page?: number;
  size?: number;
  order?: string;
}) {
  const { targetType, targetId, page = 1, size = 20, order = "hot" } = params;
  return request.get("/comments", {
    params: { targetType, targetId, page, size, order },
  });
}

export function postComment(payload: {
  targetType: number;
  targetId: number;
  content: string;
  parentId?: number | null;
}) {
  return request.post("/comments", payload);
}

export function likeComment(commentId: number) {
  return request.post(`/comments/${commentId}/like`);
}

export function cancelLikeComment(commentId: number) {
  return request.delete(`/comments/${commentId}/like`);
}

export function dislikeComment(commentId: number) {
  return request.post(`/comments/${commentId}/dislike`);
}

export function cancelDislikeComment(commentId: number) {
  return request.delete(`/comments/${commentId}/dislike`);
}
