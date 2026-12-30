package cn.iocoder.yudao.module.exam.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 近 N 天趋势统计 Response VO")
@Data
public class ExamTrendRespVO {

    @Schema(description = "日期，格式 yyyy-MM-dd", example = "2026-12-30")
    private String date;

    @Schema(description = "当日考试/练习记录数", example = "58")
    private Long examCount;

    @Schema(description = "当日新增学员数", example = "6")
    private Long newLearnerCount;

    @Schema(description = "当日发放积分数", example = "1260")
    private Long pointsAwarded;

}
