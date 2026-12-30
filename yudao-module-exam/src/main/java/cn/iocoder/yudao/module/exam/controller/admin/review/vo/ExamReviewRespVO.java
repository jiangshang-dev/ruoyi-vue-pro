package cn.iocoder.yudao.module.exam.controller.admin.review.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "管理后台 - 阅卷 Response VO")
@Data
public class ExamReviewRespVO {

    @Schema(description = "答题编号", example = "1")
    private Long id;

    @Schema(description = "作答记录编号", example = "1")
    private Long recordId;

    @Schema(description = "记录类型", example = "1")
    private Integer recordType;

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "科目名称", example = "系统架构设计师")
    private String subjectName;

    @Schema(description = "考生用户编号", example = "1")
    private Long userId;

    @Schema(description = "考生昵称", example = "张三")
    private String userNickname;

    @Schema(description = "试卷名称", example = "2025 年 系统架构设计师 模拟卷")
    private String paperName;

    @Schema(description = "交卷时间")
    private LocalDateTime submitTime;

    @Schema(description = "题目编号", example = "1")
    private Long questionId;

    @Schema(description = "所属案例材料题编号，0 表示无")
    private Long parentQuestionId;

    @Schema(description = "题型", example = "6")
    private Integer questionType;

    @Schema(description = "题干快照")
    private String questionContent;

    @Schema(description = "参考答案快照")
    private String questionAnswer;

    @Schema(description = "考生作答内容")
    private String userAnswer;

    @Schema(description = "本题满分", example = "10.00")
    private BigDecimal fullScore;

    @Schema(description = "自动评分得分", example = "6.00")
    private BigDecimal autoScore;

    @Schema(description = "最终得分", example = "8.00")
    private BigDecimal score;

    @Schema(description = "命中得分点明细（JSON）")
    private String hitPoints;

    @Schema(description = "阅卷状态", example = "10")
    private Integer reviewStatus;

    @Schema(description = "阅卷人用户编号", example = "1")
    private Long reviewUserId;

    @Schema(description = "阅卷时间")
    private LocalDateTime reviewTime;

    @Schema(description = "阅卷评语")
    private String reviewRemark;

    @Schema(description = "作答时间")
    private LocalDateTime answerTime;

}
