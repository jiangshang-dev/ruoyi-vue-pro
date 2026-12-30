package cn.iocoder.yudao.module.exam.controller.admin.subject.vo;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.validation.InEnum;
import cn.iocoder.yudao.module.exam.enums.ExamSubjectGradeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "管理后台 - 考试科目创建/修改 Request VO")
@Data
public class ExamSubjectSaveReqVO {

    @Schema(description = "科目编号", example = "1")
    private Long id;

    @Schema(description = "考试大类编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "考试大类编号不能为空")
    private Long categoryId;

    @Schema(description = "科目名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "软件设计师")
    @NotBlank(message = "科目名称不能为空")
    @Size(max = 128, message = "科目名称长度不能超过 128 个字符")
    private String name;

    @Schema(description = "科目编码", example = "ruankao-se")
    @Size(max = 64, message = "科目编码长度不能超过 64 个字符")
    private String code;

    @Schema(description = "科目级别", example = "2")
    @InEnum(ExamSubjectGradeEnum.class)
    private Integer grade;

    @Schema(description = "科目封面图", example = "https://www.iocoder.cn/cover.png")
    private String coverUrl;

    @Schema(description = "科目简介", example = "考试时长 150 分钟，满分 75 分")
    private String description;

    @Schema(description = "显示顺序", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "显示顺序不能为空")
    private Integer sort;

    @Schema(description = "状态", requiredMode = Schema.RequiredMode.REQUIRED, example = "0")
    @NotNull(message = "状态不能为空")
    @InEnum(CommonStatusEnum.class)
    private Integer status;

}
