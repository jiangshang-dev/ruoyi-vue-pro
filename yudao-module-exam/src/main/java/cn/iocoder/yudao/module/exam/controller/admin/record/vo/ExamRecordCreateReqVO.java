package cn.iocoder.yudao.module.exam.controller.admin.record.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "管理后台 - 开始考试 Request VO")
@Data
public class ExamRecordCreateReqVO {

    @Schema(description = "试卷编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "试卷编号不能为空")
    private Long paperId;

}
