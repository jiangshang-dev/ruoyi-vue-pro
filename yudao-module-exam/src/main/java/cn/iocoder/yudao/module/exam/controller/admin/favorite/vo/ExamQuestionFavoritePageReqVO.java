package cn.iocoder.yudao.module.exam.controller.admin.favorite.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.validation.InEnum;
import cn.iocoder.yudao.module.exam.enums.ExamQuestionTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Schema(description = "管理后台 - 题目收藏分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class ExamQuestionFavoritePageReqVO extends PageParam {

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "题型", example = "1")
    @InEnum(ExamQuestionTypeEnum.class)
    private Integer questionType;

}
