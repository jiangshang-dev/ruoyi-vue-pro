package cn.iocoder.yudao.module.exam.controller.admin.subject.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 考试科目 Response VO")
@Data
public class ExamSubjectRespVO {

    @Schema(description = "科目编号", example = "1")
    private Long id;

    @Schema(description = "考试大类编号", example = "1")
    private Long categoryId;

    @Schema(description = "考试大类名称", example = "软件水平考试（软考）")
    private String categoryName;

    @Schema(description = "科目名称", example = "软件设计师")
    private String name;

    @Schema(description = "科目编码", example = "ruankao-se")
    private String code;

    @Schema(description = "科目级别", example = "2")
    private Integer grade;

    @Schema(description = "科目封面图", example = "https://www.iocoder.cn/cover.png")
    private String coverUrl;

    @Schema(description = "科目简介", example = "考试时长 150 分钟，满分 75 分")
    private String description;

    @Schema(description = "题目数量", example = "100")
    private Integer questionCount;

    @Schema(description = "试卷数量", example = "10")
    private Integer paperCount;

    @Schema(description = "显示顺序", example = "1")
    private Integer sort;

    @Schema(description = "状态", example = "0")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

}
