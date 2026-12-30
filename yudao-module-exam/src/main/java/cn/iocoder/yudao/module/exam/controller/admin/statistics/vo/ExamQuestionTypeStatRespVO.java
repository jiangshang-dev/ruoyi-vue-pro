package cn.iocoder.yudao.module.exam.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 题目类型分布统计 Response VO")
@Data
public class ExamQuestionTypeStatRespVO {

    @Schema(description = "题目类型（ExamQuestionTypeEnum）", example = "1")
    private Integer type;

    @Schema(description = "题目类型中文名", example = "单选题")
    private String typeName;

    @Schema(description = "题目数量", example = "512")
    private Long count;

}
