package cn.iocoder.yudao.module.exam.controller.admin.record.vo;

import cn.iocoder.yudao.module.exam.enums.ExamDifficultyEnum;
import cn.iocoder.yudao.module.exam.enums.ExamPracticeModeEnum;
import cn.iocoder.yudao.module.exam.enums.ExamQuestionTypeEnum;
import cn.iocoder.yudao.framework.common.validation.InEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - 开始练习 Request VO")
@Data
public class ExamPracticeCreateReqVO {

    @Schema(description = "科目编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "科目编号不能为空")
    private Long subjectId;

    @Schema(description = "练习模式", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "练习模式不能为空")
    @InEnum(ExamPracticeModeEnum.class)
    private Integer practiceMode;

    @Schema(description = "知识点编号数组（章节练习时必填，包含子知识点由服务端展开）", example = "[1, 2]")
    private List<Long> knowledgePointIds;

    @Schema(description = "题型数组，为空表示不限", example = "[1, 2]")
    private List<Integer> types;

    @Schema(description = "难度，为空表示不限", example = "2")
    @InEnum(ExamDifficultyEnum.class)
    private Integer difficulty;

    @Schema(description = "抽题数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    @NotNull(message = "抽题数量不能为空")
    @Min(value = 1, message = "抽题数量最小为 1")
    @Max(value = 100, message = "抽题数量最大为 100")
    private Integer questionCount;

}
