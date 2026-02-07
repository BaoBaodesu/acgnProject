package com.acgn.dto.person;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArtistDto {
    private Long id;

    private String name;

    private String avatarUrl;

    private String description;

    private LocalDate birthDate;

    private String nationality;

    private String type;
}
