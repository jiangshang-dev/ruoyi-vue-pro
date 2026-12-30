package cn.iocoder.yudao.module.exam.controller.admin.record.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "管理后台 - 答题明细 Response VO")
@Data
public class ExamAnswerRespVO {

    @Schema(description = "答题编号", example = "1")
    private Long id;

    @Schema(description = "作答记录编号", example = "1")
    private Long recordId;

    @Schema(description = "题目编号", example = "1")
    private Long questionId;

    @Schema(description = "所属案例材料题编号，0 表示无", example = "0")
    private Long parentQuestionId;

    @Schema(description = "题型", example = "1")
    private Integer questionType;

    @Schema(description = "题干快照")
    private String questionContent;

    @Schema(description = "标准答案快照（仅允许查看答案时返回）")
    private String questionAnswer;

    @Schema(description = "考生作答内容", example = "A")
    private String userAnswer;

    @Schema(description = "是否正确", example = "true")
    private Boolean isCorrect;

    @Schema(description = "本题满分", example = "1.00")
    private BigDecimal fullScore;

    @Schema(description = "自动评分得分", example = "1.00")
    private BigDecimal autoScore;

    @Schema(description = "最终得分", example = "1.00")
    private BigDecimal score;

    @Schema(description = "命中得分点明细（JSON）")
    private String hitPoints;

    @Schema(description = "阅卷状态", example = "0")
    private Integer reviewStatus;

    @Schema(description = "阅卷评语")
    private String reviewRemark;

    @Schema(description = "是否标记", example = "false")
    private Boolean marked;

    @Schema(description = "题目顺序", example = "1")
    private Integer sort;

    @Schema(description = "作答时间")
    private LocalDateTime answerTime;

    @Schema(description = "本题作答用时（秒）", example = "30")
    private Long duration;

    @Schema(description = "答案解析（仅允许查看答案时返回）")
    private String analysis;

    @Schema(description = "选项列表（选择题）")
    private List<Option> options;

    @Schema(description = "答题明细 - 选项")
    @Data
    public static class Option {

        @Schema(description = "选项标识", example = "A")
        private String optionKey;

        @Schema(description = "选项内容")
        private String content;

        @Schema(description = "是否正确的选项（仅允许查看答案时返回）", example = "true")
        private Boolean isCorrect;

        @Schema(description = "显示顺序", example = "1")
        private Integer sort;

        @Schema(description = "选项解析（仅允许查看答案时返回）")
        private String analysis;

    }

}
