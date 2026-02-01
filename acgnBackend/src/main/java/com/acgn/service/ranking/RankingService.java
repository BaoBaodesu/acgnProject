package com.acgn.service.ranking;

import com.acgn.dto.ranking.RankingQuery;
import com.acgn.dto.ranking.RankingResponseDTO;

public interface RankingService {
    RankingResponseDTO getRankings(RankingQuery query);
}