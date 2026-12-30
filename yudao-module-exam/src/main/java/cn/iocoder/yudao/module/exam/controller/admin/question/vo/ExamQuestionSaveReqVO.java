package cn.iocoder.yudao.module.exam.controller.admin.question.vo;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.validation.InEnum;
import cn.iocoder.yudao.module.exam.enums.ExamDifficultyEnum;
import cn.iocoder.yudao.module.exam.enums.ExamQuestionSourceEnum;
import cn.iocoder.yudao.module.exam.enums.ExamQuestionTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "管理后台 - 题目创建/修改 Request VO")
@Data
public class ExamQuestionSaveReqVO {

    @Schema(description = "题目编号", example = "1")
    private Long id;

    @Schema(description = "科目编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "科目编号不能为空")
    private Long subjectId;

    @Schema(description = "主知识点编号", example = "1")
    private Long knowledgePointId;

    @Schema(description = "父题目编号，案例小问指向案例材料题；由后端维护，外部无需传递", example = "0")
    private Long parentId;

    @Schema(description = "题目类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "题目类型不能为空")
    @InEnum(ExamQuestionTypeEnum.class)
    private Integer type;

    @Schema(description = "难度", example = "1")
    @InEnum(ExamDifficultyEnum.class)
    private Integer difficulty;

    @Schema(description = "题干（富文本 HTML）；案例材料题存背景材料",
            requiredMode = Schema.RequiredMode.REQUIRED, example = "<p>下列关于 B/S 架构的说法，正确的是？</p>")
    @NotBlank(message = "题干不能为空")
    private String content;

    @Schema(description = "标准答案", example = "A")
    private String answer;

    @Schema(description = "答案解析（富文本 HTML）", example = "<p>B/S 架构即浏览器/服务器架构。</p>")
    private String analysis;

    @Schema(description = "建议分值；案例材料题由小问分值汇总", example = "2.00")
    private BigDecimal score;

    @Schema(description = "题目来源", example = "1")
    @InEnum(ExamQuestionSourceEnum.class)
    private Integer source;

    @Schema(description = "真题年份", example = "2025")
    private Integer sourceYear;

    @Schema(description = "真题出处", example = "2025 年上半年 上午卷")
    private String sourcePaper;

    @Schema(description = "标签，逗号分隔", example = "软考中级,高频考点")
    private String tags;

    @Schema(description = "是否启用关键词自动评分（主观题）", example = "true")
    private Boolean autoScoreEnable;

    @Schema(description = "显示顺序", example = "1")
    private Integer sort;

    @Schema(description = "状态", example = "0")
    @InEnum(CommonStatusEnum.class)
    private Integer status;

    @Schema(description = "选项列表（选择题使用）")
    @Valid
    private List<ExamQuestionOptionSaveVO> options;

    @Schema(description = "得分点列表（主观题使用）")
    @Valid
    private List<ExamQuestionPointSaveVO> points;

    @Schema(description = "案例小问列表（仅案例材料题使用，子项不再包含 children）")
    private List<ExamQuestionSaveReqVO> children;

}
