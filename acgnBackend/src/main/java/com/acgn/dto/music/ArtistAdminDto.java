package com.acgn.dto.music;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ArtistAdminDto {
    private Long id;
    private String name;
    private String avatar;
    private String description;
    private LocalDate birthDate;
    private String nationality;
    private String type;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
