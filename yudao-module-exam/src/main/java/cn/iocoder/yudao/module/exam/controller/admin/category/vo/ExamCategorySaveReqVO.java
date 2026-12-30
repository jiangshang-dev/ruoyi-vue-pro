package cn.iocoder.yudao.module.exam.controller.admin.category.vo;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.validation.InEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "管理后台 - 考试大类创建/修改 Request VO")
@Data
public class ExamCategorySaveReqVO {

    @Schema(description = "考试大类编号", example = "1")
    private Long id;

    @Schema(description = "大类名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "软件水平考试（软考）")
    @NotBlank(message = "大类名称不能为空")
    @Size(max = 64, message = "大类名称长度不能超过 64 个字符")
    private String name;

    @Schema(description = "大类编码", requiredMode = Schema.RequiredMode.REQUIRED, example = "ruankao")
    @NotBlank(message = "大类编码不能为空")
    @Size(max = 64, message = "大类编码长度不能超过 64 个字符")
    private String code;

    @Schema(description = "大类图标", example = "https://www.iocoder.cn/icon.png")
    private String icon;

    @Schema(description = "大类描述", example = "计算机技术与软件专业技术资格（水平）考试")
    @Size(max = 1000, message = "大类描述长度不能超过 1000 个字符")
    private String description;

    @Schema(description = "显示顺序", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "显示顺序不能为空")
    private Integer sort;

    @Schema(description = "状态", requiredMode = Schema.RequiredMode.REQUIRED, example = "0")
    @NotNull(message = "状态不能为空")
    @InEnum(CommonStatusEnum.class)
    private Integer status;

}
