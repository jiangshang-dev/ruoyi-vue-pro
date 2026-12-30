package cn.iocoder.yudao.module.exam.controller.admin.knowledgepoint.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Schema(description = "管理后台 - 知识点分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class ExamKnowledgePointPageReqVO extends PageParam {

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "父知识点编号", example = "0")
    private Long parentId;

    @Schema(description = "知识点名称", example = "软件工程")
    private String name;

    @Schema(description = "状态", example = "0")
    private Integer status;

}
