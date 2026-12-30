package cn.iocoder.yudao.module.exam.controller.admin.category.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 考试大类 Response VO")
@Data
public class ExamCategoryRespVO {

    @Schema(description = "考试大类编号", example = "1")
    private Long id;

    @Schema(description = "大类名称", example = "软件水平考试（软考）")
    private String name;

    @Schema(description = "大类编码", example = "ruankao")
    private String code;

    @Schema(description = "大类图标", example = "https://www.iocoder.cn/icon.png")
    private String icon;

    @Schema(description = "大类描述", example = "计算机技术与软件专业技术资格（水平）考试")
    private String description;

    @Schema(description = "显示顺序", example = "1")
    private Integer sort;

    @Schema(description = "状态", example = "0")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

}
