import request from "@/api/request";

export function fetchGameInteraction(contentId: number) {
  return request.get(`/game/${contentId}/interaction`);
}

export function toggleGameLike(contentId: number) {
  return request.post(`/game/${contentId}/like`);
}

export function toggleGameDislike(contentId: number) {
  return request.post(`/game/${contentId}/dislike`);
}

export function toggleGameLibrary(contentId: number) {
  return request.post(`/game/${contentId}/library`);
}

export function toggleGameWishlist(contentId: number) {
  return request.post(`/game/${contentId}/wishlist`);
}

export function fetchMyGameLibrary(pageNo = 1, pageSize = 20) {
  return request.get("/game/my/library", { params: { pageNo, pageSize } });
}

export function fetchMyGameWishlist(pageNo = 1, pageSize = 20) {
  return request.get("/game/my/wishlist", { params: { pageNo, pageSize } });
}
