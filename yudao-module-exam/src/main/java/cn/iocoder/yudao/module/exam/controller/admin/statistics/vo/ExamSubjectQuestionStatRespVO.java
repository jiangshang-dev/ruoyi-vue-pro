package cn.iocoder.yudao.module.exam.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 科目题量分布统计 Response VO")
@Data
public class ExamSubjectQuestionStatRespVO {

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "科目名称（查不到时兜底为「未分类」）", example = "软件设计师")
    private String subjectName;

    @Schema(description = "题目数量", example = "1024")
    private Long count;

}
