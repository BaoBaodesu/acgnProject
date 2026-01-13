package com.acgn.dto.home;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class HomeSectionConfig {

    private Boolean enable = Boolean.TRUE;

    private String mode = "manual";

    private Integer limit = 6;

    private String startAt;

    private String endAt;

    private List<HomeManualItem> manualItems = new ArrayList<>();

    private HomeAutoQuery autoQuery = new HomeAutoQuery();
}
