package cn.iocoder.yudao.module.exam.controller.admin.knowledgepoint.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 知识点 Response VO")
@Data
public class ExamKnowledgePointRespVO {

    @Schema(description = "知识点编号", example = "1")
    private Long id;

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "科目名称", example = "软件设计师")
    private String subjectName;

    @Schema(description = "父知识点编号", example = "0")
    private Long parentId;

    @Schema(description = "父知识点名称", example = "软件工程")
    private String parentName;

    @Schema(description = "知识点名称", example = "软件工程基础知识")
    private String name;

    @Schema(description = "知识点编码", example = "se-basic")
    private String code;

    @Schema(description = "层级深度", example = "1")
    private Integer depth;

    @Schema(description = "祖先链路", example = "1,11")
    private String path;

    @Schema(description = "知识点说明 / 考纲要求", example = "掌握软件生命周期各阶段的任务")
    private String description;

    @Schema(description = "题目数量", example = "20")
    private Integer questionCount;

    @Schema(description = "显示顺序", example = "1")
    private Integer sort;

    @Schema(description = "状态", example = "0")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

}
