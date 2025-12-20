import request from "@/api/request";

export function fetchContentAccess(contentId: number | string) {
  return request.get(`/content/${contentId}/access`);
}

export function unlockContent(contentId: number | string) {
  return request.post(`/content/${contentId}/unlock`);
}
