package cn.iocoder.yudao.module.exam.controller.admin.paper.vo;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.validation.InEnum;
import cn.iocoder.yudao.module.exam.enums.ExamDifficultyEnum;
import cn.iocoder.yudao.module.exam.enums.ExamPaperTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 试卷分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamPaperPageReqVO extends PageParam {

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "考试大类编号", example = "1")
    private Long categoryId;

    @Schema(description = "试卷名称，模糊匹配", example = "软件设计师")
    private String name;

    @Schema(description = "试卷类型", example = "1")
    @InEnum(ExamPaperTypeEnum.class)
    private Integer type;

    @Schema(description = "真题年份", example = "2025")
    private Integer year;

    @Schema(description = "试卷难度", example = "2")
    @InEnum(ExamDifficultyEnum.class)
    private Integer difficulty;

    @Schema(description = "状态", example = "0")
    @InEnum(CommonStatusEnum.class)
    private Integer status;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

}
