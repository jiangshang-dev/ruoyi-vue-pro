package cn.iocoder.yudao.module.exam.controller.admin.record.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "管理后台 - 保存单题作答 Request VO")
@Data
public class ExamAnswerSaveReqVO {

    @Schema(description = "作答记录编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "作答记录编号不能为空")
    private Long recordId;

    @Schema(description = "题目编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "题目编号不能为空")
    private Long questionId;

    @Schema(description = "考生作答内容：选择题存选项字母（如 ABD），主观题存文本", example = "A")
    private String userAnswer;

    @Schema(description = "是否标记待定", example = "false")
    private Boolean marked;

    @Schema(description = "本题作答用时（秒）", example = "30")
    private Long duration;

}
