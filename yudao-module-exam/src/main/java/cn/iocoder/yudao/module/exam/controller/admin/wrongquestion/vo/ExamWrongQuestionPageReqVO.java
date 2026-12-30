package cn.iocoder.yudao.module.exam.controller.admin.wrongquestion.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Schema(description = "管理后台 - 错题本分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class ExamWrongQuestionPageReqVO extends PageParam {

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "知识点编号", example = "1")
    private Long knowledgePointId;

    @Schema(description = "题目编号", example = "1")
    private Long questionId;

    @Schema(description = "是否已掌握", example = "false")
    private Boolean mastered;

}
