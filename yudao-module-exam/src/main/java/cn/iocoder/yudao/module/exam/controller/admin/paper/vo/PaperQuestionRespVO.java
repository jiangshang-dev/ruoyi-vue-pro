package cn.iocoder.yudao.module.exam.controller.admin.paper.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - 试卷题目 Response VO")
@Data
public class PaperQuestionRespVO {

    @Schema(description = "试卷题目编号", example = "1")
    private Long id;

    @Schema(description = "题目编号", example = "1")
    private Long questionId;

    @Schema(description = "该题在本卷中的分值", example = "2")
    private BigDecimal score;

    @Schema(description = "大题 / 部分名称", example = "单项选择题")
    private String section;

    @Schema(description = "题目顺序", example = "1")
    private Integer sort;

    @Schema(description = "题干")
    private String questionContent;

    @Schema(description = "题型", example = "1")
    private Integer questionType;

    @Schema(description = "难度", example = "2")
    private Integer difficulty;

    @Schema(description = "标准答案")
    private String questionAnswer;

    @Schema(description = "答案解析")
    private String analysis;

}
