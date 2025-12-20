import request from "@/api/request";

export function fetchVipStatus() {
  return request.get("/vip/status");
}

export function fetchVipPlans() {
  return request.get("/vip/plans");
}

export function createVipOrder(planId: number) {
  return request.post("/vip/buy", null, { params: { planId } });
}

export function createPointsOrder(points: number) {
  return request.post("/vip/points/buy", null, { params: { points } });
}
