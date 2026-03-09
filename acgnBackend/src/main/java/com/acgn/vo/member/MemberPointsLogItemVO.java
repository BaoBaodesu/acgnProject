package com.acgn.vo.member;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.Date;
import lombok.Data;

@Data
public class MemberPointsLogItemVO {

    private Long id;
    private String changeType;
    private String changeTypeText;
    private Integer changePoints;
    private Integer balanceAfter;
    private String refOrderNo;
    private String remark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
