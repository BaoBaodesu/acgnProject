import request from "@/api/request";

export interface NotifyItem {
  inboxId: number;
  notifyId: number;
  category: number;
  bizType?: string;
  actorUid?: number;
  targetType?: number;
  targetId?: number;
  title?: string;
  content?: string;
  payload?: string;
  level?: number;
  aggregateCount?: number;
  read: boolean;
  createTime: string;
}

export function fetchUnreadCount() {
  return request.get("/notify/unread/count");
}

export function fetchNotifyList(params: { category?: number; page?: number; size?: number }) {
  return request.get("/notify/list", { params });
}

export function markNotifyRead(ids: number[]) {
  return request.post("/notify/read", { ids });
}

export function markAllNotifyRead(category?: number) {
  return request.post("/notify/read/all", null, { params: { category } });
}

export function adminPublishAnnounce(data: { title: string; content: string; level?: number }) {
  return request.post("/admin/notify/announce", data);
}

export function adminGetAnnounceList(params: { pageNum?: number; pageSize?: number }) {
  return request.get("/admin/notify/list", { params });
}

export const SSE_URL = "/notify/sse/subscribe";
