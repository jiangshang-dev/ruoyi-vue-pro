package cn.iocoder.yudao.module.exam.controller.admin.question.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - 题目精简 Response VO")
@Data
public class ExamQuestionSimpleRespVO {

    @Schema(description = "题目编号", example = "1")
    private Long id;

    @Schema(description = "题干（富文本 HTML）")
    private String content;

    @Schema(description = "题目类型", example = "1")
    private Integer type;

    @Schema(description = "难度", example = "1")
    private Integer difficulty;

    @Schema(description = "建议分值", example = "2.00")
    private BigDecimal score;

}
