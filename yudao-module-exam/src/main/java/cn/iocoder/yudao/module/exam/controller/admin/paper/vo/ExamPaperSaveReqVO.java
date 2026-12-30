package cn.iocoder.yudao.module.exam.controller.admin.paper.vo;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.validation.InEnum;
import cn.iocoder.yudao.module.exam.enums.ExamCompositionModeEnum;
import cn.iocoder.yudao.module.exam.enums.ExamDifficultyEnum;
import cn.iocoder.yudao.module.exam.enums.ExamPaperTypeEnum;
import cn.iocoder.yudao.module.exam.enums.ExamShowAnswerModeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "管理后台 - 试卷保存 Request VO")
@Data
public class ExamPaperSaveReqVO {

    @Schema(description = "试卷编号，新增时为空", example = "1")
    private Long id;

    @Schema(description = "考试大类编号", example = "1")
    private Long categoryId;

    @Schema(description = "科目编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "科目编号不能为空")
    private Long subjectId;

    @Schema(description = "试卷名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "2025 年上半年软件设计师真题")
    @NotEmpty(message = "试卷名称不能为空")
    @Size(max = 255, message = "试卷名称长度不能超过 255 个字符")
    private String name;

    @Schema(description = "试卷类型：1 历年真题 2 模拟试卷 3 章节练习 4 专项训练 5 每日一练",
            requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "试卷类型不能为空")
    @InEnum(ExamPaperTypeEnum.class)
    private Integer type;

    @Schema(description = "真题年份", example = "2025")
    private Integer year;

    @Schema(description = "考试时长（分钟），0 表示不限时", example = "120")
    private Integer duration;

    @Schema(description = "试卷总分，为空或 0 时按题目分值汇总", example = "75")
    private BigDecimal fullScore;

    @Schema(description = "及格分，为空或 0 时取总分的 60%", example = "45")
    private BigDecimal passScore;

    @Schema(description = "试卷难度：1 容易 2 中等 3 困难", example = "2")
    @InEnum(ExamDifficultyEnum.class)
    private Integer difficulty;

    @Schema(description = "组卷方式：1 手动组卷 2 规则组卷", example = "1")
    @InEnum(ExamCompositionModeEnum.class)
    private Integer compositionMode;

    @Schema(description = "规则组卷配置（JSON）")
    private String rules;

    @Schema(description = "是否题目乱序", example = "false")
    private Boolean shuffleQuestion;

    @Schema(description = "是否选项乱序", example = "false")
    private Boolean shuffleOption;

    @Schema(description = "答案展示时机：1 交卷后立即 2 考试结束后 3 不展示", example = "1")
    @InEnum(ExamShowAnswerModeEnum.class)
    private Integer showAnswerMode;

    @Schema(description = "发布时间")
    private LocalDateTime publishTime;

    @Schema(description = "试卷说明")
    private String description;

    @Schema(description = "显示顺序", example = "0")
    private Integer sort;

    @Schema(description = "状态：0 开启 1 关闭", example = "0")
    @InEnum(CommonStatusEnum.class)
    private Integer status;

    @Schema(description = "试卷题目列表", requiredMode = Schema.RequiredMode.REQUIRED)
    @Valid
    private List<ExamPaperQuestionSaveVO> questions;

}
