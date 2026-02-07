package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("person")
public class Person {
    @TableId(type = IdType.INPUT)
    private Long id;
    private String name;
    private String avatar;
    private String description;
    private LocalDate birthDate;
    private String nationality;
    private String type;
    private Integer isDeleted;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
