package cn.iocoder.yudao.module.exam.controller.admin.record.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.module.exam.enums.ExamRecordStatusEnum;
import cn.iocoder.yudao.module.exam.enums.ExamRecordTypeEnum;
import cn.iocoder.yudao.module.exam.enums.ExamReviewStatusEnum;
import cn.iocoder.yudao.framework.common.validation.InEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 作答记录分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class ExamRecordPageReqVO extends PageParam {

    @Schema(description = "记录类型", example = "1")
    @InEnum(ExamRecordTypeEnum.class)
    private Integer type;

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "试卷编号", example = "1")
    private Long paperId;

    @Schema(description = "考生用户编号", example = "1")
    private Long userId;

    @Schema(description = "记录状态", example = "20")
    @InEnum(ExamRecordStatusEnum.class)
    private Integer status;

    @Schema(description = "阅卷状态", example = "10")
    @InEnum(ExamReviewStatusEnum.class)
    private Integer reviewStatus;

    @Schema(description = "是否通过", example = "true")
    private Boolean passed;

    @Schema(description = "提交时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] submitTime;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

}
