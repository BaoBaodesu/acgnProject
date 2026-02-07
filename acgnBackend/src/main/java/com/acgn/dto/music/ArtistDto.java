package com.acgn.dto.music;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArtistDto {

    private Long id;

    private String name;

    private String avatarUrl;

    private String description;

    private LocalDate birthDate;

    private String nationality;

    private String type;
}
