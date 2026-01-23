import request from "@/api/request";
import { toIdString } from "@/js/id";

export function fetchGameInteraction(contentId: string) {
  return request.get(`/game/${toIdString(contentId)}/interaction`);
}

export function toggleGameLike(contentId: string) {
  return request.post(`/game/${toIdString(contentId)}/like`);
}

export function toggleGameDislike(contentId: string) {
  return request.post(`/game/${toIdString(contentId)}/dislike`);
}

export function toggleGameLibrary(contentId: string) {
  return request.post(`/game/${toIdString(contentId)}/library`);
}

export function toggleGameWishlist(contentId: string) {
  return request.post(`/game/${toIdString(contentId)}/wishlist`);
}

export function fetchMyGameLibrary(pageNo = 1, pageSize = 20) {
  return request.get("/game/my/library", { params: { pageNo, pageSize } });
}

export function fetchMyGameWishlist(pageNo = 1, pageSize = 20) {
  return request.get("/game/my/wishlist", { params: { pageNo, pageSize } });
}
