package com.acgn.modules.game.admin.dto;

import com.acgn.modules.game.admin.vo.PlatformBindVO;
import java.util.Date;
import java.util.List;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import lombok.Data;

@Data
public class GameAdminSaveDTO {

    private Long id;

    @NotBlank(message = "标题不能为空")
    private String title;

    private String originalTitle;

    private String alias;

    private String coverImageUrl;

    private String coverBannerUrl;

    private String descrBrief;

    private String description;

    @NotBlank(message = "开发商不能为空")
    private String developer;

    private String publisher;

    private Date releaseDate;

    private String region;

    private String genres;

    private String languageSupport;

    private Integer playerMin;

    private Integer playerMax;

    private Boolean coOpSupport;

    private Integer status;

    @NotEmpty(message = "至少绑定一个平台")
    private List<PlatformBindVO> platforms;

    private List<Long> tagIds;
}
