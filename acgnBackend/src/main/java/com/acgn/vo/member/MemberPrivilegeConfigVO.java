package com.acgn.vo.member;

import java.util.List;
import lombok.Data;

@Data
public class MemberPrivilegeConfigVO {
    private String title;
    private String subtitle;
    private List<String> items;
}

