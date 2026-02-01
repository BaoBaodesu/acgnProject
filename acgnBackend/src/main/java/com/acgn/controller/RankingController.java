package com.acgn.controller;

import com.acgn.dto.ranking.RankingQuery;
import com.acgn.dto.ranking.RankingResponseDTO;
import com.acgn.service.ranking.RankingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/rankings")
public class RankingController {

    @Autowired
    private RankingService rankingService;

    @GetMapping
    public Map<String, Object> getRankings(RankingQuery query) {
        RankingResponseDTO data = rankingService.getRankings(query);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "OK");
        result.put("data", data);
        return result;
    }
}