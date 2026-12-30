package cn.iocoder.yudao.module.exam.controller.admin.record.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "管理后台 - 作答记录 Response VO")
@Data
public class ExamRecordRespVO {

    @Schema(description = "记录编号", example = "1")
    private Long id;

    @Schema(description = "记录类型", example = "1")
    private Integer type;

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "科目名称", example = "软件设计师")
    private String subjectName;

    @Schema(description = "试卷编号", example = "1")
    private Long paperId;

    @Schema(description = "试卷名称", example = "2025 年上半年 软件设计师 模拟卷")
    private String paperName;

    @Schema(description = "练习模式", example = "1")
    private Integer practiceMode;

    @Schema(description = "练习范围知识点编号，逗号分隔", example = "1,2")
    private String knowledgePointIds;

    @Schema(description = "考生用户编号", example = "1")
    private Long userId;

    @Schema(description = "考生昵称", example = "张三")
    private String userNickname;

    @Schema(description = "记录状态", example = "20")
    private Integer status;

    @Schema(description = "开始作答时间")
    private LocalDateTime beginTime;

    @Schema(description = "交卷时间")
    private LocalDateTime submitTime;

    @Schema(description = "截止时间")
    private LocalDateTime deadlineTime;

    @Schema(description = "作答用时（秒）", example = "1800")
    private Long duration;

    @Schema(description = "题目数量", example = "75")
    private Integer questionCount;

    @Schema(description = "已作答题数", example = "75")
    private Integer answerCount;

    @Schema(description = "答对题数", example = "60")
    private Integer correctCount;

    @Schema(description = "答错题数", example = "15")
    private Integer wrongCount;

    @Schema(description = "客观题得分", example = "60.00")
    private BigDecimal objectiveScore;

    @Schema(description = "主观题自动评分合计", example = "20.00")
    private BigDecimal subjectiveAutoScore;

    @Schema(description = "主观题最终得分", example = "22.00")
    private BigDecimal subjectiveScore;

    @Schema(description = "总得分", example = "82.00")
    private BigDecimal totalScore;

    @Schema(description = "总分", example = "100.00")
    private BigDecimal fullScore;

    @Schema(description = "及格分", example = "60.00")
    private BigDecimal passScore;

    @Schema(description = "是否通过", example = "true")
    private Boolean passed;

    @Schema(description = "阅卷状态", example = "20")
    private Integer reviewStatus;

    @Schema(description = "阅卷人用户编号", example = "1")
    private Long reviewUserId;

    @Schema(description = "阅卷完成时间")
    private LocalDateTime reviewTime;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

}
