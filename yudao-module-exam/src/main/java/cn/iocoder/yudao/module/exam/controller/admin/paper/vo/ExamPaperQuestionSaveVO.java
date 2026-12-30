package cn.iocoder.yudao.module.exam.controller.admin.paper.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - 试卷题目保存 Request VO")
@Data
public class ExamPaperQuestionSaveVO {

    @Schema(description = "题目编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "题目编号不能为空")
    private Long questionId;

    @Schema(description = "该题在本卷中的分值", requiredMode = Schema.RequiredMode.REQUIRED, example = "2")
    @NotNull(message = "该题分值不能为空")
    private BigDecimal score;

    @Schema(description = "大题 / 部分名称", example = "单项选择题")
    private String section;

    @Schema(description = "题目顺序，为空时按传入顺序递增", example = "1")
    private Integer sort;

}
