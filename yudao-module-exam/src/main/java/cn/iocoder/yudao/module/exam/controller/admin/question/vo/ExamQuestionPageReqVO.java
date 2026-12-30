package cn.iocoder.yudao.module.exam.controller.admin.question.vo;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.validation.InEnum;
import cn.iocoder.yudao.module.exam.enums.ExamDifficultyEnum;
import cn.iocoder.yudao.module.exam.enums.ExamQuestionSourceEnum;
import cn.iocoder.yudao.module.exam.enums.ExamQuestionTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 题目分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamQuestionPageReqVO extends PageParam {

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "主知识点编号", example = "1")
    private Long knowledgePointId;

    @Schema(description = "题目类型", example = "1")
    @InEnum(ExamQuestionTypeEnum.class)
    private Integer type;

    @Schema(description = "难度", example = "1")
    @InEnum(ExamDifficultyEnum.class)
    private Integer difficulty;

    @Schema(description = "题目来源", example = "1")
    @InEnum(ExamQuestionSourceEnum.class)
    private Integer source;

    @Schema(description = "真题年份", example = "2025")
    private Integer sourceYear;

    @Schema(description = "状态", example = "0")
    @InEnum(CommonStatusEnum.class)
    private Integer status;

    @Schema(description = "题干，模糊匹配", example = "B/S 架构")
    private String content;

    @Schema(description = "创建时间", example = "[2025-01-01 00:00:00, 2025-12-31 23:59:59]")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

}
