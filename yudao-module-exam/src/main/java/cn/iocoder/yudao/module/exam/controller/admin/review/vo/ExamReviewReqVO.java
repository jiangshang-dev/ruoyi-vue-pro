package cn.iocoder.yudao.module.exam.controller.admin.review.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - 阅卷打分 Request VO")
@Data
public class ExamReviewReqVO {

    @Schema(description = "答题编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "答题编号不能为空")
    private Long id;

    @Schema(description = "得分", requiredMode = Schema.RequiredMode.REQUIRED, example = "8.00")
    @NotNull(message = "得分不能为空")
    @DecimalMin(value = "0", message = "得分不能小于 0")
    private BigDecimal score;

    @Schema(description = "阅卷评语", example = "要点覆盖较全，但缺少对架构风格的对比")
    @Size(max = 500, message = "阅卷评语长度不能超过 500 个字符")
    private String remark;

}
