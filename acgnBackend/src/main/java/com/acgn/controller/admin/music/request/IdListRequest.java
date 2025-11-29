package com.acgn.controller.admin.music.request;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import java.util.List;

@Data
public class IdListRequest {

    @NotEmpty
    private List<Long> ids;
}
