package cn.iocoder.yudao.module.exam.controller.admin.knowledgepoint.vo;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.validation.InEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "管理后台 - 知识点创建/修改 Request VO")
@Data
public class ExamKnowledgePointSaveReqVO {

    @Schema(description = "知识点编号", example = "1")
    private Long id;

    @Schema(description = "科目编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "科目编号不能为空")
    private Long subjectId;

    @Schema(description = "父知识点编号", example = "0")
    private Long parentId;

    @Schema(description = "知识点名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "软件工程基础知识")
    @NotBlank(message = "知识点名称不能为空")
    @Size(max = 128, message = "知识点名称长度不能超过 128 个字符")
    private String name;

    @Schema(description = "知识点编码", example = "se-basic")
    @Size(max = 64, message = "知识点编码长度不能超过 64 个字符")
    private String code;

    @Schema(description = "知识点说明 / 考纲要求", example = "掌握软件生命周期各阶段的任务")
    @Size(max = 1000, message = "知识点说明长度不能超过 1000 个字符")
    private String description;

    @Schema(description = "显示顺序", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "显示顺序不能为空")
    private Integer sort;

    @Schema(description = "状态", requiredMode = Schema.RequiredMode.REQUIRED, example = "0")
    @NotNull(message = "状态不能为空")
    @InEnum(CommonStatusEnum.class)
    private Integer status;

}
