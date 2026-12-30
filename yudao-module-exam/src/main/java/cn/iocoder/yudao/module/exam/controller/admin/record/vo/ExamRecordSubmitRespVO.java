package cn.iocoder.yudao.module.exam.controller.admin.record.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - 交卷结果 Response VO")
@Data
public class ExamRecordSubmitRespVO {

    @Schema(description = "作答记录编号", example = "1")
    private Long id;

    @Schema(description = "记录状态", example = "20")
    private Integer status;

    @Schema(description = "阅卷状态", example = "0")
    private Integer reviewStatus;

    @Schema(description = "客观题得分", example = "60.00")
    private BigDecimal objectiveScore;

    @Schema(description = "主观题自动评分合计", example = "20.00")
    private BigDecimal subjectiveAutoScore;

    @Schema(description = "主观题最终得分", example = "20.00")
    private BigDecimal subjectiveScore;

    @Schema(description = "总得分", example = "80.00")
    private BigDecimal totalScore;

    @Schema(description = "总分", example = "100.00")
    private BigDecimal fullScore;

    @Schema(description = "及格分", example = "60.00")
    private BigDecimal passScore;

    @Schema(description = "是否通过", example = "true")
    private Boolean passed;

    @Schema(description = "已作答题数", example = "75")
    private Integer answerCount;

    @Schema(description = "答对题数", example = "60")
    private Integer correctCount;

    @Schema(description = "答错题数", example = "15")
    private Integer wrongCount;

    @Schema(description = "作答用时（秒）", example = "1800")
    private Long duration;

}
