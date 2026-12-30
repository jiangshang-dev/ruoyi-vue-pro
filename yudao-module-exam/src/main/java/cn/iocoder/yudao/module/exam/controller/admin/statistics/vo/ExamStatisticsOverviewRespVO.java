package cn.iocoder.yudao.module.exam.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 考试数据看板总览 Response VO")
@Data
public class ExamStatisticsOverviewRespVO {

    @Schema(description = "学员数（exam_learner_profile 行数）", example = "128")
    private Long learnerCount;

    @Schema(description = "科目数", example = "6")
    private Long subjectCount;

    @Schema(description = "知识点数", example = "320")
    private Long knowledgePointCount;

    @Schema(description = "题目数", example = "2048")
    private Long questionCount;

    @Schema(description = "试卷数", example = "36")
    private Long paperCount;

    @Schema(description = "考试/练习记录数", example = "8096")
    private Long recordCount;

    @Schema(description = "待人工阅卷记录数", example = "12")
    private Long pendingReviewCount;

    @Schema(description = "今日考试记录数", example = "58")
    private Long todayExamCount;

    @Schema(description = "今日活跃学员数（考试记录与每日登录流水中的用户并集去重）", example = "42")
    private Long todayActiveLearnerCount;

    @Schema(description = "今日发放积分总数", example = "1260")
    private Long todayPointsAwarded;

}
