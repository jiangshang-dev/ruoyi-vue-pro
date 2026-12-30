package cn.iocoder.yudao.module.exam.controller.admin.category.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Schema(description = "管理后台 - 考试大类分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class ExamCategoryPageReqVO extends PageParam {

    @Schema(description = "大类名称", example = "软考")
    private String name;

    @Schema(description = "大类编码", example = "ruankao")
    private String code;

    @Schema(description = "状态", example = "0")
    private Integer status;

}
