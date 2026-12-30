package cn.iocoder.yudao.module.exam.controller.admin.paper.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "管理后台 - 试卷 Response VO")
@Data
public class ExamPaperRespVO {

    @Schema(description = "试卷编号", example = "1")
    private Long id;

    @Schema(description = "考试大类编号", example = "1")
    private Long categoryId;

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "科目名称", example = "软件设计师")
    private String subjectName;

    @Schema(description = "试卷名称", example = "2025 年上半年软件设计师真题")
    private String name;

    @Schema(description = "试卷类型", example = "1")
    private Integer type;

    @Schema(description = "真题年份", example = "2025")
    private Integer year;

    @Schema(description = "考试时长（分钟）", example = "120")
    private Integer duration;

    @Schema(description = "试卷总分", example = "75")
    private BigDecimal fullScore;

    @Schema(description = "及格分", example = "45")
    private BigDecimal passScore;

    @Schema(description = "题目数量", example = "75")
    private Integer questionCount;

    @Schema(description = "试卷难度", example = "2")
    private Integer difficulty;

    @Schema(description = "组卷方式", example = "1")
    private Integer compositionMode;

    @Schema(description = "规则组卷配置（JSON）")
    private String rules;

    @Schema(description = "是否题目乱序", example = "false")
    private Boolean shuffleQuestion;

    @Schema(description = "是否选项乱序", example = "false")
    private Boolean shuffleOption;

    @Schema(description = "答案展示时机", example = "1")
    private Integer showAnswerMode;

    @Schema(description = "发布时间")
    private LocalDateTime publishTime;

    @Schema(description = "参考次数", example = "0")
    private Integer examCount;

    @Schema(description = "试卷说明")
    private String description;

    @Schema(description = "显示顺序", example = "0")
    private Integer sort;

    @Schema(description = "状态", example = "0")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "试卷题目列表")
    private List<PaperQuestionRespVO> questions;

}
