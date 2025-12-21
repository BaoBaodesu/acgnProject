import request from "./request";

export const fetchVipStatus = () => request.get("/vip/status");
