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

type CommentAction =
  | "load"
  | "post"
  | "like"
  | "dislike"
  | "report";

function normalizeCommentErrorMessage(action: CommentAction, error: unknown) {
  const rawMessage = error instanceof Error ? error.message : String(error || "");
  const message = rawMessage.trim();
  if (!message) {
    return defaultCommentActionMessage(action);
  }

  if (message.includes("不能举报自己的评论")) return "不能举报自己的评论";
  if (message.includes("该评论已举报") || message.includes("请勿重复提交")) return "你已经举报过这条评论了";
  if (message.includes("举报原因不能为空")) return "请输入举报原因";
  if (message.includes("评论不存在或不可用")) return "评论不存在或已不可见";
  if (message.includes("评论不存在或已删除")) return "评论不存在或已删除";
  if (message.includes("评论不存在")) return "评论不存在或已不可见";
  if (message.includes("评论内容不能为空")) return "评论内容不能为空";
  if (message.includes("父评论不存在或不可用")) return "回复的评论不存在或已不可见";
  if (message.includes("回复目标与当前内容不一致")) return "回复目标已变化，请刷新后重试";
  if (message.includes("评论目标不能为空")) return "评论目标不存在，请刷新后重试";
  if (message.includes("评论目标类型不合法") || message.includes("目标内容不存在")) return "评论目标异常，请刷新后重试";
  if (message.includes("没有权限删除该评论")) return "你没有权限删除这条评论";

  return message;
}

function defaultCommentActionMessage(action: CommentAction) {
  switch (action) {
    case "load":
      return "评论加载失败";
    case "post":
      return "评论发布失败";
    case "like":
      return "评论操作失败";
    case "dislike":
      return "评论操作失败";
    case "report":
      return "举报失败";
    default:
      return "操作失败";
  }
}

function withCommentError<T>(promise: Promise<T>, action: CommentAction) {
  return promise.catch((error) => {
    throw new Error(normalizeCommentErrorMessage(action, error));
  });
}

export function fetchComments(params: {
  targetType: number;
  targetId: string;
  page?: number;
  size?: number;
  order?: string;
}) {
  const { targetType, targetId, page = 1, size = 20, order = "hot" } = params;
  return withCommentError(request.get("/comments", {
    params: { targetType, targetId: toIdString(targetId), page, size, order },
  }), "load");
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
  return withCommentError(request.get("/comments/tree", {
    params: { targetType, targetId: toIdString(targetId), page, size, order, replySize },
  }), "load");
}

export function fetchReplies(
  parentCommentId: string,
  params?: { page?: number; size?: number; order?: string }
) {
  const { page = 1, size = 20, order = "new" } = params ?? {};
  return withCommentError(request.get(`/comments/${toIdString(parentCommentId)}/replies`, {
    params: { page, size, order },
  }), "load");
}

export function postComment(payload: {
  targetType: number;
  targetId: string;
  content: string;
  parentId?: string | null;
}) {
  return withCommentError(request.post("/comments", {
    ...payload,
    targetId: toIdString(payload.targetId),
    parentId: payload.parentId ? toIdString(payload.parentId) : null,
  }), "post");
}

export function likeComment(commentId: string) {
  return withCommentError(request.post(`/comments/${toIdString(commentId)}/like`), "like");
}

export function cancelLikeComment(commentId: string) {
  return withCommentError(request.delete(`/comments/${toIdString(commentId)}/like`), "like");
}

export function dislikeComment(commentId: string) {
  return withCommentError(request.post(`/comments/${toIdString(commentId)}/dislike`), "dislike");
}

export function cancelDislikeComment(commentId: string) {
  return withCommentError(request.delete(`/comments/${toIdString(commentId)}/dislike`), "dislike");
}

export function reportComment(commentId: string, payload: { reason: string }) {
  return withCommentError(request.post(`/comments/${toIdString(commentId)}/report`, {
    reason: payload.reason,
  }), "report");
}
