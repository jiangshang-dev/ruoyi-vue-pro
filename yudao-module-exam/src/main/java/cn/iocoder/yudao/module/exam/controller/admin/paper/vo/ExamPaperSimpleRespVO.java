package cn.iocoder.yudao.module.exam.controller.admin.paper.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - 试卷精简 Response VO")
@Data
public class ExamPaperSimpleRespVO {

    @Schema(description = "试卷编号", example = "1")
    private Long id;

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "试卷名称", example = "2025 年上半年软件设计师真题")
    private String name;

    @Schema(description = "试卷类型", example = "1")
    private Integer type;

    @Schema(description = "考试时长（分钟）", example = "120")
    private Integer duration;

    @Schema(description = "试卷总分", example = "75")
    private BigDecimal fullScore;

    @Schema(description = "及格分", example = "45")
    private BigDecimal passScore;

    @Schema(description = "题目数量", example = "75")
    private Integer questionCount;

}
