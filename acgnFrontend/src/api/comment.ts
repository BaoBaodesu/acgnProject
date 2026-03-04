import request from "@/api/request";
import { toIdString } from "@/js/id";

export const CommentTargetType = {
  EPISODE: 1,
  ANIME: 2,
  COMIC: 3,
  COMIC_CHAPTER: 4,
  NOVEL: 5,
  NOVEL_CHAPTER: 6,
  GAME: 7,
  GAME_NEWS: 8,
} as const;

export function fetchComments(params: {
  targetType: number;
  targetId: string;
  page?: number;
  size?: number;
  order?: string;
}) {
  const { targetType, targetId, page = 1, size = 20, order = "hot" } = params;
  return request.get("/comments", {
    params: { targetType, targetId: toIdString(targetId), page, size, order },
  });
}

export function fetchCommentTree(params: {
  targetType: number;
  targetId: string;
  page?: number;
  size?: number;
  order?: string;
  replySize?: number;
}) {
  const { targetType, targetId, page = 1, size = 20, order = "hot", replySize = 3 } = params;
  return request.get("/comments/tree", {
    params: { targetType, targetId: toIdString(targetId), page, size, order, replySize },
  });
}

export function fetchReplies(
  parentCommentId: string,
  params?: { page?: number; size?: number; order?: string }
) {
  const { page = 1, size = 20, order = "new" } = params ?? {};
  return request.get(`/comments/${toIdString(parentCommentId)}/replies`, {
    params: { page, size, order },
  });
}

export function postComment(payload: {
  targetType: number;
  targetId: string;
  content: string;
  parentId?: string | null;
}) {
  return request.post("/comments", {
    ...payload,
    targetId: toIdString(payload.targetId),
    parentId: payload.parentId ? toIdString(payload.parentId) : null,
  });
}

export function likeComment(commentId: string) {
  return request.post(`/comments/${toIdString(commentId)}/like`);
}

export function cancelLikeComment(commentId: string) {
  return request.delete(`/comments/${toIdString(commentId)}/like`);
}

export function dislikeComment(commentId: string) {
  return request.post(`/comments/${toIdString(commentId)}/dislike`);
}

export function cancelDislikeComment(commentId: string) {
  return request.delete(`/comments/${toIdString(commentId)}/dislike`);
}
