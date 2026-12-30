package cn.iocoder.yudao.module.exam.controller.admin.subject.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 考试科目精简 Response VO")
@Data
public class ExamSubjectSimpleRespVO {

    @Schema(description = "科目编号", example = "1")
    private Long id;

    @Schema(description = "考试大类编号", example = "1")
    private Long categoryId;

    @Schema(description = "科目名称", example = "软件设计师")
    private String name;

    @Schema(description = "科目级别", example = "2")
    private Integer grade;

}
