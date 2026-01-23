import request from "@/api/request";
import { toIdString } from "@/js/id";

type IdLike = string | number | bigint | null | undefined;

export function fetchGameInteraction(contentId: IdLike) {
  return request.get(`/game/${toIdString(contentId)}/interaction`);
}

export function toggleGameLike(contentId: IdLike) {
  return request.post(`/game/${toIdString(contentId)}/like`);
}

export function toggleGameDislike(contentId: IdLike) {
  return request.post(`/game/${toIdString(contentId)}/dislike`);
}

export function toggleGameLibrary(contentId: IdLike) {
  return request.post(`/game/${toIdString(contentId)}/library`);
}

export function toggleGameWishlist(contentId: IdLike) {
  return request.post(`/game/${toIdString(contentId)}/wishlist`);
}

export function fetchMyGameLibrary(pageNo = 1, pageSize = 20) {
  return request.get("/game/my/library", { params: { pageNo, pageSize } });
}

export function fetchMyGameWishlist(pageNo = 1, pageSize = 20) {
  return request.get("/game/my/wishlist", { params: { pageNo, pageSize } });
}
