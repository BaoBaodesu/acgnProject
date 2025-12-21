import request from "@/api/request";

export interface SearchRequest {
  q: string;
  type?: number;
  page?: number;
  size?: number;
  sort?: string;
  timeRange?: string;
}

export function searchAll(params: SearchRequest) {
  return request.get("/search/all", { params });
}

export function searchContent(params: SearchRequest) {
  return request.get("/search/content", { params });
}

export function searchUser(params: SearchRequest) {
  return request.get("/search/user", { params });
}

export function suggestKeyword(q: string) {
  return request.get("/search/suggest", { params: { q } });
}
