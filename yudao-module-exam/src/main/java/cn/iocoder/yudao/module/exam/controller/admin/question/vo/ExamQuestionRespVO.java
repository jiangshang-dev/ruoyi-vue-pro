package cn.iocoder.yudao.module.exam.controller.admin.question.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "管理后台 - 题目 Response VO")
@Data
public class ExamQuestionRespVO {

    @Schema(description = "题目编号", example = "1")
    private Long id;

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "主知识点编号", example = "1")
    private Long knowledgePointId;

    @Schema(description = "父题目编号，案例小问指向案例材料题", example = "0")
    private Long parentId;

    @Schema(description = "题目类型", example = "1")
    private Integer type;

    @Schema(description = "难度", example = "1")
    private Integer difficulty;

    @Schema(description = "题干（富文本 HTML）")
    private String content;

    @Schema(description = "标准答案")
    private String answer;

    @Schema(description = "答案解析（富文本 HTML）")
    private String analysis;

    @Schema(description = "建议分值", example = "2.00")
    private BigDecimal score;

    @Schema(description = "题目来源", example = "1")
    private Integer source;

    @Schema(description = "真题年份", example = "2025")
    private Integer sourceYear;

    @Schema(description = "真题出处", example = "2025 年上半年 上午卷")
    private String sourcePaper;

    @Schema(description = "标签，逗号分隔", example = "软考中级,高频考点")
    private String tags;

    @Schema(description = "是否启用关键词自动评分（主观题）", example = "true")
    private Boolean autoScoreEnable;

    @Schema(description = "累计作答次数", example = "100")
    private Integer answerCount;

    @Schema(description = "累计答对次数", example = "80")
    private Integer correctCount;

    @Schema(description = "正确率（百分比）", example = "80.00")
    private BigDecimal correctRate;

    @Schema(description = "显示顺序", example = "1")
    private Integer sort;

    @Schema(description = "状态", example = "0")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "选项列表（选择题使用）")
    private List<ExamQuestionOptionSaveVO> options;

    @Schema(description = "得分点列表（主观题使用）")
    private List<ExamQuestionPointSaveVO> points;

    @Schema(description = "案例小问列表（案例材料题使用）")
    private List<ExamQuestionChildRespVO> children;

}
