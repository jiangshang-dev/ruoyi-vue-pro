package cn.iocoder.yudao.module.exam.controller.admin.review.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.validation.InEnum;
import cn.iocoder.yudao.module.exam.enums.ExamQuestionTypeEnum;
import cn.iocoder.yudao.module.exam.enums.ExamReviewStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 阅卷分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class ExamReviewPageReqVO extends PageParam {

    @Schema(description = "作答记录编号", example = "1")
    private Long recordId;

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "考生用户编号", example = "1")
    private Long userId;

    @Schema(description = "题型", example = "6")
    @InEnum(ExamQuestionTypeEnum.class)
    private Integer questionType;

    @Schema(description = "阅卷状态", example = "10")
    @InEnum(ExamReviewStatusEnum.class)
    private Integer reviewStatus;

    @Schema(description = "交卷时间区间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] submitTime;

}
