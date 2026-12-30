package cn.iocoder.yudao.module.exam.controller.admin.record.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - 交卷 Request VO")
@Data
public class ExamRecordSubmitReqVO {

    @Schema(description = "作答记录编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "作答记录编号不能为空")
    private Long id;

    @Schema(description = "交卷时一并提交的作答内容（可为空，为空则以已保存的作答为准）")
    @Valid
    private List<ExamAnswerSaveReqVO> answers;

    @Schema(description = "总作答用时（秒）", example = "1800")
    private Long duration;

}
