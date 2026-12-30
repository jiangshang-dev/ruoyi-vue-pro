package cn.iocoder.yudao.module.exam.controller.admin.wrongquestion.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "管理后台 - 错题本更新 Request VO")
@Data
public class ExamWrongQuestionUpdateReqVO {

    @Schema(description = "错题编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "错题编号不能为空")
    private Long id;

    @Schema(description = "是否已掌握", requiredMode = Schema.RequiredMode.REQUIRED, example = "true")
    @NotNull(message = "是否已掌握不能为空")
    private Boolean mastered;

    @Schema(description = "备注", example = "已复习第 2 章")
    @Size(max = 500, message = "备注长度不能超过 500 个字符")
    private String remark;

}
