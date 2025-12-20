package com.acgn.service.points;

public interface PointsService {

    void addPoints(Long uid, int points, String changeType,
                   String refOrderNo, Long refContentId, String remark);

    void spendPoints(Long uid, int points, String changeType,
                     Long refContentId, String remark);

    int getBalance(Long uid);
}
