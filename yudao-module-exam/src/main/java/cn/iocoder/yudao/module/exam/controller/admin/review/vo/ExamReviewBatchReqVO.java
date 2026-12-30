package cn.iocoder.yudao.module.exam.controller.admin.review.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - 批量阅卷 Request VO")
@Data
public class ExamReviewBatchReqVO {

    @Schema(description = "阅卷明细列表", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "阅卷明细不能为空")
    @Valid
    private List<ExamReviewReqVO> items;

}
