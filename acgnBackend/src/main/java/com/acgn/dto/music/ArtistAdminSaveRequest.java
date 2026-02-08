package com.acgn.dto.music;

import java.time.LocalDate;
import lombok.Data;

@Data
public class ArtistAdminSaveRequest {
    private String name;
    private String avatar;
    private String description;
    private LocalDate birthDate;
    private String nationality;
    private String type;
}
