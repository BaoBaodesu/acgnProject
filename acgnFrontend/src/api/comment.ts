import request from "@/api/request";
import { toIdString } from "@/js/id";

type IdLike = string | number | bigint | null | undefined;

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
  targetId: IdLike;
  page?: number;
  size?: number;
  order?: string;
}) {
  const { targetType, targetId, page = 1, size = 20, order = "hot" } = params;
  const normalizedTargetId = toIdString(targetId);
  return request.get("/comments", {
    params: { targetType, targetId: normalizedTargetId, page, size, order },
  });
}

export function postComment(payload: {
  targetType: number;
  targetId: IdLike;
  content: string;
  parentId?: IdLike | null;
}) {
  return request.post("/comments", {
    ...payload,
    targetId: toIdString(payload.targetId),
    parentId: payload.parentId == null ? null : toIdString(payload.parentId),
  });
}

export function likeComment(commentId: IdLike) {
  return request.post(`/comments/${toIdString(commentId)}/like`);
}

export function cancelLikeComment(commentId: IdLike) {
  return request.delete(`/comments/${toIdString(commentId)}/like`);
}

export function dislikeComment(commentId: IdLike) {
  return request.post(`/comments/${toIdString(commentId)}/dislike`);
}

export function cancelDislikeComment(commentId: IdLike) {
  return request.delete(`/comments/${toIdString(commentId)}/dislike`);
}
