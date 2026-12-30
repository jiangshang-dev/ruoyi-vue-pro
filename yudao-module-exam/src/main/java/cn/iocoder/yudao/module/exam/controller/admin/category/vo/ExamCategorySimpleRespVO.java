package cn.iocoder.yudao.module.exam.controller.admin.category.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 考试大类精简 Response VO")
@Data
public class ExamCategorySimpleRespVO {

    @Schema(description = "考试大类编号", example = "1")
    private Long id;

    @Schema(description = "大类名称", example = "软件水平考试（软考）")
    private String name;

    @Schema(description = "大类编码", example = "ruankao")
    private String code;

}
