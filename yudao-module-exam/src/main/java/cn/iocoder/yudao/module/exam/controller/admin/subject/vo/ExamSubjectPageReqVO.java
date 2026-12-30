package cn.iocoder.yudao.module.exam.controller.admin.subject.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Schema(description = "管理后台 - 考试科目分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class ExamSubjectPageReqVO extends PageParam {

    @Schema(description = "考试大类编号", example = "1")
    private Long categoryId;

    @Schema(description = "科目名称", example = "软件设计师")
    private String name;

    @Schema(description = "科目编码", example = "ruankao-se")
    private String code;

    @Schema(description = "科目级别", example = "2")
    private Integer grade;

    @Schema(description = "状态", example = "0")
    private Integer status;

}
