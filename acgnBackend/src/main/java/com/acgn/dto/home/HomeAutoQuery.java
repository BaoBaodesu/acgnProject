package com.acgn.dto.home;

import java.util.HashMap;
import java.util.Map;
import lombok.Data;

@Data
public class HomeAutoQuery {

    private String sortKey = "updatedAt";

    private Integer windowDays = 7;

    private Map<String, Object> filters = new HashMap<>();
}
