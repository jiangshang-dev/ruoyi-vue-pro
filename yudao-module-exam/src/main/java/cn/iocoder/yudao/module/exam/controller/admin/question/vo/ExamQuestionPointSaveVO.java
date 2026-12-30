package cn.iocoder.yudao.module.exam.controller.admin.question.vo;

import cn.iocoder.yudao.framework.common.validation.InEnum;
import cn.iocoder.yudao.module.exam.enums.ExamKeywordModeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - 主观题得分点创建/修改 Request VO")
@Data
public class ExamQuestionPointSaveVO {

    @Schema(description = "得分点编号", example = "1")
    private Long id;

    @Schema(description = "得分点描述", requiredMode = Schema.RequiredMode.REQUIRED, example = "指出应采用 B/S 架构")
    @NotBlank(message = "得分点描述不能为空")
    private String content;

    @Schema(description = "关键词，多个用英文逗号分隔", example = "B/S,浏览器/服务器")
    private String keywords;

    @Schema(description = "关键词匹配方式", example = "1")
    @InEnum(ExamKeywordModeEnum.class)
    private Integer keywordMode;

    @Schema(description = "该得分点分值", requiredMode = Schema.RequiredMode.REQUIRED, example = "5.00")
    @NotNull(message = "得分点分值不能为空")
    private BigDecimal score;

    @Schema(description = "是否必须命中", example = "false")
    private Boolean mustHit;

    @Schema(description = "显示顺序", example = "1")
    private Integer sort;

}
